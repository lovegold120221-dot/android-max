package com.maxos.app.brains

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Wire protocol spoken by a direct model provider. */
enum class ApiSpec(val label: String) {
    OPENAI_COMPAT("OpenAI-compatible"),
    ANTHROPIC("Anthropic Messages"),
    GEMINI("Gemini generateContent")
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
        helperNote = "One key for hundreds of free and paid models. Free models are auto-approved."
    ),
    OPENAI(
        key = "openai",
        displayName = "OpenAI",
        keyLabel = "OpenAI API key",
        spec = ApiSpec.OPENAI_COMPAT,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf("gpt-4.1-mini", "gpt-4.1", "gpt-4o-mini", "gpt-4o", "o4-mini"),
        keyPlaceholder = "sk-...",
        helperNote = "Direct access to GPT and reasoning models."
    ),
    GEMINI(
        key = "gemini",
        displayName = "Gemini",
        keyLabel = "Gemini API key",
        spec = ApiSpec.GEMINI,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.5-pro", "gemini-2.0-flash"),
        keyPlaceholder = "AIza...",
        helperNote = "Direct REST key for Operator, Vision, Studio and Coding roles."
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
        helperNote = "Fast inference using OpenAI-compatible endpoints."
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
        helperNote = "Any OpenAI-compatible endpoint such as DeepSeek, Mistral, Together, Fireworks, Ollama, or LM Studio."
    );

    companion object {
        fun byKey(key: String): ProviderId? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

/** Non-secret settings for one provider (API keys are kept strictly in encrypted prefs). */
@Serializable
data class ProviderSettings(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val defaultModel: String = ""
)

/** Result of a live connection check from the Brains screen. */
data class ProviderTestResult(
    val ok: Boolean,
    val message: String,
    val modelCount: Int = 0
)

/** Storage contract for provider credentials and non-secret configuration. */
interface ProviderStore {
    fun apiKey(provider: ProviderId): String?
    fun setApiKey(provider: ProviderId, key: String)
    fun clearApiKey(provider: ProviderId)

    fun settings(provider: ProviderId): ProviderSettings
    fun saveSettings(provider: ProviderId, settings: ProviderSettings)

    fun effectiveBaseUrl(provider: ProviderId): String =
        normalizeBaseUrl(settings(provider).baseUrl.ifBlank { provider.defaultBaseUrl })

    fun isConfigured(provider: ProviderId): Boolean {
        val cfg = settings(provider)
        if (!cfg.enabled) return false
        val hasUrl = effectiveBaseUrl(provider).isNotBlank()
        val hasKey = !apiKey(provider).isNullOrBlank()
        return hasUrl && (hasKey || provider.keyOptional)
    }

    fun configuredProviders(): List<ProviderId> = ProviderId.entries.filter(::isConfigured)

    companion object {
        /** Strips trailing slashes and accidental endpoint suffixes pasted by users. */
        fun normalizeBaseUrl(raw: String): String {
            var url = raw.trim().trimEnd('/')
            val suffixes = listOf(
                "/chat/completions",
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

        /** Builds a globally unique model id so identical names from different providers never collide. */
        fun qualifiedId(provider: ProviderId, modelId: String): String {
            val clean = modelId.trim()
            return if (clean.startsWith("${provider.key}:")) clean else "${provider.key}:$clean"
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
            return if (colon > 0 && ProviderId.byKey(id.substring(0, colon)) != null) {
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
    private val writeConfig: (String) -> Unit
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
            defaultModel = settings.defaultModel.trim()
        )
        saveAll(updated)
    }
}
