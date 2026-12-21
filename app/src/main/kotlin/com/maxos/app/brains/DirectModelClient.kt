package com.maxos.app.brains

import java.io.IOException
import java.time.Duration
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/**
 * Direct HTTPS client for OpenRouter, OpenAI, Gemini, Anthropic, Grok (xAI), Groq,
 * and any custom OpenAI-compatible API endpoint. Keys are sent only in request headers,
 * never in URLs, query parameters, logs, or exception messages.
 */
class DirectModelClient(
    http: OkHttpClient,
    private val store: ProviderStore
) {
    private val client = http.newBuilder().readTimeout(Duration.ZERO).build()
    private val json = Json { ignoreUnknownKeys = true }

    /** Fetches live models from one provider, falling back to curated defaults where appropriate. */
    suspend fun listModels(provider: ProviderId): List<ModelInfo> {
        val baseUrl = store.effectiveBaseUrl(provider)
        if (baseUrl.isBlank()) throw DirectApiHttpException(provider, 0, "${provider.displayName} needs a base URL.")
        val key = store.apiKey(provider)
        if (key.isNullOrBlank() && !provider.keyOptional) {
            throw DirectApiHttpException(provider, 401, "${provider.displayName} needs a saved key.")
        }

        val fetched = when (provider.spec) {
            ApiSpec.OPENAI_COMPAT -> fetchOpenAiModels(provider, baseUrl, key)
            ApiSpec.ANTHROPIC -> fetchAnthropicModels(provider, baseUrl, key)
            ApiSpec.GEMINI -> fetchGeminiModels(provider, baseUrl, key)
        }

        val out = ArrayList<ModelInfo>(fetched)
        val configuredDefault = store.settings(provider).defaultModel.trim()
        if (configuredDefault.isNotBlank()) {
            val qualified = ProviderStore.qualifiedId(provider, configuredDefault)
            if (out.none { it.id == qualified }) {
                out.add(
                    0,
                    ModelInfo(
                        id = qualified,
                        provider = provider.key,
                        free = isLikelyFree(provider, configuredDefault, null),
                        pricePerMillion = 0.0,
                        unknownPrice = !isLikelyFree(provider, configuredDefault, null),
                        capabilities = Capabilities(tools = true, vision = looksLikeVision(configuredDefault), json = true)
                    )
                )
            }
        }
        return out.distinctBy { it.id }
    }

    /** Returns default/configured model stubs without hitting the network (for instant UI display). */
    fun seedModels(provider: ProviderId): List<ModelInfo> {
        val cfg = store.settings(provider)
        val ids = buildList {
            if (cfg.defaultModel.isNotBlank()) add(cfg.defaultModel.trim())
            addAll(provider.defaultModels)
        }.distinct()
        return ids.map { raw ->
            val free = isLikelyFree(provider, raw, null)
            ModelInfo(
                id = ProviderStore.qualifiedId(provider, raw),
                provider = provider.key,
                free = free,
                pricePerMillion = 0.0,
                unknownPrice = !free,
                capabilities = Capabilities(tools = true, vision = looksLikeVision(raw), json = true)
            )
        }
    }

    /** Tests connectivity and credentials against a provider without exposing any secrets. */
    suspend fun testConnection(provider: ProviderId): ProviderTestResult {
        val baseUrl = store.effectiveBaseUrl(provider)
        if (baseUrl.isBlank()) {
            return ProviderTestResult(false, "Enter a base URL first.")
        }
        val key = store.apiKey(provider)
        if (key.isNullOrBlank() && !provider.keyOptional) {
            return ProviderTestResult(false, "Enter and save a key first.")
        }
        return try {
            val models = listModels(provider)
            if (models.isNotEmpty()) {
                ProviderTestResult(true, "Connected · ${models.size} models available.", models.size)
            } else {
                // Some compatible servers omit /models; try a tiny ping if a default model is set.
                val model = store.settings(provider).defaultModel.trim()
                if (model.isNotBlank()) {
                    chat(provider, model, "Reply with OK.")
                    ProviderTestResult(true, "Connected via chat completions.", 1)
                } else {
                    ProviderTestResult(true, "Endpoint reachable, but returned no models.")
                }
            }
        } catch (e: DirectApiHttpException) {
            ProviderTestResult(false, e.message)
        } catch (e: IOException) {
            ProviderTestResult(false, e.message ?: "Network error.")
        }
    }

    /** Sends one prompt (with optional JPEG screenshot bytes encoded as base64) to a provider. */
    suspend fun chat(
        provider: ProviderId,
        modelId: String,
        prompt: String,
        imageBase64: String? = null,
        systemPrompt: String? = null
    ): String {
        val baseUrl = store.effectiveBaseUrl(provider)
        if (baseUrl.isBlank()) throw DirectApiHttpException(provider, 0, "${provider.displayName} base URL is empty.")
        val key = store.apiKey(provider)
        if (key.isNullOrBlank() && !provider.keyOptional) {
            throw DirectApiHttpException(provider, 401, "${provider.displayName} key is missing.")
        }
        val rawModel = ProviderStore.displayModelId(modelId).trim()
        if (rawModel.isBlank()) throw DirectApiHttpException(provider, 0, "No model selected for ${provider.displayName}.")

        return when (provider.spec) {
            ApiSpec.OPENAI_COMPAT -> chatOpenAiCompat(provider, baseUrl, key, rawModel, prompt, imageBase64, systemPrompt)
            ApiSpec.ANTHROPIC -> chatAnthropic(provider, baseUrl, key.orEmpty(), rawModel, prompt, imageBase64, systemPrompt)
            ApiSpec.GEMINI -> chatGemini(provider, baseUrl, key.orEmpty(), rawModel, prompt, imageBase64, systemPrompt)
        }
    }

    private suspend fun fetchOpenAiModels(provider: ProviderId, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            applyOpenAiHeaders(provider, key)
        }.build()
        val obj = executeJson(provider, req)
        val arr = obj["data"]?.jsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val rawId = o["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val price = openRouterPricePerMillion(o)
            val free = isLikelyFree(provider, rawId, price)
            val context = o["context_length"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                ?: o["max_context_length"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                ?: 32_000
            val modalities = o["architecture"]?.jsonObject?.get("modality")?.jsonPrimitive?.contentOrNull.orEmpty()
            val inputModalities = o["architecture"]?.jsonObject?.get("input_modalities")?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            val vision = modalities.contains("image", ignoreCase = true) ||
                inputModalities.any { it.equals("image", ignoreCase = true) } ||
                looksLikeVision(rawId)
            val supportedParams = o["supported_parameters"]?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            val tools = supportedParams.isEmpty() || supportedParams.contains("tools")
            ModelInfo(
                id = ProviderStore.qualifiedId(provider, rawId),
                provider = provider.key,
                free = free,
                pricePerMillion = price ?: 0.0,
                unknownPrice = !free && price == null,
                capabilities = Capabilities(tools = tools, vision = vision, json = true, maxContext = context)
            )
        }
    }

    private suspend fun fetchAnthropicModels(provider: ProviderId, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            if (!key.isNullOrBlank()) header("x-api-key", key)
            header("anthropic-version", ANTHROPIC_VERSION)
        }.build()
        val obj = runCatching { executeJson(provider, req) }.getOrNull() ?: return seedModels(provider)
        val arr = obj["data"]?.jsonArray ?: return seedModels(provider)
        val parsed = arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val rawId = o["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ModelInfo(
                id = ProviderStore.qualifiedId(provider, rawId),
                provider = provider.key,
                free = false,
                pricePerMillion = 0.0,
                unknownPrice = true,
                capabilities = Capabilities(tools = true, vision = true, json = true, maxContext = 200_000)
            )
        }
        return parsed.ifEmpty { seedModels(provider) }
    }

    private suspend fun fetchGeminiModels(provider: ProviderId, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            if (!key.isNullOrBlank()) header("x-goog-api-key", key)
        }.build()
        val obj = executeJson(provider, req)
        val arr = obj["models"]?.jsonArray ?: return seedModels(provider)
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val fullName = o["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val methods = o["supportedGenerationMethods"]?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            if (methods.isNotEmpty() && "generateContent" !in methods) return@mapNotNull null
            val rawId = fullName.removePrefix("models/")
            if (rawId.isBlank() || rawId.contains("embedding", ignoreCase = true) || rawId.contains("tts", ignoreCase = true)) {
                return@mapNotNull null
            }
            val context = o["inputTokenLimit"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 128_000
            ModelInfo(
                id = ProviderStore.qualifiedId(provider, rawId),
                provider = provider.key,
                free = false,
                pricePerMillion = 0.0,
                unknownPrice = true,
                capabilities = Capabilities(tools = true, vision = true, json = true, maxContext = context)
            )
        }
    }

    private suspend fun chatOpenAiCompat(
        provider: ProviderId,
        baseUrl: String,
        key: String?,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): String {
        val body = buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                if (!systemPrompt.isNullOrBlank()) {
                    addJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    }
                }
                addJsonObject {
                    put("role", "user")
                    if (imageBase64 != null) {
                        putJsonArray("content") {
                            addJsonObject {
                                put("type", "text")
                                put("text", prompt)
                            }
                            addJsonObject {
                                put("type", "image_url")
                                putJsonObject("image_url") {
                                    put("url", "data:image/jpeg;base64,$imageBase64")
                                }
                            }
                        }
                    } else {
                        put("content", prompt)
                    }
                }
            }
        }.toString()
        val req = Request.Builder().url("$baseUrl/chat/completions")
            .apply { applyOpenAiHeaders(provider, key) }
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(provider, req)
        val content = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject?.get("content")
        return when (content) {
            is JsonPrimitive -> content.contentOrNull.orEmpty()
            is JsonArray -> content.joinToString("") {
                (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty()
            }
            else -> ""
        }
    }

    private suspend fun chatAnthropic(
        provider: ProviderId,
        baseUrl: String,
        key: String,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): String {
        val body = buildJsonObject {
            put("model", model)
            put("max_tokens", 4096)
            if (!systemPrompt.isNullOrBlank()) put("system", systemPrompt)
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        if (imageBase64 != null) {
                            addJsonObject {
                                put("type", "image")
                                putJsonObject("source") {
                                    put("type", "base64")
                                    put("media_type", "image/jpeg")
                                    put("data", imageBase64)
                                }
                            }
                        }
                        addJsonObject {
                            put("type", "text")
                            put("text", prompt)
                        }
                    }
                }
            }
        }.toString()
        val req = Request.Builder().url("$baseUrl/messages")
            .header("x-api-key", key)
            .header("anthropic-version", ANTHROPIC_VERSION)
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(provider, req)
        return root["content"]?.jsonArray
            ?.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                if (o["type"]?.jsonPrimitive?.contentOrNull == "text") o["text"]?.jsonPrimitive?.contentOrNull else null
            }
            ?.joinToString("")
            .orEmpty()
    }

    private suspend fun chatGemini(
        provider: ProviderId,
        baseUrl: String,
        key: String,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): String {
        val body = buildJsonObject {
            if (!systemPrompt.isNullOrBlank()) {
                putJsonObject("systemInstruction") {
                    putJsonArray("parts") {
                        addJsonObject { put("text", systemPrompt) }
                    }
                }
            }
            putJsonArray("contents") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        addJsonObject { put("text", prompt) }
                        if (imageBase64 != null) {
                            addJsonObject {
                                putJsonObject("inlineData") {
                                    put("mimeType", "image/jpeg")
                                    put("data", imageBase64)
                                }
                            }
                        }
                    }
                }
            }
        }.toString()
        val req = Request.Builder().url("$baseUrl/models/$model:generateContent")
            .header("x-goog-api-key", key)
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(provider, req)
        return root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?.joinToString("") { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty() }
            .orEmpty()
    }

    private fun Request.Builder.applyOpenAiHeaders(provider: ProviderId, key: String?) {
        if (!key.isNullOrBlank()) header("Authorization", "Bearer $key")
        if (provider == ProviderId.OPENROUTER) {
            header("HTTP-Referer", "https://maxos.app")
            header("X-Title", "Max OS")
        }
    }

    private suspend fun executeJson(provider: ProviderId, request: Request): JsonObject {
        val text = client.newCall(request).await(provider)
        return runCatching { json.parseToJsonElement(text).jsonObject }
            .getOrElse { JsonObject(emptyMap()) }
    }

    private suspend fun Call.await(provider: ProviderId): String = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = cont.resumeWithException(e)
            override fun onResponse(call: Call, response: Response) {
                val r = runCatching {
                    response.use {
                        val text = it.body.string()
                        if (!it.isSuccessful) {
                            throw DirectApiHttpException(provider, it.code, safeErrorSummary(provider, it.code, text))
                        }
                        text
                    }
                }
                r.fold(cont::resume, cont::resumeWithException)
            }
        })
    }

    private fun safeErrorSummary(provider: ProviderId, code: Int, body: String): String {
        val msg = runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["error"]?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()?.take(180)?.replace(Regex("(sk-[A-Za-z0-9_-]+|AIza[A-Za-z0-9_-]+|xai-[A-Za-z0-9_-]+|gsk_[A-Za-z0-9_-]+)"), "[redacted]")
        return when {
            code == 401 || code == 403 -> "${provider.displayName} rejected the key (HTTP $code)."
            code == 429 -> "${provider.displayName} rate limit reached (HTTP 429)."
            !msg.isNullOrBlank() -> "${provider.displayName} (HTTP $code): $msg"
            else -> "${provider.displayName} returned HTTP $code."
        }
    }

    /** OpenRouter publishes per-token prices as decimal strings; convert to $/1M tokens. */
    private fun openRouterPricePerMillion(o: JsonObject): Double? {
        val p = o["pricing"]?.jsonObject ?: return null
        val prompt = p["prompt"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return null
        val completion = p["completion"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return null
        if (prompt < 0 || completion < 0) return null
        return (prompt + completion) * 1_000_000.0
    }

    private fun isLikelyFree(provider: ProviderId, rawId: String, pricePerMillion: Double?): Boolean =
        (pricePerMillion != null && pricePerMillion == 0.0) ||
            (provider == ProviderId.OPENROUTER && rawId.endsWith(":free", ignoreCase = true))

    private fun looksLikeVision(rawId: String): Boolean {
        val lower = rawId.lowercase()
        return lower.contains("vision") ||
            lower.contains("gpt-4o") ||
            lower.contains("gpt-4.1") ||
            lower.contains("o4-mini") ||
            lower.contains("claude-3") ||
            lower.contains("claude-sonnet-4") ||
            lower.contains("claude-opus-4") ||
            lower.contains("gemini") ||
            lower.contains("llama-4") ||
            lower.contains("grok-2-vision") ||
            lower.contains("vl")
    }

    companion object {
        private val JSON_TYPE = "application/json".toMediaType()
        const val ANTHROPIC_VERSION = "2023-06-01"
    }
}

class DirectApiHttpException(
    val provider: ProviderId,
    val http: Int,
    override val message: String,
    val body: String = message
) : IOException(message)
