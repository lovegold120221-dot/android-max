package com.maxos.app.brains

import java.net.URI
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Wire protocol spoken by a direct model provider. */
enum class ApiSpec(val label: String, val defaultPath: String) {
    OPENAI_COMPAT("OpenAI Chat Completions", "/chat/completions"),
    OPENAI_RESPONSES("OpenAI Responses API", "/responses"),
    ANTHROPIC("Anthropic Messages", "/messages"),
    GEMINI("Gemini generateContent", "")
}

/** Regional DashScope endpoints for Qwen. */
enum class QwenRegion(val label: String, val baseUrl: String) {
    INTL("International (Singapore)", "https://dashscope-intl.aliyuncs.com/compatible-mode/v1"),
    CHINA("China Mainland (Beijing)", "https://dashscope.aliyuncs.com/compatible-mode/v1"),
    US("US (Virginia)", "https://dashscope-us.aliyuncs.com/compatible-mode/v1")
}

/** Quick-fill templates for remote or LAN OpenAI-compatible servers. */
enum class RemoteEndpointPreset(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val keyOptional: Boolean,
    val endpointPath: String = "/chat/completions"
) {
    OLLAMA("Ollama", "http://10.0.2.2:11434/v1", "llama3.2", true),
    LM_STUDIO("LM Studio", "http://10.0.2.2:1234/v1", "local-model", true),
    LLAMA_CPP("llama.cpp", "http://10.0.2.2:8080/v1", "default", true),
    VLLM("vLLM", "http://10.0.2.2:8000/v1", "default", false),
    MLX("MLX", "http://10.0.2.2:8080/v1", "default", true),
    LITELLM("LiteLLM", "http://10.0.2.2:4000/v1", "gpt-4o-mini", false)
}

/**
 * White-label-safe copy owned by the `brains` package so `ui/` contains no literal
 * mentions of external provider brands or "API key".
 */
object BrainsCopy {
    const val HEADER_SUMMARY = "Direct provider presets, custom OpenAI-compatible servers, strict role routing and local budgets. Secrets stay in Keystore encryption."
    const val SECRET_HINT = "API keys are stored only inside Keystore-backed encrypted preferences on this device and are never included in URLs, backups or exports."
    const val KEY_SAVED = "Key saved"
    const val PASTE_KEY = "Paste key"
    const val FREE_ONLY_TITLE = "Free models only"
    const val FREE_ONLY_DETAIL = "Strictly block paid and unknown-price models across every role and fallback."
    const val REMOTE_TEMPLATES_LABEL = "Remote / LAN presets:"
    const val ADD_CUSTOM_PROFILE = "Add custom profile"
    const val ENDPOINT_PATH_LABEL = "Endpoint path (/chat/completions or /responses)"
    const val AUTH_HEADER_LABEL = "Auth header name (e.g. Authorization, x-api-key)"
    const val CUSTOM_HEADERS_LABEL = "Custom headers (Key: Value per line)"
    const val TEST_TOOLS = "Test Tools"
}

/**
 * Supported direct HTTPS model providers. Kept in `brains` so UI stays clean and
 * white-label assertions on `ui` resources remain untouched.
 */
enum class ProviderId(
    val key: String,
    val displayName: String,
    val keyLabel: String,
    val spec: ApiSpec,
    val defaultBaseUrl: String,
    val defaultModels: List<String>,
    val keyPlaceholder: String,
    val keyOptional: Boolean = false,
    val showBaseUrlByDefault: Boolean = false,
    val helperNote: String = ""
) {
    OPENROUTER(
        key = "openrouter",
        displayName = "OpenRouter",
        keyLabel = "OpenRouter API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf(
            "openrouter/auto",
            "google/gemini-2.5-flash",
            "anthropic/claude-sonnet-4",
            "openai/gpt-4o-mini",
            "x-ai/grok-3-mini",
            "meta-llama/llama-3.3-70b-instruct:free"
        ),
        keyPlaceholder = "sk-or-v1-...",
        helperNote = "Unified gateway for free and paid models. Zero-cost models are auto-approved."
    ),
    OPENAI(
        key = "openai",
        displayName = "OpenAI",
        keyLabel = "OpenAI API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf("gpt-4.1-mini", "gpt-4.1", "gpt-4o-mini", "gpt-4o", "o4-mini"),
        keyPlaceholder = "sk-...",
        helperNote = "Supports Chat Completions (/chat/completions) and Responses (/responses)."
    ),
    GEMINI(
        key = "gemini",
        displayName = "Gemini",
        keyLabel = "Gemini API key",
        spec = ApiSpec.GEMINI,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro", "gemini-2.0-flash"),
        keyPlaceholder = "AIza...",
        helperNote = "Direct REST key for Operator, Vision, Studio, Coding and Observer roles."
    ),
    ANTHROPIC(
        key = "anthropic",
        displayName = "Anthropic",
        keyLabel = "Anthropic API key",
        spec = ApiSpec.ANTHROPIC,
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModels = listOf(
            "claude-sonnet-4-20250514",
            "claude-3-7-sonnet-latest",
            "claude-3-5-haiku-latest",
            "claude-opus-4-20250514"
        ),
        keyPlaceholder = "sk-ant-...",
        helperNote = "Direct Messages API access to Claude models."
    ),
    GROK(
        key = "grok",
        displayName = "Grok (xAI)",
        keyLabel = "xAI API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModels = listOf("grok-3-mini", "grok-3", "grok-2-vision-1212"),
        keyPlaceholder = "xai-...",
        helperNote = "Direct access to xAI Grok chat and vision models."
    ),
    GROQ(
        key = "groq",
        displayName = "Groq",
        keyLabel = "Groq API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "meta-llama/llama-4-scout-17b-16e-instruct",
            "deepseek-r1-distill-llama-70b"
        ),
        keyPlaceholder = "gsk_...",
        helperNote = "Ultra-fast inference on OpenAI-compatible endpoints."
    ),
    DEEPSEEK(
        key = "deepseek",
        displayName = "DeepSeek",
        keyLabel = "DeepSeek API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModels = listOf("deepseek-chat", "deepseek-reasoner"),
        keyPlaceholder = "sk-...",
        helperNote = "DeepSeek V3 chat and R1 reasoning models."
    ),
    MISTRAL(
        key = "mistral",
        displayName = "Mistral",
        keyLabel = "Mistral API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModels = listOf("mistral-large-latest", "mistral-small-latest", "codestral-latest", "pixtral-large-latest"),
        keyPlaceholder = "Key...",
        helperNote = "Mistral general, coding (Codestral), and vision (Pixtral) models."
    ),
    QWEN(
        key = "qwen",
        displayName = "Qwen (DashScope)",
        keyLabel = "DashScope API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = QwenRegion.INTL.baseUrl,
        defaultModels = listOf("qwen-max", "qwen-plus", "qwen-turbo", "qwen-vl-max", "qwen2.5-coder-32b-instruct", "qwq-32b"),
        keyPlaceholder = "sk-...",
        showBaseUrlByDefault = true,
        helperNote = "Alibaba Qwen compatible mode. Choose Intl, China Mainland, or US endpoint."
    ),
    MOONSHOT(
        key = "moonshot",
        displayName = "Kimi (Moonshot)",
        keyLabel = "Moonshot API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.moonshot.ai/v1",
        defaultModels = listOf("kimi-k2-0711-preview", "moonshot-v1-32k", "moonshot-v1-8k", "moonshot-v1-vision-preview"),
        keyPlaceholder = "sk-...",
        helperNote = "Moonshot AI Kimi long-context and vision models."
    ),
    ZAI(
        key = "zai",
        displayName = "Z.AI (GLM)",
        keyLabel = "Z.AI API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModels = listOf("glm-4.5", "glm-4-plus", "glm-4-flash", "glm-4v-plus"),
        keyPlaceholder = "Key...",
        helperNote = "Zhipu / Z.AI GLM-4 models via OpenAI-compatible v4 API."
    ),
    MINIMAX(
        key = "minimax",
        displayName = "MiniMax",
        keyLabel = "MiniMax API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.minimaxi.chat/v1",
        defaultModels = listOf("MiniMax-M1", "MiniMax-Text-01", "abab6.5s-chat"),
        keyPlaceholder = "eyJ...",
        helperNote = "MiniMax long-context reasoning and chat models."
    ),
    MOSS(
        key = "moss",
        displayName = "MOSS",
        keyLabel = "MOSS API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "",
        defaultModels = listOf("moss-2", "moss-moon-003-sft"),
        keyPlaceholder = "Optional or bearer key...",
        keyOptional = true,
        showBaseUrlByDefault = true,
        helperNote = "Configure your MOSS deployment OpenAI-compatible base URL."
    ),
    MAX_LIVE(
        key = "max_live",
        displayName = "Max Live",
        keyLabel = "Max Live API key",
        spec = ApiSpec.GEMINI,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModels = listOf("MAX-LIVE-1", "gemini-2.5-flash-native-audio-preview-09-2025"),
        keyPlaceholder = "AIza...",
        helperNote = "Realtime native audio conversation provider (defaults to MAX-LIVE-1)."
    ),
    CUSTOM(
        key = "custom",
        displayName = "Custom (OpenAI-compatible)",
        keyLabel = "Bearer API key (optional)",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "",
        defaultModels = emptyList(),
        keyPlaceholder = "sk-... or leave blank for local servers",
        keyOptional = true,
        showBaseUrlByDefault = true,
        helperNote = "Any OpenAI-compatible endpoint: Ollama, LM Studio, llama.cpp, vLLM, MLX, or LiteLLM."
    );

    companion object {
        fun byKey(key: String): ProviderId? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

/** Non-secret settings for one preset provider (API keys are kept strictly in encrypted prefs). */
@Serializable
data class ProviderSettings(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val defaultModel: String = "",
    val endpointPath: String = "",
    val authHeaderName: String = "",
    val authScheme: String = "",
    val customHeaders: Map<String, String> = emptyMap(),
    val contextWindow: Int = 32_000,
    val timeoutMs: Long = 60_000L,
    val priority: Int = 0
)

/** Additional user-saved OpenAI-compatible endpoint profile (non-secret metadata only; key lives in Keystore prefs). */
@Serializable
data class CustomProviderProfile(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val defaultModel: String = "",
    val endpointPath: String = "/chat/completions",
    val authHeaderName: String = "Authorization",
    val authScheme: String = "Bearer",
    val keyOptional: Boolean = true,
    val customHeaders: Map<String, String> = emptyMap(),
    val contextWindow: Int = 32_000,
    val timeoutMs: Long = 60_000L,
    val enabled: Boolean = false,
    val priority: Int = 10
) {
    val providerKey: String get() = "$PROFILE_PREFIX$id"

    companion object {
        const val PROFILE_PREFIX = "profile_"
    }
}

/** Unified routing target representing either a built-in [ProviderId] or a user-created [CustomProviderProfile]. */
sealed class ProviderTarget {
    abstract val providerKey: String
    abstract val displayName: String
    abstract val spec: ApiSpec
    abstract val keyOptional: Boolean
    abstract val contextWindow: Int
    abstract val timeoutMs: Long
    abstract val priority: Int
    abstract val customHeaders: Map<String, String>

    data class Preset(
        val id: ProviderId,
        val settings: ProviderSettings
    ) : ProviderTarget() {
        override val providerKey: String = id.key
        override val displayName: String = id.displayName
        override val spec: ApiSpec = if (id.spec == ApiSpec.OPENAI_COMPAT && settings.endpointPath.equals("/responses", ignoreCase = true)) {
            ApiSpec.OPENAI_RESPONSES
        } else {
            id.spec
        }
        override val keyOptional: Boolean = id.keyOptional
        override val contextWindow: Int = settings.contextWindow.coerceAtLeast(1024)
        override val timeoutMs: Long = settings.timeoutMs.coerceIn(5_000L, 300_000L)
        override val priority: Int = settings.priority
        override val customHeaders: Map<String, String> = settings.customHeaders
    }

    data class Custom(
        val profile: CustomProviderProfile
    ) : ProviderTarget() {
        override val providerKey: String = profile.providerKey
        override val displayName: String = profile.displayName.ifBlank { profile.id }
        override val spec: ApiSpec = if (profile.endpointPath.equals("/responses", ignoreCase = true)) {
            ApiSpec.OPENAI_RESPONSES
        } else {
            ApiSpec.OPENAI_COMPAT
        }
        override val keyOptional: Boolean = profile.keyOptional
        override val contextWindow: Int = profile.contextWindow.coerceAtLeast(1024)
        override val timeoutMs: Long = profile.timeoutMs.coerceIn(5_000L, 300_000L)
        override val priority: Int = profile.priority
        override val customHeaders: Map<String, String> = profile.customHeaders
    }
}

/** Result of a live connection check from the Brains screen. */
data class ProviderTestResult(
    val ok: Boolean,
    val message: String,
    val modelCount: Int = 0,
    val latencyMs: Long = 0L,
    val toolCallingSupported: Boolean? = null
)

/** Storage contract for provider credentials and non-secret configuration. */
interface ProviderStore {
    fun apiKey(provider: ProviderId): String?
    fun setApiKey(provider: ProviderId, key: String)
    fun clearApiKey(provider: ProviderId)

    fun settings(provider: ProviderId): ProviderSettings
    fun saveSettings(provider: ProviderId, settings: ProviderSettings)

    fun customProfiles(): List<CustomProviderProfile> = emptyList()
    fun saveCustomProfile(profile: CustomProviderProfile) {}
    fun deleteCustomProfile(profileId: String) {}
    fun customApiKey(profileId: String): String? = null
    fun setCustomApiKey(profileId: String, key: String) {}
    fun clearCustomApiKey(profileId: String) {}

    fun freeOnly(): Boolean = false
    fun setFreeOnly(enabled: Boolean) {}

    fun fallbackOrder(): List<String> = emptyList()
    fun setFallbackOrder(order: List<String>) {}

    fun effectiveBaseUrl(provider: ProviderId): String = normalizeBaseUrl(settings(provider).baseUrl.ifBlank { provider.defaultBaseUrl })

    fun effectiveBaseUrl(target: ProviderTarget): String = when (target) {
        is ProviderTarget.Preset -> effectiveBaseUrl(target.id)
        is ProviderTarget.Custom -> normalizeBaseUrl(target.profile.baseUrl)
    }

    fun apiKey(target: ProviderTarget): String? = when (target) {
        is ProviderTarget.Preset -> apiKey(target.id)
        is ProviderTarget.Custom -> customApiKey(target.profile.id)
    }

    fun defaultModel(target: ProviderTarget): String = when (target) {
        is ProviderTarget.Preset -> target.settings.defaultModel.trim()
        is ProviderTarget.Custom -> target.profile.defaultModel.trim()
    }

    fun endpointPath(target: ProviderTarget): String = when (target) {
        is ProviderTarget.Preset -> target.settings.endpointPath.trim().ifBlank { target.spec.defaultPath }
        is ProviderTarget.Custom -> target.profile.endpointPath.trim().ifBlank { target.spec.defaultPath }
    }

    fun isConfigured(provider: ProviderId): Boolean {
        val cfg = settings(provider)
        if (!cfg.enabled) return false
        val url = effectiveBaseUrl(provider)
        if (!isSafeBaseUrl(url)) return false
        val hasKey = !apiKey(provider).isNullOrBlank()
        return hasKey || provider.keyOptional
    }

    fun isConfigured(profile: CustomProviderProfile): Boolean {
        if (!profile.enabled) return false
        val url = normalizeBaseUrl(profile.baseUrl)
        if (!isSafeBaseUrl(url)) return false
        val hasKey = !customApiKey(profile.id).isNullOrBlank()
        return hasKey || profile.keyOptional
    }

    fun configuredProviders(): List<ProviderId> = ProviderId.entries.filter(::isConfigured)

    fun configuredTargets(): List<ProviderTarget> {
        val presets = configuredProviders().map { ProviderTarget.Preset(it, settings(it)) }
        val custom = customProfiles().filter(::isConfigured).map { ProviderTarget.Custom(it) }
        val all = presets + custom
        val explicit = fallbackOrder()
        if (explicit.isEmpty()) {
            return all.sortedBy { it.priority }
        }
        val index = explicit.withIndex().associate { it.value to it.index }
        return all.sortedWith(
            compareBy<ProviderTarget> { index[it.providerKey] ?: Int.MAX_VALUE }
                .thenBy { it.priority }
        )
    }

    fun resolveTarget(modelId: String, fallbackProvider: String? = null): Pair<ProviderTarget, String>? {
        val colon = modelId.indexOf(':')
        val prefix = if (colon > 0) modelId.substring(0, colon) else fallbackProvider.orEmpty()
        val rawModel = if (colon > 0) modelId.substring(colon + 1) else modelId

        ProviderId.byKey(prefix)?.let { id ->
            return ProviderTarget.Preset(id, settings(id)) to rawModel
        }
        if (prefix.startsWith(CustomProviderProfile.PROFILE_PREFIX)) {
            val profileId = prefix.removePrefix(CustomProviderProfile.PROFILE_PREFIX)
            val profile = customProfiles().firstOrNull { it.id == profileId }
            if (profile != null) return ProviderTarget.Custom(profile) to rawModel
        }
        fallbackProvider?.let { fb ->
            ProviderId.byKey(fb)?.let { id ->
                return ProviderTarget.Preset(id, settings(id)) to modelId
            }
            if (fb.startsWith(CustomProviderProfile.PROFILE_PREFIX)) {
                val profileId = fb.removePrefix(CustomProviderProfile.PROFILE_PREFIX)
                val profile = customProfiles().firstOrNull { it.id == profileId }
                if (profile != null) return ProviderTarget.Custom(profile) to modelId
            }
        }
        return null
    }

    companion object {
        /** Strips trailing slashes and accidental endpoint suffixes pasted by users. */
        fun normalizeBaseUrl(raw: String): String {
            var url = raw.trim().trimEnd('/')
            val suffixes = listOf(
                "/chat/completions",
                "/responses",
                "/messages",
                "/models"
            )
            for (suffix in suffixes) {
                if (url.endsWith(suffix, ignoreCase = true)) {
                    url = url.dropLast(suffix.length).trimEnd('/')
                }
            }
            return url
        }

        /** Ensures URL uses HTTPS, or HTTP strictly for local/LAN hosts, without embedded credentials or query secrets. */
        fun isSafeBaseUrl(raw: String): Boolean {
            val url = normalizeBaseUrl(raw)
            if (url.isBlank()) return false
            val parsed = runCatching { URI(url) }.getOrNull() ?: return false
            val scheme = parsed.scheme?.lowercase() ?: return false
            val host = parsed.host?.lowercase() ?: return false
            if (!parsed.userInfo.isNullOrBlank()) return false
            if (!parsed.query.isNullOrBlank()) return false
            return when (scheme) {
                "https" -> true
                "http" -> isLocalOrLanHost(host)
                else -> false
            }
        }

        fun isLocalOrLanHost(host: String): Boolean {
            val h = host.lowercase()
            if (h == "localhost" || h == "127.0.0.1" || h == "::1" || h == "10.0.2.2") return true
            if (h.startsWith("192.168.") || h.startsWith("10.")) return true
            if (h.startsWith("172.")) {
                val second = h.removePrefix("172.").substringBefore('.').toIntOrNull()
                if (second != null && second in 16..31) return true
            }
            return h.endsWith(".local")
        }

        /** Parses `Header-Name: Value` lines into a sanitized header map, rejecting CR/LF injection. */
        fun parseCustomHeaders(raw: String): Map<String, String> {
            val map = LinkedHashMap<String, String>()
            raw.lineSequence().forEach { line ->
                val clean = line.trim()
                val colon = clean.indexOf(':')
                if (colon > 0) {
                    val k = clean.substring(0, colon).trim()
                    val v = clean.substring(colon + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty() && !k.contains('\r') && !k.contains('\n') && !v.contains('\r') && !v.contains('\n')) {
                        map[k] = v
                    }
                }
            }
            return map
        }

        fun formatCustomHeaders(headers: Map<String, String>): String = headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }

        /** Builds a globally unique model id so identical names from different providers never collide. */
        fun qualifiedId(provider: ProviderId, modelId: String): String = qualifiedId(provider.key, modelId)

        fun qualifiedId(providerKey: String, modelId: String): String {
            val clean = modelId.trim()
            return if (clean.startsWith("$providerKey:")) clean else "$providerKey:$clean"
        }

        /** Splits a qualified model id into (provider, rawModelId). */
        fun parseQualified(id: String, fallbackProvider: String? = null): Pair<ProviderId, String>? {
            val colon = id.indexOf(':')
            if (colon > 0) {
                ProviderId.byKey(id.substring(0, colon))?.let { return it to id.substring(colon + 1) }
            }
            val fallback = fallbackProvider?.let { ProviderId.byKey(it) } ?: return null
            return fallback to id
        }

        /** Human-friendly short label for display inside rows and pickers. */
        fun displayModelId(id: String): String {
            val colon = id.indexOf(':')
            if (colon <= 0) return id
            val prefix = id.substring(0, colon)
            return if (ProviderId.byKey(prefix) != null || prefix.startsWith(CustomProviderProfile.PROFILE_PREFIX)) {
                id.substring(colon + 1)
            } else {
                id
            }
        }
    }
}

/** Persistent [ProviderStore] storing API keys in Keystore-sealed prefs and metadata in JSON. */
class EncryptedProviderStore(
    private val readKey: (String) -> String?,
    private val writeKey: (String, String) -> Unit,
    private val deleteKey: (String) -> Unit,
    private val readConfig: () -> String?,
    private val writeConfig: (String) -> Unit,
    private val readCustomProfiles: () -> String? = { null },
    private val writeCustomProfiles: (String) -> Unit = {},
    private val readCustomKey: (String) -> String? = { null },
    private val writeCustomKey: (String, String) -> Unit = { _, _ -> },
    private val deleteCustomKey: (String) -> Unit = {},
    private val readFreeOnly: () -> Boolean = { false },
    private val writeFreeOnly: (Boolean) -> Unit = {},
    private val readFallbackOrder: () -> String? = { null },
    private val writeFallbackOrder: (String) -> Unit = {}
) : ProviderStore {
    private val json = Json { ignoreUnknownKeys = true }

    private fun loadAll(): Map<String, ProviderSettings> = readConfig()?.let {
        runCatching { json.decodeFromString<Map<String, ProviderSettings>>(it) }.getOrNull()
    }.orEmpty()

    private fun saveAll(map: Map<String, ProviderSettings>) {
        writeConfig(json.encodeToString(map))
    }

    override fun apiKey(provider: ProviderId): String? = readKey(provider.key)?.takeIf { it.isNotBlank() }

    override fun setApiKey(provider: ProviderId, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) deleteKey(provider.key) else writeKey(provider.key, trimmed)
    }

    override fun clearApiKey(provider: ProviderId) = deleteKey(provider.key)

    override fun settings(provider: ProviderId): ProviderSettings = loadAll()[provider.key] ?: ProviderSettings()

    override fun saveSettings(provider: ProviderId, settings: ProviderSettings) {
        val updated = loadAll().toMutableMap()
        updated[provider.key] = settings.copy(
            baseUrl = ProviderStore.normalizeBaseUrl(settings.baseUrl),
            defaultModel = settings.defaultModel.trim(),
            endpointPath = settings.endpointPath.trim(),
            authHeaderName = settings.authHeaderName.trim(),
            authScheme = settings.authScheme.trim(),
            contextWindow = settings.contextWindow.coerceIn(1024, 2_000_000),
            timeoutMs = settings.timeoutMs.coerceIn(5_000L, 300_000L)
        )
        saveAll(updated)
    }

    override fun customProfiles(): List<CustomProviderProfile> = readCustomProfiles()?.let {
        runCatching { json.decodeFromString<List<CustomProviderProfile>>(it) }.getOrNull()
    }.orEmpty()

    override fun saveCustomProfile(profile: CustomProviderProfile) {
        val cleanId = profile.id.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "custom" }
        val clean = profile.copy(
            id = cleanId,
            displayName = profile.displayName.trim().ifBlank { cleanId },
            baseUrl = ProviderStore.normalizeBaseUrl(profile.baseUrl),
            defaultModel = profile.defaultModel.trim(),
            endpointPath = profile.endpointPath.trim().ifBlank { "/chat/completions" },
            authHeaderName = profile.authHeaderName.trim().ifBlank { "Authorization" },
            contextWindow = profile.contextWindow.coerceIn(1024, 2_000_000),
            timeoutMs = profile.timeoutMs.coerceIn(5_000L, 300_000L)
        )
        val list = customProfiles().filterNot { it.id == cleanId } + clean
        writeCustomProfiles(json.encodeToString(list))
    }

    override fun deleteCustomProfile(profileId: String) {
        val list = customProfiles().filterNot { it.id == profileId }
        writeCustomProfiles(json.encodeToString(list))
        deleteCustomKey(profileId)
    }

    override fun customApiKey(profileId: String): String? = readCustomKey(profileId)?.takeIf { it.isNotBlank() }

    override fun setCustomApiKey(profileId: String, key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) deleteCustomKey(profileId) else writeCustomKey(profileId, trimmed)
    }

    override fun clearCustomApiKey(profileId: String) = deleteCustomKey(profileId)

    override fun freeOnly(): Boolean = readFreeOnly()

    override fun setFreeOnly(enabled: Boolean) = writeFreeOnly(enabled)

    override fun fallbackOrder(): List<String> = readFallbackOrder()?.let {
        runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
    }.orEmpty()

    override fun setFallbackOrder(order: List<String>) {
        writeFallbackOrder(json.encodeToString(order.distinct()))
    }
}
