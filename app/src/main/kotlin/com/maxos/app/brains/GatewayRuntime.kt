package com.maxos.app.brains

import android.content.Context
import com.maxos.app.coworkers.OperatorBrain
import com.maxos.app.storage.TokenStore
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/** One process's direct multi-provider model wiring shared by the service and Brains settings. */
class GatewayRuntime(
    val context: Context,
    val tokens: TokenStore,
    val providers: ProviderStore,
    val client: DirectModelClient,
    val checklist: ApprovalChecklist,
    val roles: ModelRoles,
    val router: DirectModelRouter,
    val healthTracker: ProviderHealthTracker = router.healthTracker,
    val usageStore: ProviderUsageStore = router.usageStore
)

/** Builds the direct HTTPS multi-provider runtime. API keys live strictly in encrypted prefs. */
fun gatewayRuntime(context: Context, http: OkHttpClient, onEvent: (String, String) -> Unit = { _, _ -> }): GatewayRuntime {
    val app = context.applicationContext
    val tokens = TokenStore(app)
    val providers = EncryptedProviderStore(
        readKey = { tokens.providerKey(it) },
        writeKey = { id, key -> tokens.setProviderKey(id, key) },
        deleteKey = { tokens.clearProviderKey(it) },
        readConfig = { tokens.providerConfigJson() },
        writeConfig = { tokens.setProviderConfigJson(it) },
        readCustomProfiles = { tokens.customProfilesJson() },
        writeCustomProfiles = { tokens.setCustomProfilesJson(it) },
        readCustomKey = { tokens.customProviderKey(it) },
        writeCustomKey = { id, key -> tokens.setCustomProviderKey(id, key) },
        deleteCustomKey = { tokens.clearCustomProviderKey(it) },
        readFreeOnly = { tokens.brainsFreeOnly() },
        writeFreeOnly = { tokens.setBrainsFreeOnly(it) },
        readFallbackOrder = { tokens.brainsFallbackOrderJson() },
        writeFallbackOrder = { tokens.setBrainsFallbackOrderJson(it) }
    )
    val client = DirectModelClient(http, providers)
    val prefs = app.getSharedPreferences("maxos_brains", Context.MODE_PRIVATE)
    val checklist = ApprovalChecklist(
        { key -> prefs.getString(key, null) },
        { key, value -> prefs.edit().putString(key, value).apply() }
    )
    val roles = ModelRoles(
        { key -> prefs.getString(key, null) },
        { key, value -> prefs.edit().putString(key, value).apply() }
    )
    val healthTracker = ProviderHealthTracker()
    val usageStore = ProviderUsageStore()
    val router = DirectModelRouter(
        client = client,
        store = providers,
        checklist = checklist,
        roles = roles,
        loadCache = { tokens.modelsCache() },
        saveCache = { tokens.setModelsCache(it) },
        healthTracker = healthTracker,
        usageStore = usageStore,
        onEvent = onEvent
    )
    return GatewayRuntime(app, tokens, providers, client, checklist, roles, router, healthTracker, usageStore)
}

/** Operator brain that prefers an approved direct provider model (or configured fallback role) before built-in planner. */
class GatewayOperatorBrain(
    private val runtime: GatewayRuntime,
    private val fallback: OperatorBrain,
    private val role: BrainRole = BrainRole.OPERATOR
) : OperatorBrain {
    override suspend fun decide(prompt: String, screenshot: ByteArray?): String {
        val imageB64 = screenshot?.let { Base64.getEncoder().encodeToString(it) }
        val rolesToTry = listOfNotNull(role, BrainRole.REASONING.takeIf { it != role }, BrainRole.FALLBACK.takeIf { it != role })
        for (candidateRole in rolesToTry) {
            val hasModel = withContext(Dispatchers.IO) {
                runCatching { runtime.router.hasConfiguredModel(candidateRole) }.getOrDefault(false)
            }
            if (hasModel) {
                val answer = runCatching {
                    runtime.router.chat(candidateRole, prompt, imageB64)
                }.getOrNull()
                if (!answer.isNullOrBlank()) return answer
            }
        }
        return fallback.decide(prompt, screenshot)
    }
}
