package com.maxos.app.brains

import java.io.IOException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Summary of a catalog refresh across all configured direct providers. */
data class CatalogRefreshResult(
    val models: List<ModelInfo>,
    val errors: Map<ProviderId, String>
)

/**
 * Routes non-voice roles directly to configured HTTPS model providers
 * (OpenRouter, OpenAI, Gemini, Anthropic, Grok, Groq, Custom OpenAI-compatible).
 *
 * Keeps approval gating, quota-based rotation (up to [maxSwitches]), and redacted ledger events.
 */
class DirectModelRouter(
    private val client: DirectModelClient,
    private val store: ProviderStore,
    private val checklist: ApprovalChecklist,
    private val roles: ModelRoles,
    private val loadCache: () -> String?,
    private val saveCache: (String?) -> Unit,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val cooldownMs: Long = 15 * 60_000L,
    private val maxSwitches: Int = 5,
    private val onEvent: (String, String) -> Unit = { _, _ -> }
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var currentModels: List<ModelInfo> = loadCached()
    private val rotator = ModelRotator({ currentModels }, clock, cooldownMs, maxSwitches)

    fun loadCached(): List<ModelInfo> = loadCache()?.let {
        runCatching { json.decodeFromString<List<ModelInfo>>(it) }.getOrNull()
    }.orEmpty()

    /**
     * All currently known models restricted to configured (enabled + credentials/URL) providers.
     * Merges cached catalog entries with each provider's explicit default model and curated stubs.
     */
    fun availableModels(): List<ModelInfo> {
        val active = store.configuredProviders()
        if (active.isEmpty()) return emptyList()
        val activeKeys = active.mapTo(HashSet()) { it.key }
        val cached = currentModels.ifEmpty { loadCached() }.filter { it.provider in activeKeys }
        val merged = LinkedHashMap<String, ModelInfo>()
        // User's explicit default model always comes first for each configured provider.
        active.forEach { provider ->
            val defaultId = store.settings(provider).defaultModel.trim()
            if (defaultId.isNotBlank()) {
                val qualified = ProviderStore.qualifiedId(provider, defaultId)
                merged[qualified] = cached.firstOrNull { it.id == qualified }
                    ?: client.seedModels(provider).firstOrNull { it.id == qualified }
                    ?: ModelInfo(
                        id = qualified,
                        provider = provider.key,
                        free = false,
                        unknownPrice = true,
                        capabilities = Capabilities(tools = true, vision = true, json = true)
                    )
            }
        }
        cached.forEach { m -> merged.putIfAbsent(m.id, m) }
        // Seed curated defaults for any configured provider with no cached catalog yet.
        active.forEach { provider ->
            if (merged.values.none { it.provider == provider.key }) {
                client.seedModels(provider).forEach { m -> merged.putIfAbsent(m.id, m) }
            }
        }
        val list = merged.values.toList()
        currentModels = list
        return list
    }

    /** True when at least one provider is enabled and has credentials (or custom URL). */
    fun hasAnyProvider(): Boolean = store.configuredProviders().isNotEmpty()

    /** True when a role resolves to an approved model on a configured provider. */
    fun hasConfiguredModel(role: BrainRole): Boolean {
        val list = availableModels()
        return RoleRouting.pick(role, list, checklist, roles) != null
    }

    fun approved(models: List<ModelInfo> = availableModels()): List<ModelInfo> =
        models.filter { checklist.isApproved(it) }

    /** Refreshes models from all configured providers; one failing provider won't hide others. */
    suspend fun refreshModels(): CatalogRefreshResult {
        val active = store.configuredProviders()
        if (active.isEmpty()) {
            currentModels = emptyList()
            saveCache(null)
            return CatalogRefreshResult(emptyList(), emptyMap())
        }
        val previous = loadCached().groupBy { it.provider }
        val errors = LinkedHashMap<ProviderId, String>()
        val combined = LinkedHashMap<String, ModelInfo>()
        for (provider in active) {
            try {
                val list = client.listModels(provider)
                if (list.isNotEmpty()) {
                    list.forEach { combined.putIfAbsent(it.id, it) }
                } else {
                    client.seedModels(provider).forEach { combined.putIfAbsent(it.id, it) }
                }
            } catch (e: DirectApiHttpException) {
                errors[provider] = e.message
                previous[provider.key].orEmpty().ifEmpty { client.seedModels(provider) }
                    .forEach { combined.putIfAbsent(it.id, it) }
            } catch (e: IOException) {
                errors[provider] = e.message ?: "${provider.displayName} unreachable."
                previous[provider.key].orEmpty().ifEmpty { client.seedModels(provider) }
                    .forEach { combined.putIfAbsent(it.id, it) }
            }
        }
        val result = combined.values.toList()
        currentModels = result
        saveCache(json.encodeToString(result))
        return CatalogRefreshResult(result, errors)
    }

    suspend fun chat(
        role: BrainRole,
        prompt: String,
        imageBase64: String? = null,
        modelOverride: String? = null,
        systemPrompt: String? = null
    ): String {
        val all = availableModels()
        if (all.isEmpty()) {
            fail("No model providers are configured yet. Add an API key in Brains settings.", "no_models")
        }
        val chosen = if (modelOverride != null) {
            all.firstOrNull { it.id == modelOverride && checklist.isApproved(it) }
                ?: fail("That model isn't approved. Enable it in Brains settings.", "not_approved")
        } else {
            RoleRouting.pick(role, all, checklist, roles)
                ?: fail("No approved model is available for ${role.label}. Tick one in Brains settings.", "no_model")
        }
        rotator.resetSwitches()
        var current = chosen
        var last: DirectApiHttpException? = null
        while (true) {
            val (provider, rawModel) = ProviderStore.parseQualified(current.id, current.provider)
                ?: fail("Unknown provider for model ${current.id}.", "bad_provider")
            onEvent("model_used", "${role.key}:${current.id}")
            try {
                val reply = client.chat(provider, rawModel, prompt, imageBase64, systemPrompt)
                return reply.ifBlank { "${provider.displayName} returned no text." }
            } catch (e: DirectApiHttpException) {
                if (e.http == 401 || e.http == 403) fail(e.message, "auth")
                if (!rotator.isQuotaError(e.http, e.body)) fail(e.message, "http_${e.http}")
                last = e
                onEvent("quota", "${role.key}:${current.id}:${e.http}")
                if (!rotator.canSwitch()) break
                val next = rotator.nextAfter(current.id) { checklist.isApproved(it) } ?: break
                rotator.noteSwitch()
                onEvent("switch", "${role.key}:${current.id}->${next.id}")
                current = next
            } catch (e: IOException) {
                fail(e.message ?: "${provider.displayName} could not be reached.", "unreachable")
            }
        }
        fail(
            "Every approved model hit its rate limit. Try again later or enable another provider in Brains.",
            "cooling"
        )
    }

    private fun fail(message: String, code: String): Nothing = throw GatewayException(message, code)

    fun diagnostics(): String {
        val cooling = rotator.cooldowns()
        val count = store.configuredProviders().size
        return "providers $count · approved ${approved().size}/${currentModels.size}" +
            if (cooling.isNotEmpty()) " · cooling ${cooling.size}" else ""
    }
}
