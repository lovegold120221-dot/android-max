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
    val router: DirectModelRouter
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
        writeConfig = { tokens.setProviderConfigJson(it) }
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
    val router = DirectModelRouter(
        client = client,
        store = providers,
        checklist = checklist,
        roles = roles,
        loadCache = { tokens.modelsCache() },
        saveCache = { tokens.setModelsCache(it) },
        onEvent = onEvent
    )
    return GatewayRuntime(app, tokens, providers, client, checklist, roles, router)
}

/** Operator brain that prefers an approved direct provider model and falls back to the built-in planner. */
class GatewayOperatorBrain(
    private val runtime: GatewayRuntime,
    private val fallback: OperatorBrain,
    private val role: BrainRole = BrainRole.OPERATOR
) : OperatorBrain {
    override suspend fun decide(prompt: String, screenshot: ByteArray?): String {
        val hasModel = withContext(Dispatchers.IO) {
            runCatching { runtime.router.hasConfiguredModel(role) }.getOrDefault(false)
        }
        if (hasModel) {
            val answer = runCatching {
                runtime.router.chat(role, prompt, screenshot?.let { Base64.getEncoder().encodeToString(it) })
            }.getOrNull()
            if (!answer.isNullOrBlank()) return answer
        }
        return fallback.decide(prompt, screenshot)
    }
}
