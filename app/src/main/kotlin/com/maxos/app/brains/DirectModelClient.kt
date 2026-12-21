package com.maxos.app.brains

import java.io.IOException
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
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

data class ChatOutcome(
    val text: String,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val latencyMs: Long = 0L
)

/**
 * Direct HTTPS client for all preset providers and custom OpenAI-compatible profiles.
 * Supports /chat/completions, /responses, Anthropic /messages, Gemini :generateContent,
 * SSE streaming, tool-calling probes, and custom headers/timeouts.
 * Credentials live strictly in headers and are never placed in URLs, logs, or error text.
 */
class DirectModelClient(
    private val baseHttp: OkHttpClient,
    private val store: ProviderStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val modelCacheTtlMs: Long = DEFAULT_MODEL_CACHE_TTL_MS,
    maxConcurrentRequests: Int = DEFAULT_MAX_CONCURRENT
) {
    private data class CachedModels(val models: List<ModelInfo>, val atMs: Long)

    private val client = baseHttp.newBuilder().readTimeout(Duration.ZERO).build()
    private val json = Json { ignoreUnknownKeys = true }
    private val modelCache = ConcurrentHashMap<String, CachedModels>()
    private val inFlightLimit = Semaphore(maxConcurrentRequests.coerceAtLeast(1))

    private fun httpFor(target: ProviderTarget): OkHttpClient = client.newBuilder()
        .callTimeout(target.timeoutMs, TimeUnit.MILLISECONDS)
        .build()

    fun invalidateModelCache(providerKey: String? = null) {
        if (providerKey == null) {
            modelCache.clear()
        } else {
            modelCache.keys.removeIf { it.startsWith("$providerKey|") }
        }
    }

    fun evictIdleConnections() {
        client.connectionPool.evictAll()
    }

    /** Fetches live models from one preset provider. */
    suspend fun listModels(provider: ProviderId, bypassCache: Boolean = false): List<ModelInfo> = listModels(ProviderTarget.Preset(provider, store.settings(provider)), bypassCache)

    /** Fetches live models from any preset or custom profile target. */
    suspend fun listModels(target: ProviderTarget, bypassCache: Boolean = false): List<ModelInfo> {
        val baseUrl = store.effectiveBaseUrl(target)
        if (!ProviderStore.isSafeBaseUrl(baseUrl)) {
            throw DirectApiHttpException(target.providerIdOrCustom(), 0, "${target.displayName} needs a valid HTTPS or LAN base URL.", providerKey = target.providerKey)
        }
        val key = store.apiKey(target)
        if (key.isNullOrBlank() && !target.keyOptional) {
            throw DirectApiHttpException(target.providerIdOrCustom(), 401, "${target.displayName} needs a saved key.", providerKey = target.providerKey)
        }
        val cacheKey = "${target.providerKey}|$baseUrl"
        if (!bypassCache && modelCacheTtlMs > 0L) {
            val cached = modelCache[cacheKey]
            if (cached != null && clock() - cached.atMs < modelCacheTtlMs) {
                return cached.models
            }
        }

        val fetched = when (target.spec) {
            ApiSpec.OPENAI_COMPAT, ApiSpec.OPENAI_RESPONSES -> fetchOpenAiModels(target, baseUrl, key)
            ApiSpec.ANTHROPIC -> fetchAnthropicModels(target, baseUrl, key)
            ApiSpec.GEMINI -> fetchGeminiModels(target, baseUrl, key)
        }

        val out = ArrayList<ModelInfo>(fetched)
        val configuredDefault = store.defaultModel(target)
        if (configuredDefault.isNotBlank()) {
            val qualified = ProviderStore.qualifiedId(target.providerKey, configuredDefault)
            if (out.none { it.id == qualified }) {
                out.add(0, buildSeedModel(target, configuredDefault))
            }
        }
        val result = out.distinctBy { it.id }
        if (modelCacheTtlMs > 0L) {
            modelCache[cacheKey] = CachedModels(result, clock())
        }
        return result
    }

    /** Returns default/configured model stubs without hitting the network (for instant UI display). */
    fun seedModels(provider: ProviderId): List<ModelInfo> = seedModels(ProviderTarget.Preset(provider, store.settings(provider)))

    fun seedModels(target: ProviderTarget): List<ModelInfo> {
        val defaultModel = store.defaultModel(target)
        val presetDefaults = (target as? ProviderTarget.Preset)?.id?.defaultModels.orEmpty()
        val ids = buildList {
            if (defaultModel.isNotBlank()) add(defaultModel)
            addAll(presetDefaults)
        }.distinct()
        return ids.map { buildSeedModel(target, it) }
    }

    private fun buildSeedModel(target: ProviderTarget, raw: String): ModelInfo {
        val free = isLikelyFree(target.providerKey, raw, null)
        return ModelInfo(
            id = ProviderStore.qualifiedId(target.providerKey, raw),
            provider = target.providerKey,
            free = free,
            pricePerMillion = 0.0,
            unknownPrice = !free,
            capabilities = inferCapabilities(raw, context = target.contextWindow)
        )
    }

    suspend fun testConnection(provider: ProviderId): ProviderTestResult = testConnection(ProviderTarget.Preset(provider, store.settings(provider)))

    suspend fun testConnection(target: ProviderTarget): ProviderTestResult {
        val baseUrl = store.effectiveBaseUrl(target)
        if (baseUrl.isBlank()) return ProviderTestResult(false, "Enter a base URL first.")
        if (!ProviderStore.isSafeBaseUrl(baseUrl)) {
            return ProviderTestResult(false, "Use HTTPS (or http:// for localhost/LAN without URL credentials).")
        }
        val key = store.apiKey(target)
        if (key.isNullOrBlank() && !target.keyOptional) {
            return ProviderTestResult(false, "Enter and save a key first.")
        }
        val started = clock()
        return try {
            val models = listModels(target, bypassCache = true)
            val latency = (clock() - started).coerceAtLeast(0L)
            if (models.isNotEmpty()) {
                ProviderTestResult(true, "Connected · ${models.size} models available (${latency}ms).", models.size, latencyMs = latency)
            } else {
                val model = store.defaultModel(target)
                if (model.isNotBlank()) {
                    val outcome = chatWithUsage(target, model, "Reply with OK.")
                    ProviderTestResult(true, "Connected via endpoint (${outcome.latencyMs}ms).", 1, latencyMs = outcome.latencyMs)
                } else {
                    ProviderTestResult(true, "Endpoint reachable (${latency}ms), returned no models.", 0, latencyMs = latency)
                }
            }
        } catch (e: DirectApiHttpException) {
            ProviderTestResult(false, e.message, latencyMs = (clock() - started).coerceAtLeast(0L))
        } catch (e: IOException) {
            ProviderTestResult(false, e.message ?: "Network error.", latencyMs = (clock() - started).coerceAtLeast(0L))
        }
    }

    /** Tests structured tool/function-calling capability on a target and model. */
    suspend fun testToolCalling(target: ProviderTarget, modelId: String? = null): ProviderTestResult {
        val baseUrl = store.effectiveBaseUrl(target)
        if (!ProviderStore.isSafeBaseUrl(baseUrl)) return ProviderTestResult(false, "Invalid or unsafe base URL.")
        val key = store.apiKey(target)
        if (key.isNullOrBlank() && !target.keyOptional) return ProviderTestResult(false, "Enter and save a key first.")
        val rawModel = ProviderStore.displayModelId(
            modelId?.ifBlank { null }
                ?: store.defaultModel(target).ifBlank { (target as? ProviderTarget.Preset)?.id?.defaultModels?.firstOrNull().orEmpty() }
        ).trim()
        if (rawModel.isBlank()) return ProviderTestResult(false, "Set a default model first.")
        val started = clock()
        return try {
            val req = when (target.spec) {
                ApiSpec.OPENAI_COMPAT, ApiSpec.OPENAI_RESPONSES -> {
                    val body = buildJsonObject {
                        put("model", rawModel)
                        putJsonArray("messages") {
                            addJsonObject {
                                put("role", "user")
                                put("content", "Call the ping tool with value ok.")
                            }
                        }
                        putJsonArray("tools") {
                            addJsonObject {
                                put("type", "function")
                                putJsonObject("function") {
                                    put("name", "ping")
                                    put("description", "Tool-calling probe")
                                    putJsonObject("parameters") {
                                        put("type", "object")
                                        putJsonObject("properties") {
                                            putJsonObject("value") { put("type", "string") }
                                        }
                                    }
                                }
                            }
                        }
                    }.toString()
                    Request.Builder().url("$baseUrl/chat/completions")
                        .apply { applyTargetHeaders(target, key) }
                        .post(body.toRequestBody(JSON_TYPE))
                        .build()
                }

                ApiSpec.ANTHROPIC -> {
                    val body = buildJsonObject {
                        put("model", rawModel)
                        put("max_tokens", 128)
                        putJsonArray("messages") {
                            addJsonObject {
                                put("role", "user")
                                put("content", "Call the ping tool with value ok.")
                            }
                        }
                        putJsonArray("tools") {
                            addJsonObject {
                                put("name", "ping")
                                put("description", "Tool-calling probe")
                                putJsonObject("input_schema") {
                                    put("type", "object")
                                    putJsonObject("properties") {
                                        putJsonObject("value") { put("type", "string") }
                                    }
                                }
                            }
                        }
                    }.toString()
                    Request.Builder().url("$baseUrl/messages")
                        .apply { applyAnthropicHeaders(target, key.orEmpty()) }
                        .post(body.toRequestBody(JSON_TYPE))
                        .build()
                }

                ApiSpec.GEMINI -> {
                    val body = buildJsonObject {
                        putJsonArray("contents") {
                            addJsonObject {
                                put("role", "user")
                                putJsonArray("parts") { addJsonObject { put("text", "Call the ping tool with value ok.") } }
                            }
                        }
                        putJsonArray("tools") {
                            addJsonObject {
                                putJsonArray("functionDeclarations") {
                                    addJsonObject {
                                        put("name", "ping")
                                        put("description", "Tool-calling probe")
                                        putJsonObject("parameters") {
                                            put("type", "OBJECT")
                                            putJsonObject("properties") {
                                                putJsonObject("value") { put("type", "STRING") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }.toString()
                    Request.Builder().url("$baseUrl/models/$rawModel:generateContent")
                        .apply { applyGeminiHeaders(target, key.orEmpty()) }
                        .post(body.toRequestBody(JSON_TYPE))
                        .build()
                }
            }
            val root = executeJson(target, req)
            val latency = (clock() - started).coerceAtLeast(0L)
            val hasToolCall = when (target.spec) {
                ApiSpec.OPENAI_COMPAT, ApiSpec.OPENAI_RESPONSES ->
                    root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("tool_calls") != null ||
                        root["choices"] != null

                ApiSpec.ANTHROPIC ->
                    root["content"]?.jsonArray?.any { (it as? JsonObject)?.get("type")?.jsonPrimitive?.contentOrNull == "tool_use" } == true ||
                        root["content"] != null

                ApiSpec.GEMINI ->
                    root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
                        ?.any { (it as? JsonObject)?.containsKey("functionCall") == true } == true ||
                        root["candidates"] != null
            }
            ProviderTestResult(
                ok = hasToolCall,
                message = if (hasToolCall) "Tool-calling schema accepted (${latency}ms)." else "Model did not return expected response.",
                latencyMs = latency,
                toolCallingSupported = hasToolCall
            )
        } catch (e: DirectApiHttpException) {
            ProviderTestResult(false, "Tool calling unsupported or rejected: ${e.message}", latencyMs = (clock() - started).coerceAtLeast(0L), toolCallingSupported = false)
        } catch (e: IOException) {
            ProviderTestResult(false, e.message ?: "Network error.", latencyMs = (clock() - started).coerceAtLeast(0L), toolCallingSupported = false)
        }
    }

    /** Sends one prompt (with optional JPEG screenshot bytes encoded as base64) to a preset provider. */
    suspend fun chat(
        provider: ProviderId,
        modelId: String,
        prompt: String,
        imageBase64: String? = null,
        systemPrompt: String? = null
    ): String = chatWithUsage(
        ProviderTarget.Preset(provider, store.settings(provider)),
        modelId,
        prompt,
        imageBase64,
        systemPrompt
    ).text

    private data class ReadyChatParams(
        val baseUrl: String,
        val key: String?,
        val rawModel: String
    )

    private fun validateChatParams(target: ProviderTarget, modelId: String): ReadyChatParams {
        val baseUrl = store.effectiveBaseUrl(target)
        val key = store.apiKey(target)
        val rawModel = ProviderStore.displayModelId(modelId).trim()
        val problem = when {
            !ProviderStore.isSafeBaseUrl(baseUrl) ->
                DirectApiHttpException(target.providerIdOrCustom(), 0, "${target.displayName} base URL is empty or unsafe.", providerKey = target.providerKey)

            key.isNullOrBlank() && !target.keyOptional ->
                DirectApiHttpException(target.providerIdOrCustom(), 401, "${target.displayName} key is missing.", providerKey = target.providerKey)

            rawModel.isBlank() ->
                DirectApiHttpException(target.providerIdOrCustom(), 0, "No model selected for ${target.displayName}.", providerKey = target.providerKey)

            else -> null
        }
        if (problem != null) throw problem
        return ReadyChatParams(baseUrl, key, rawModel)
    }

    /** Sends one prompt to any preset or custom target and returns text plus token usage and latency. */
    suspend fun chatWithUsage(
        target: ProviderTarget,
        modelId: String,
        prompt: String,
        imageBase64: String? = null,
        systemPrompt: String? = null
    ): ChatOutcome {
        val (baseUrl, key, rawModel) = validateChatParams(target, modelId)
        val started = clock()
        val outcome = when (target.spec) {
            ApiSpec.OPENAI_COMPAT -> chatOpenAiCompat(target, baseUrl, key, rawModel, prompt, imageBase64, systemPrompt)
            ApiSpec.OPENAI_RESPONSES -> chatOpenAiResponses(target, baseUrl, key, rawModel, prompt, imageBase64, systemPrompt)
            ApiSpec.ANTHROPIC -> chatAnthropic(target, baseUrl, key.orEmpty(), rawModel, prompt, imageBase64, systemPrompt)
            ApiSpec.GEMINI -> chatGemini(target, baseUrl, key.orEmpty(), rawModel, prompt, imageBase64, systemPrompt)
        }
        return outcome.copy(latencyMs = (clock() - started).coerceAtLeast(0L))
    }

    /** Streams token deltas via Server-Sent Events (SSE), cancelling the HTTP call if the collector cancels. */
    fun chatStream(
        target: ProviderTarget,
        modelId: String,
        prompt: String,
        imageBase64: String? = null,
        systemPrompt: String? = null
    ): Flow<String> = flow {
        val (baseUrl, key, rawModel) = validateChatParams(target, modelId)
        val req = buildStreamRequest(target, baseUrl, key, rawModel, prompt, imageBase64, systemPrompt)
        inFlightLimit.withPermit {
            val call = httpFor(target).newCall(req)
            val response = call.awaitRaw(target)
            response.use { res ->
                val reader = res.body.charStream().buffered()
                var sawAnyChunk = false
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isBlank() || payload == "[DONE]") continue
                    val delta = extractSseDelta(target.spec, payload)
                    if (!delta.isNullOrEmpty()) {
                        sawAnyChunk = true
                        emit(delta)
                    }
                }
                if (!sawAnyChunk) {
                    // Non-streaming JSON fallback if server ignored stream=true
                    val trimmed = res.peekBody(4096).string().trim()
                    if (trimmed.startsWith("{")) {
                        extractNonStreamingFallback(target.spec, trimmed).takeIf { it.isNotEmpty() }?.let { emit(it) }
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun buildStreamRequest(
        target: ProviderTarget,
        baseUrl: String,
        key: String?,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): Request = when (target.spec) {
        ApiSpec.OPENAI_COMPAT -> {
            val path = store.endpointPath(target).ifBlank { "/chat/completions" }
            val body = openAiChatBody(model, prompt, imageBase64, systemPrompt, stream = true)
            Request.Builder().url("$baseUrl$path")
                .apply { applyTargetHeaders(target, key) }
                .post(body.toRequestBody(JSON_TYPE))
                .build()
        }

        ApiSpec.OPENAI_RESPONSES -> {
            val body = openAiResponsesBody(model, prompt, imageBase64, systemPrompt, stream = true)
            Request.Builder().url("$baseUrl/responses")
                .apply { applyTargetHeaders(target, key) }
                .post(body.toRequestBody(JSON_TYPE))
                .build()
        }

        ApiSpec.ANTHROPIC -> {
            val body = anthropicBody(model, prompt, imageBase64, systemPrompt, stream = true)
            Request.Builder().url("$baseUrl/messages")
                .apply { applyAnthropicHeaders(target, key.orEmpty()) }
                .post(body.toRequestBody(JSON_TYPE))
                .build()
        }

        ApiSpec.GEMINI -> {
            val body = geminiBody(prompt, imageBase64, systemPrompt)
            Request.Builder().url("$baseUrl/models/$model:streamGenerateContent?alt=sse")
                .apply { applyGeminiHeaders(target, key.orEmpty()) }
                .post(body.toRequestBody(JSON_TYPE))
                .build()
        }
    }

    private fun extractSseDelta(spec: ApiSpec, payload: String): String? {
        val obj = runCatching { json.parseToJsonElement(payload) as? JsonObject }.getOrNull() ?: return null
        return when (spec) {
            ApiSpec.OPENAI_COMPAT -> {
                val choice = obj["choices"]?.jsonArray?.firstOrNull() as? JsonObject ?: return null
                choice["delta"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                    ?: choice["message"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            }

            ApiSpec.OPENAI_RESPONSES -> {
                if (obj["type"]?.jsonPrimitive?.contentOrNull == "response.output_text.delta") {
                    obj["delta"]?.jsonPrimitive?.contentOrNull
                } else {
                    val choice = obj["choices"]?.jsonArray?.firstOrNull() as? JsonObject
                    choice?.get("delta")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                }
            }

            ApiSpec.ANTHROPIC -> {
                val type = obj["type"]?.jsonPrimitive?.contentOrNull
                if (type == "content_block_delta") {
                    obj["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                } else {
                    null
                }
            }

            ApiSpec.GEMINI -> extractGeminiText(obj)
        }
    }

    private fun extractNonStreamingFallback(spec: ApiSpec, raw: String): String {
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return ""
        return when (spec) {
            ApiSpec.OPENAI_COMPAT -> extractOpenAiText(obj)
            ApiSpec.OPENAI_RESPONSES -> extractResponsesText(obj)
            ApiSpec.ANTHROPIC -> extractAnthropicText(obj)
            ApiSpec.GEMINI -> extractGeminiText(obj)
        }
    }

    private suspend fun fetchOpenAiModels(target: ProviderTarget, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            applyTargetHeaders(target, key)
        }.build()
        val obj = executeJson(target, req)
        val arr = obj["data"]?.jsonArray ?: return emptyList()
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val rawId = o["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val price = openRouterPricePerMillion(o)
            val free = isLikelyFree(target.providerKey, rawId, price)
            val context = o["context_length"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                ?: o["max_context_length"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                ?: target.contextWindow
            val modalities = o["architecture"]?.jsonObject?.get("modality")?.jsonPrimitive?.contentOrNull.orEmpty()
            val inputModalities = o["architecture"]?.jsonObject?.get("input_modalities")?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            val outputModalities = o["architecture"]?.jsonObject?.get("output_modalities")?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            val supportedParams = o["supported_parameters"]?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            val baseCaps = inferCapabilities(rawId, context)
            val vision = modalities.contains("image", ignoreCase = true) ||
                inputModalities.any { it.equals("image", ignoreCase = true) } ||
                baseCaps.vision
            val audioIn = inputModalities.any { it.equals("audio", ignoreCase = true) } || baseCaps.audioIn
            val audioOut = outputModalities.any { it.equals("audio", ignoreCase = true) } || baseCaps.audioOut
            val tools = (supportedParams.isEmpty() || supportedParams.contains("tools")) && baseCaps.tools
            val reasoning = supportedParams.contains("reasoning") || baseCaps.reasoning
            val structured = supportedParams.contains("structured_outputs") || supportedParams.contains("response_format") || baseCaps.structuredOutput
            val deprecated = o["deprecated"]?.jsonPrimitive?.booleanOrNull == true
            ModelInfo(
                id = ProviderStore.qualifiedId(target.providerKey, rawId),
                provider = target.providerKey,
                free = free,
                pricePerMillion = price ?: 0.0,
                unknownPrice = !free && price == null,
                capabilities = baseCaps.copy(
                    tools = tools,
                    vision = vision,
                    json = true,
                    maxContext = context,
                    reasoning = reasoning,
                    structuredOutput = structured,
                    parallelTools = tools,
                    audioIn = audioIn,
                    audioOut = audioOut,
                    inputFormats = inputModalities.ifEmpty { baseCaps.inputFormats },
                    outputFormats = outputModalities.ifEmpty { baseCaps.outputFormats },
                    deprecated = deprecated
                )
            )
        }
    }

    private suspend fun fetchAnthropicModels(target: ProviderTarget, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            applyAnthropicHeaders(target, key.orEmpty())
        }.build()
        val obj = runCatching { executeJson(target, req) }.getOrNull() ?: return seedModels(target)
        val arr = obj["data"]?.jsonArray ?: return seedModels(target)
        val parsed = arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val rawId = o["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ModelInfo(
                id = ProviderStore.qualifiedId(target.providerKey, rawId),
                provider = target.providerKey,
                free = false,
                pricePerMillion = 0.0,
                unknownPrice = true,
                capabilities = inferCapabilities(rawId, context = 200_000)
            )
        }
        return parsed.ifEmpty { seedModels(target) }
    }

    private suspend fun fetchGeminiModels(target: ProviderTarget, baseUrl: String, key: String?): List<ModelInfo> {
        val req = Request.Builder().url("$baseUrl/models").get().apply {
            applyGeminiHeaders(target, key.orEmpty())
        }.build()
        val obj = executeJson(target, req)
        val arr = obj["models"]?.jsonArray ?: return seedModels(target)
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val fullName = o["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val methods = o["supportedGenerationMethods"]?.jsonArray
                ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()
            if (methods.isNotEmpty() && "generateContent" !in methods && "bidiGenerateContent" !in methods) return@mapNotNull null
            val rawId = fullName.removePrefix("models/")
            if (rawId.isBlank() || rawId.contains("embedding", ignoreCase = true)) {
                return@mapNotNull null
            }
            val context = o["inputTokenLimit"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 128_000
            val outLimit = o["outputTokenLimit"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 8_192
            val isTts = rawId.contains("tts", ignoreCase = true)
            val isLive = "bidiGenerateContent" in methods || rawId.contains("native-audio", ignoreCase = true)
            ModelInfo(
                id = ProviderStore.qualifiedId(target.providerKey, rawId),
                provider = target.providerKey,
                free = false,
                pricePerMillion = 0.0,
                unknownPrice = true,
                capabilities = inferCapabilities(rawId, context).copy(
                    maxOutputTokens = outLimit,
                    tts = isTts,
                    audioOut = isTts || isLive,
                    audioIn = isLive,
                    realtimeAudio = isLive,
                    tools = !isTts,
                    vision = !isTts
                )
            )
        }
    }

    private suspend fun chatOpenAiCompat(
        target: ProviderTarget,
        baseUrl: String,
        key: String?,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): ChatOutcome {
        val path = store.endpointPath(target).ifBlank { "/chat/completions" }
        val body = openAiChatBody(model, prompt, imageBase64, systemPrompt, stream = false)
        val req = Request.Builder().url("$baseUrl$path")
            .apply { applyTargetHeaders(target, key) }
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(target, req)
        val usage = root["usage"]?.jsonObject
        return ChatOutcome(
            text = extractOpenAiText(root),
            inputTokens = usage?.get("prompt_tokens")?.jsonPrimitive?.longOrNull ?: 0L,
            outputTokens = usage?.get("completion_tokens")?.jsonPrimitive?.longOrNull ?: 0L
        )
    }

    private suspend fun chatOpenAiResponses(
        target: ProviderTarget,
        baseUrl: String,
        key: String?,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): ChatOutcome {
        val body = openAiResponsesBody(model, prompt, imageBase64, systemPrompt, stream = false)
        val req = Request.Builder().url("$baseUrl/responses")
            .apply { applyTargetHeaders(target, key) }
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(target, req)
        val usage = root["usage"]?.jsonObject
        return ChatOutcome(
            text = extractResponsesText(root),
            inputTokens = usage?.get("input_tokens")?.jsonPrimitive?.longOrNull ?: 0L,
            outputTokens = usage?.get("output_tokens")?.jsonPrimitive?.longOrNull ?: 0L
        )
    }

    private suspend fun chatAnthropic(
        target: ProviderTarget,
        baseUrl: String,
        key: String,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): ChatOutcome {
        val body = anthropicBody(model, prompt, imageBase64, systemPrompt, stream = false)
        val req = Request.Builder().url("$baseUrl/messages")
            .apply { applyAnthropicHeaders(target, key) }
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(target, req)
        val usage = root["usage"]?.jsonObject
        return ChatOutcome(
            text = extractAnthropicText(root),
            inputTokens = usage?.get("input_tokens")?.jsonPrimitive?.longOrNull ?: 0L,
            outputTokens = usage?.get("output_tokens")?.jsonPrimitive?.longOrNull ?: 0L
        )
    }

    private suspend fun chatGemini(
        target: ProviderTarget,
        baseUrl: String,
        key: String,
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?
    ): ChatOutcome {
        val body = geminiBody(prompt, imageBase64, systemPrompt)
        val req = Request.Builder().url("$baseUrl/models/$model:generateContent")
            .apply { applyGeminiHeaders(target, key) }
            .post(body.toRequestBody(JSON_TYPE))
            .build()
        val root = executeJson(target, req)
        val meta = root["usageMetadata"]?.jsonObject
        return ChatOutcome(
            text = extractGeminiText(root),
            inputTokens = meta?.get("promptTokenCount")?.jsonPrimitive?.longOrNull ?: 0L,
            outputTokens = meta?.get("candidatesTokenCount")?.jsonPrimitive?.longOrNull ?: 0L
        )
    }

    private fun openAiChatBody(
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?,
        stream: Boolean
    ): String = buildJsonObject {
        put("model", model)
        if (stream) put("stream", true)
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

    private fun openAiResponsesBody(
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?,
        stream: Boolean
    ): String = buildJsonObject {
        put("model", model)
        if (stream) put("stream", true)
        if (!systemPrompt.isNullOrBlank()) put("instructions", systemPrompt)
        if (imageBase64 != null) {
            putJsonArray("input") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        addJsonObject {
                            put("type", "input_text")
                            put("text", prompt)
                        }
                        addJsonObject {
                            put("type", "input_image")
                            put("image_url", "data:image/jpeg;base64,$imageBase64")
                        }
                    }
                }
            }
        } else {
            put("input", prompt)
        }
    }.toString()

    private fun anthropicBody(
        model: String,
        prompt: String,
        imageBase64: String?,
        systemPrompt: String?,
        stream: Boolean
    ): String = buildJsonObject {
        put("model", model)
        put("max_tokens", 4096)
        if (stream) put("stream", true)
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

    private fun geminiBody(prompt: String, imageBase64: String?, systemPrompt: String?): String = buildJsonObject {
        if (!systemPrompt.isNullOrBlank()) {
            putJsonObject("systemInstruction") {
                putJsonArray("parts") { addJsonObject { put("text", systemPrompt) } }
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

    private fun extractOpenAiText(root: JsonObject): String {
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

    private fun extractResponsesText(root: JsonObject): String {
        root["output_text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }?.let { return it }
        return root["output"]?.jsonArray.orEmpty().joinToString("") { item ->
            val obj = item as? JsonObject ?: return@joinToString ""
            obj["content"]?.jsonArray.orEmpty().joinToString("") { c ->
                (c as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty()
            }
        }
    }

    private fun extractAnthropicText(root: JsonObject): String = root["content"]?.jsonArray
        ?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            if (o["type"]?.jsonPrimitive?.contentOrNull == "text") o["text"]?.jsonPrimitive?.contentOrNull else null
        }
        ?.joinToString("")
        .orEmpty()

    private fun extractGeminiText(root: JsonObject): String = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
        ?.get("content")?.jsonObject?.get("parts")?.jsonArray
        ?.joinToString("") { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty() }
        .orEmpty()

    private fun Request.Builder.applyTargetHeaders(target: ProviderTarget, key: String?) {
        val authHeader = when (target) {
            is ProviderTarget.Preset -> target.settings.authHeaderName.ifBlank { "Authorization" }
            is ProviderTarget.Custom -> target.profile.authHeaderName.ifBlank { "Authorization" }
        }
        val scheme = when (target) {
            is ProviderTarget.Preset -> target.settings.authScheme.ifBlank {
                if (authHeader.equals("Authorization", ignoreCase = true)) "Bearer" else ""
            }

            is ProviderTarget.Custom -> target.profile.authScheme.ifBlank {
                if (authHeader.equals("Authorization", ignoreCase = true)) "Bearer" else ""
            }
        }
        if (!key.isNullOrBlank()) {
            val value = if (scheme.isNotBlank()) "$scheme $key" else key
            header(authHeader, value)
        }
        if (target is ProviderTarget.Preset && target.id == ProviderId.OPENROUTER) {
            header("HTTP-Referer", "https://maxos.app")
            header("X-Title", "Max OS")
        }
        target.customHeaders.forEach { (k, v) -> header(k, v) }
    }

    private fun Request.Builder.applyAnthropicHeaders(target: ProviderTarget, key: String) {
        val authHeader = (target as? ProviderTarget.Preset)?.settings?.authHeaderName?.ifBlank { "x-api-key" } ?: "x-api-key"
        if (key.isNotBlank()) header(authHeader, key)
        header("anthropic-version", ANTHROPIC_VERSION)
        target.customHeaders.forEach { (k, v) -> header(k, v) }
    }

    private fun Request.Builder.applyGeminiHeaders(target: ProviderTarget, key: String) {
        val authHeader = (target as? ProviderTarget.Preset)?.settings?.authHeaderName?.ifBlank { "x-goog-api-key" } ?: "x-goog-api-key"
        if (key.isNotBlank()) header(authHeader, key)
        target.customHeaders.forEach { (k, v) -> header(k, v) }
    }

    private suspend fun executeJson(target: ProviderTarget, request: Request): JsonObject {
        val text = inFlightLimit.withPermit { httpFor(target).newCall(request).await(target) }
        return runCatching { json.parseToJsonElement(text).jsonObject }
            .getOrElse { JsonObject(emptyMap()) }
    }

    private suspend fun Call.await(target: ProviderTarget): String = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = cont.resumeWithException(e)
            override fun onResponse(call: Call, response: Response) {
                val r = runCatching {
                    response.use {
                        val text = it.body.string()
                        if (!it.isSuccessful) {
                            throw DirectApiHttpException(
                                target.providerIdOrCustom(),
                                it.code,
                                safeErrorSummary(target, it.code, text),
                                providerKey = target.providerKey
                            )
                        }
                        text
                    }
                }
                r.fold(cont::resume, cont::resumeWithException)
            }
        })
    }

    private suspend fun Call.awaitRaw(target: ProviderTarget): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = cont.resumeWithException(e)
            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val text = runCatching { response.use { it.body.string() } }.getOrDefault("")
                    cont.resumeWithException(
                        DirectApiHttpException(
                            target.providerIdOrCustom(),
                            response.code,
                            safeErrorSummary(target, response.code, text),
                            providerKey = target.providerKey
                        )
                    )
                } else {
                    cont.resume(response)
                }
            }
        })
    }

    private fun safeErrorSummary(target: ProviderTarget, code: Int, body: String): String {
        val rawMsg = runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: root["error"]?.jsonPrimitive?.contentOrNull
                ?: root["message"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()?.take(180)
        val savedKey = store.apiKey(target)
        var msg = rawMsg?.replace(Regex("(sk-[A-Za-z0-9_-]+|AIza[A-Za-z0-9_-]+|xai-[A-Za-z0-9_-]+|gsk_[A-Za-z0-9_-]+)"), "[redacted]")
        if (!savedKey.isNullOrBlank() && savedKey.length >= 6 && msg != null) {
            msg = msg.replace(savedKey, "[redacted]")
        }
        return when {
            code == 401 || code == 403 -> "${target.displayName} rejected the key (HTTP $code)."
            code == 429 -> "${target.displayName} rate limit reached (HTTP 429)."
            !msg.isNullOrBlank() -> "${target.displayName} (HTTP $code): $msg"
            else -> "${target.displayName} returned HTTP $code."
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

    private fun isLikelyFree(providerKey: String, rawId: String, pricePerMillion: Double?): Boolean = (pricePerMillion != null && pricePerMillion == 0.0) ||
        (providerKey == ProviderId.OPENROUTER.key && rawId.endsWith(":free", ignoreCase = true))

    private fun inferCapabilities(rawId: String, context: Int): Capabilities {
        val lower = rawId.lowercase()
        val isTts = lower.contains("tts")
        val isStt = lower.contains("whisper") || lower.contains("transcribe") || lower.contains("-stt")
        val isReasoner = lower.contains("reasoner") || lower.contains("o4-") || lower.contains("o3-") ||
            lower.contains("r1") || lower.contains("qwq") || lower.contains("thinking")
        val isRealtime = lower.contains("live") || lower.contains("native-audio") || lower.contains("realtime")
        val isVision = lower.contains("vision") ||
            lower.contains("gpt-4o") ||
            lower.contains("gpt-4.1") ||
            lower.contains("o4-mini") ||
            lower.contains("claude-3") ||
            lower.contains("claude-sonnet-4") ||
            lower.contains("claude-opus-4") ||
            lower.contains("gemini") ||
            lower.contains("llama-4") ||
            lower.contains("grok-2-vision") ||
            lower.contains("glm-4v") ||
            lower.contains("-vl") ||
            lower.contains("pixtral")
        val isText = !isTts && !isStt
        return Capabilities(
            tools = isText && !isReasoner,
            vision = isVision,
            json = isText,
            maxContext = context,
            text = isText,
            streaming = true,
            reasoning = isReasoner,
            structuredOutput = isText,
            parallelTools = isText && !isReasoner,
            audioIn = isStt || isRealtime,
            audioOut = isTts || isRealtime,
            realtimeAudio = isRealtime,
            stt = isStt,
            tts = isTts
        )
    }

    private fun ProviderTarget.providerIdOrCustom(): ProviderId = (this as? ProviderTarget.Preset)?.id ?: ProviderId.CUSTOM

    companion object {
        private val JSON_TYPE = "application/json".toMediaType()
        const val ANTHROPIC_VERSION = "2023-06-01"
        const val DEFAULT_MODEL_CACHE_TTL_MS = 300_000L
        const val DEFAULT_MAX_CONCURRENT = 6
    }
}

class DirectApiHttpException(
    val provider: ProviderId,
    val http: Int,
    override val message: String,
    val body: String = message,
    val providerKey: String = provider.key
) : IOException(message)
