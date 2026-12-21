package com.maxos.app.brains

import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Failures meant for the user (missing approval, wrong key, quota cooling). */
class GatewayException(message: String, val code: String = "gateway") : IOException(message)

/** Summary of a catalog refresh across all configured direct providers and custom profiles. */
data class CatalogRefreshResult(
    val models: List<ModelInfo>,
    val errors: Map<ProviderId, String>,
    val errorsByKey: Map<String, String> = errors.mapKeys { it.key.key }
)

/**
 * Routes non-voice roles across configured preset providers and custom OpenAI-compatible profiles.
 * Enforces strict capability matching, strict free-only mode, circuit breaker protection,
 * bounded retry backoff, quota rotation, and per-provider usage/latency tracking.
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
    val healthTracker: ProviderHealthTracker = ProviderHealthTracker(clock),
    val usageStore: ProviderUsageStore = ProviderUsageStore(clock),
    private val retryWaitMs: suspend (Long) -> Unit = { delay(it) },
    private val onEvent: (String, String) -> Unit = { _, _ -> }
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var currentModels: List<ModelInfo> = loadCached()
    private val rotator = ModelRotator({ currentModels }, clock, cooldownMs, maxSwitches)

    fun loadCached(): List<ModelInfo> = loadCache()?.let {
        runCatching { json.decodeFromString<List<ModelInfo>>(it) }.getOrNull()
    }.orEmpty()

    private fun priorityOrder(): Map<String, Int> = store.configuredTargets().withIndex().associate { it.value.providerKey to it.index }

    /**
     * All currently known models restricted to configured (enabled + valid URL + credentials) targets.
     * Merges cached catalog entries with each provider's explicit default model and curated stubs.
     */
    fun availableModels(): List<ModelInfo> {
        val active = store.configuredTargets()
        if (active.isEmpty()) return emptyList()
        val activeKeys = active.mapTo(HashSet()) { it.providerKey }
        val cached = currentModels.ifEmpty { loadCached() }.filter { it.provider in activeKeys }
        val merged = LinkedHashMap<String, ModelInfo>()
        active.forEach { target ->
            val defaultId = store.defaultModel(target)
            if (defaultId.isNotBlank()) {
                val qualified = ProviderStore.qualifiedId(target.providerKey, defaultId)
                merged[qualified] = cached.firstOrNull { it.id == qualified }
                    ?: client.seedModels(target).firstOrNull { it.id == qualified }
                    ?: ModelInfo(
                        id = qualified,
                        provider = target.providerKey,
                        free = false,
                        unknownPrice = true,
                        capabilities = Capabilities(tools = true, vision = true, json = true, maxContext = target.contextWindow)
                    )
            }
        }
        cached.forEach { m -> merged.putIfAbsent(m.id, m) }
        active.forEach { target ->
            if (merged.values.none { it.provider == target.providerKey }) {
                client.seedModels(target).forEach { m -> merged.putIfAbsent(m.id, m) }
            }
        }
        val list = merged.values.toList()
        currentModels = list
        return list
    }

    /** True when at least one provider preset or custom profile is configured. */
    fun hasAnyProvider(): Boolean = store.configuredTargets().isNotEmpty()

    /** True when a role resolves to an approved, capability-compatible model under current budget rules. */
    fun hasConfiguredModel(role: BrainRole): Boolean {
        val list = availableModels()
        return RoleRouting.pick(role, list, checklist, roles, store.freeOnly(), priorityOrder()) != null
    }

    fun approved(models: List<ModelInfo> = availableModels()): List<ModelInfo> = models.filter { RoleRouting.isAllowedByBudget(it, checklist, store.freeOnly()) }

    /** Refreshes models from all configured providers and custom profiles; one failure won't hide others. */
    suspend fun refreshModels(bypassCache: Boolean = true): CatalogRefreshResult {
        val active = store.configuredTargets()
        if (active.isEmpty()) {
            currentModels = emptyList()
            saveCache(null)
            return CatalogRefreshResult(emptyList(), emptyMap(), emptyMap())
        }
        val previous = loadCached().groupBy { it.provider }
        val errors = LinkedHashMap<ProviderId, String>()
        val errorsByKey = LinkedHashMap<String, String>()
        val combined = LinkedHashMap<String, ModelInfo>()
        for (target in active) {
            try {
                val list = client.listModels(target, bypassCache = bypassCache)
                healthTracker.recordSuccess(target.providerKey)
                if (list.isNotEmpty()) {
                    list.forEach { combined.putIfAbsent(it.id, it) }
                } else {
                    client.seedModels(target).forEach { combined.putIfAbsent(it.id, it) }
                }
            } catch (e: DirectApiHttpException) {
                val msg = e.message
                errorsByKey[target.providerKey] = msg
                if (target is ProviderTarget.Preset) errors[target.id] = msg
                previous[target.providerKey].orEmpty().ifEmpty { client.seedModels(target) }
                    .forEach { combined.putIfAbsent(it.id, it) }
            } catch (e: IOException) {
                val msg = e.message ?: "${target.displayName} unreachable."
                errorsByKey[target.providerKey] = msg
                if (target is ProviderTarget.Preset) errors[target.id] = msg
                previous[target.providerKey].orEmpty().ifEmpty { client.seedModels(target) }
                    .forEach { combined.putIfAbsent(it.id, it) }
            }
        }
        val result = combined.values.toList()
        currentModels = result
        saveCache(json.encodeToString(result))
        return CatalogRefreshResult(result, errors, errorsByKey)
    }

    suspend fun chat(
        role: BrainRole,
        prompt: String,
        imageBase64: String? = null,
        modelOverride: String? = null,
        systemPrompt: String? = null
    ): String {
        val freeOnly = store.freeOnly()
        val all = availableModels()
        if (all.isEmpty()) {
            fail("No model providers are configured yet. Configure a provider in Brains settings.", "no_models")
        }
        val chosen = if (modelOverride != null) {
            val match = all.firstOrNull { it.id == modelOverride }
                ?: fail("That model isn't approved. Enable it in Brains settings.", "not_approved")
            if (!RoleRouting.isAllowedByBudget(match, checklist, freeOnly)) {
                fail(
                    if (freeOnly && (!match.free || match.unknownPrice)) "Paid or unknown-price models are blocked in Free-Only mode." else "That model isn't approved. Enable it in Brains settings.",
                    "not_approved"
                )
            }
            if (!RoleRouting.isCompatible(role, match)) {
                val reason = RoleRouting.incompatibilityReason(role, match) ?: "Incompatible capabilities"
                fail("Model ${match.id} cannot run ${role.label}: $reason.", "incompatible_model")
            }
            match
        } else {
            RoleRouting.pick(role, all, checklist, roles, freeOnly, priorityOrder())
                ?: fail(
                    if (freeOnly) "No approved free model supports ${role.label} right now." else "No approved model is available for ${role.label}. Tick one in Brains settings.",
                    "no_model"
                )
        }

        rotator.resetSwitches()
        val order = priorityOrder()
        var current = chosen
        var last: DirectApiHttpException? = null
        while (true) {
            val (target, rawModel) = store.resolveTarget(current.id, current.provider)
                ?: fail("Unknown provider for model ${current.id}.", "bad_provider")

            if (!healthTracker.canAttempt(target.providerKey)) {
                val next = pickNextFallback(role, current.id, freeOnly, order) ?: break
                rotator.noteSwitch()
                usageStore.recordFallback(target.providerKey, current.id)
                onEvent("switch", "${role.key}:${current.id}->${next.id}")
                current = next
                continue
            }

            onEvent("model_used", "${role.key}:${current.id}")
            var retryAttempt = 0
            while (true) {
                val callStarted = clock()
                try {
                    val outcome = client.chatWithUsage(target, rawModel, prompt, imageBase64, systemPrompt)
                    val latency = outcome.latencyMs.takeIf { it > 0L } ?: (clock() - callStarted).coerceAtLeast(0L)
                    healthTracker.recordSuccess(target.providerKey)
                    usageStore.recordCall(
                        providerKey = target.providerKey,
                        modelId = current.id,
                        latencyMs = latency,
                        ok = true,
                        inputTokens = outcome.inputTokens,
                        outputTokens = outcome.outputTokens,
                        pricePerMillion = current.pricePerMillion
                    )
                    return outcome.text.ifBlank { "${target.displayName} returned no text." }
                } catch (e: DirectApiHttpException) {
                    val latency = (clock() - callStarted).coerceAtLeast(0L)
                    usageStore.recordCall(target.providerKey, current.id, latency, ok = false)
                    if (e.http == 401 || e.http == 403) {
                        healthTracker.recordFailure(target.providerKey, e.message, openImmediately = true)
                        val next = if (rotator.canSwitch()) pickNextFallback(role, current.id, freeOnly, order) else null
                        if (next == null) fail(e.message, "auth")
                        rotator.noteSwitch()
                        usageStore.recordFallback(target.providerKey, current.id)
                        onEvent("switch", "${role.key}:${current.id}->${next.id}")
                        current = next
                        break
                    }
                    if (BackoffPolicy.isRetryableStatus(e.http) && retryAttempt == 0) {
                        retryAttempt++
                        retryWaitMs(BackoffPolicy.delayMs(retryAttempt))
                        continue
                    }
                    val quota = rotator.isQuotaError(e.http, e.body)
                    healthTracker.recordFailure(target.providerKey, e.message)
                    if (!quota && e.http < 500) fail(e.message, "http_${e.http}")
                    last = e
                    onEvent(if (quota) "quota" else "http_err", "${role.key}:${current.id}:${e.http}")
                    if (!rotator.canSwitch()) fail(e.message, "cooling")
                    val next = pickNextFallback(role, current.id, freeOnly, order)
                        ?: fail(e.message, if (quota) "cooling" else "http_${e.http}")
                    rotator.noteSwitch()
                    usageStore.recordFallback(target.providerKey, current.id)
                    onEvent("switch", "${role.key}:${current.id}->${next.id}")
                    current = next
                    break
                } catch (e: IOException) {
                    val latency = (clock() - callStarted).coerceAtLeast(0L)
                    usageStore.recordCall(target.providerKey, current.id, latency, ok = false)
                    if (retryAttempt == 0) {
                        retryAttempt++
                        retryWaitMs(BackoffPolicy.delayMs(retryAttempt))
                        continue
                    }
                    healthTracker.recordFailure(target.providerKey, e.message)
                    val next = if (rotator.canSwitch()) pickNextFallback(role, current.id, freeOnly, order) else null
                    if (next == null) {
                        fail(e.message ?: "${target.displayName} could not be reached.", "unreachable")
                    }
                    rotator.noteSwitch()
                    usageStore.recordFallback(target.providerKey, current.id)
                    onEvent("switch", "${role.key}:${current.id}->${next.id}")
                    current = next
                    break
                }
            }
        }
        fail(
            if (last != null) "Every approved model hit its rate limit or cooldown. Try again later or enable another provider in Brains." else "No healthy model is available for ${role.label}.",
            "cooling"
        )
    }

    /** Streams incremental chunks from the chosen compatible model for [role]. */
    fun chatStream(
        role: BrainRole,
        prompt: String,
        imageBase64: String? = null,
        modelOverride: String? = null,
        systemPrompt: String? = null
    ): Flow<String> {
        val freeOnly = store.freeOnly()
        val all = availableModels()
        if (all.isEmpty()) {
            fail("No model providers are configured yet. Configure a provider in Brains settings.", "no_models")
        }
        val chosen = if (modelOverride != null) {
            val match = all.firstOrNull { it.id == modelOverride }
                ?: fail("That model isn't approved. Enable it in Brains settings.", "not_approved")
            if (!RoleRouting.isAllowedByBudget(match, checklist, freeOnly)) fail("That model isn't allowed under current budget settings.", "not_approved")
            if (!RoleRouting.isCompatible(role, match)) fail("Model ${match.id} cannot run ${role.label}.", "incompatible_model")
            match
        } else {
            RoleRouting.pick(role, all, checklist, roles, freeOnly, priorityOrder())
                ?: fail("No approved model is available for ${role.label}.", "no_model")
        }
        val (target, rawModel) = store.resolveTarget(chosen.id, chosen.provider)
            ?: fail("Unknown provider for model ${chosen.id}.", "bad_provider")
        return client.chatStream(target, rawModel, prompt, imageBase64, systemPrompt)
    }

    private fun pickNextFallback(
        role: BrainRole,
        failedId: String,
        freeOnly: Boolean,
        order: Map<String, Int>
    ): ModelInfo? {
        rotator.nextAfter(failedId) { false }
        val candidates = rotator.ready().filter {
            it.id != failedId &&
                RoleRouting.isAllowedByBudget(it, checklist, freeOnly) &&
                RoleRouting.isCompatible(role, it) &&
                healthTracker.canAttempt(it.provider)
        }
        if (candidates.isEmpty()) return null
        roles.selected(BrainRole.FALLBACK)?.let { fallbackId ->
            candidates.firstOrNull { it.id == fallbackId }?.let { return it }
        }
        return candidates.sortedWith(
            compareBy<ModelInfo> { !it.free }
                .thenBy { it.unknownPrice }
                .thenBy { order[it.provider] ?: Int.MAX_VALUE }
                .thenBy { it.pricePerMillion }
        ).firstOrNull()
    }

    private fun fail(message: String, code: String): Nothing = throw GatewayException(message, code)

    fun diagnostics(): String {
        val cooling = rotator.cooldowns()
        val count = store.configuredTargets().size
        return "providers $count · approved ${approved().size}/${currentModels.size}" +
            (if (cooling.isNotEmpty()) " · cooling ${cooling.size}" else "") +
            if (store.freeOnly()) " · free-only" else ""
    }
}
