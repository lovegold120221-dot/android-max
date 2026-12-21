package com.maxos.app.brains

import kotlinx.serialization.Serializable

/** Capabilities of a sub-agent model. Voice may route via MAX_LIVE or built-in live engine. */
@Serializable
data class Capabilities(
    val tools: Boolean,
    val vision: Boolean,
    val json: Boolean,
    val maxContext: Int = 32_000,
    val text: Boolean = true,
    val streaming: Boolean = true,
    val reasoning: Boolean = false,
    val structuredOutput: Boolean = json,
    val parallelTools: Boolean = tools,
    val audioIn: Boolean = false,
    val audioOut: Boolean = false,
    val realtimeAudio: Boolean = false,
    val stt: Boolean = false,
    val tts: Boolean = false,
    val maxOutputTokens: Int = 4096,
    val inputFormats: List<String> = listOf("text"),
    val outputFormats: List<String> = listOf("text"),
    val deprecated: Boolean = false
)

interface ModelProvider {
    val id: String
    val capabilities: Capabilities
    suspend fun chat(prompt: String, image: ByteArray? = null, model: String? = null): String
    suspend fun health(): Boolean
}

@Serializable
data class ModelInfo(
    val id: String,
    val provider: String,
    val free: Boolean,
    val pricePerMillion: Double = 0.0,
    /** True when the provider published no price: treated as paid and never auto-approved. */
    val unknownPrice: Boolean = false,
    val capabilities: Capabilities? = null
)

/** Only models the user ticked may be used. Free models are on by default; paid are never auto-approved. */
class ApprovalChecklist(private val load: (String) -> String?, private val save: (String, String?) -> Unit) {
    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private var approved: Set<String> = load(KEY)?.let { runCatching { json.decodeFromString<Set<String>>(it) }.getOrNull() }.orEmpty().toSet()
    private var autoFree = loadAuto()

    private fun loadAuto(): Boolean = load(AUTO_KEY)?.toBooleanStrictOrNull() ?: true

    fun isApproved(model: ModelInfo): Boolean = if (model.free && autoFree) true else model.id in approved

    fun approve(id: String) {
        approved = approved + id
        persist()
    }

    fun revoke(id: String) {
        approved = approved - id
        persist()
    }

    fun setAutoFree(on: Boolean) {
        autoFree = on
        persist()
    }

    fun autoFree() = autoFree
    fun approved() = approved.toSet()

    private fun persist() {
        save(KEY, json.encodeToString(approved))
        save(AUTO_KEY, autoFree.toString())
    }

    companion object {
        const val KEY = "approved_models"
        const val AUTO_KEY = "auto_free_models"
    }
}

/** Watches quota signals and picks the next ready model. Rotates models, never accounts. */
class ModelRotator(
    private val models: () -> List<ModelInfo>,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val cooldownMs: Long = 15 * 60_000L,
    private val maxSwitches: Int = 5
) {
    private val cooling = HashMap<String, Long>()
    private var switches = 0

    fun ready(): List<ModelInfo> {
        val now = clock()
        cooling.entries.removeIf { it.value <= now }
        return models().filterNot { it.id in cooling }
    }

    fun nextAfter(failed: String, allowed: (ModelInfo) -> Boolean = { true }): ModelInfo? {
        val current = models().firstOrNull { failed.contains(it.id) }
        if (current != null) cooling[current.id] = clock() + cooldownMs
        return ready().firstOrNull(allowed)
    }

    fun isQuotaError(http: Int, body: String): Boolean = http == 429 || http == 402 ||
        Regex("(quota|rate.?limit|out of budget|budget exceeded|free tier|daily cap)", RegexOption.IGNORE_CASE).containsMatchIn(body)

    fun resetSwitches() {
        switches = 0
    }

    fun canSwitch() = switches < maxSwitches
    fun noteSwitch() {
        switches++
    }

    fun cooldowns(): Map<String, Long> = cooling.toMap()
}

/** All autonomous roles configurable in Brains settings. */
enum class BrainRole(val key: String, val label: String, val detail: String) {
    CONVERSATION("conversation", "Conversation", "Primary multi-turn chat model"),
    REASONING("reasoning", "Reasoning", "Deep planning and step verification"),
    OPERATOR("operator", "Operator", "Plans and executes phone actions with tools"),
    VISION("vision", "Vision", "Reads screenshots and camera frames"),
    STUDIO("studio", "Studio", "Builds drawings, documents and slides with tools"),
    CODING("coding", "Coding", "Builds and repairs code projects with tools"),
    RELAY("relay", "Relay", "Short tool-less prompts such as summaries"),
    STT("stt", "Speech-to-Text", "Audio transcription models"),
    TTS("tts", "Text-to-Speech", "Speech synthesis models"),
    OBSERVER("observer", "Observer", "Classifies app capability text as JSON"),
    FALLBACK("fallback", "Fallback", "Secondary model when primary roles hit limits")
}

/** Per-role model choices made only in Settings. */
class ModelRoles(private val load: (String) -> String?, private val save: (String, String?) -> Unit) {
    fun selected(role: BrainRole): String? = load(key(role))?.takeIf { it.isNotBlank() }
    fun set(role: BrainRole, modelId: String?) {
        save(key(role), modelId?.takeIf { it.isNotBlank() })
    }

    private fun key(role: BrainRole) = "role_${role.key}"
}

/** Picks an approved, capability-compatible model for a role, or none. Unknown prices count as paid. */
object RoleRouting {
    fun isAllowedByBudget(model: ModelInfo, checklist: ApprovalChecklist, freeOnly: Boolean): Boolean {
        if (!checklist.isApproved(model)) return false
        if (freeOnly && (!model.free || model.unknownPrice || model.pricePerMillion > 0.0)) return false
        return true
    }

    /**
     * Strict capability contract: never assigns a model lacking the required capabilities for [role].
     */
    fun isCompatible(role: BrainRole, model: ModelInfo): Boolean {
        val caps = model.capabilities
        if (caps?.deprecated == true) return false
        return when (role) {
            BrainRole.VISION -> caps?.vision == true
            BrainRole.OPERATOR, BrainRole.CODING, BrainRole.STUDIO -> caps == null || (caps.tools && caps.text)
            BrainRole.OBSERVER -> caps == null || ((caps.json || caps.structuredOutput) && caps.text)
            BrainRole.STT -> caps?.stt == true || caps?.audioIn == true
            BrainRole.TTS -> caps?.tts == true || caps?.audioOut == true
            BrainRole.CONVERSATION -> caps == null || caps.text || caps.realtimeAudio
            BrainRole.REASONING -> caps == null || (caps.text && (caps.reasoning || caps.tools || caps.json))
            BrainRole.RELAY, BrainRole.FALLBACK -> caps == null || caps.text
        }
    }

    fun incompatibilityReason(role: BrainRole, model: ModelInfo): String? {
        val caps = model.capabilities ?: return null
        if (caps.deprecated) return "Deprecated model"
        return when (role) {
            BrainRole.VISION -> if (!caps.vision) "No vision support" else null

            BrainRole.OPERATOR, BrainRole.CODING, BrainRole.STUDIO -> when {
                !caps.text -> "No text generation support"
                !caps.tools -> "No tool calling support"
                else -> null
            }

            BrainRole.OBSERVER -> if (!caps.json && !caps.structuredOutput) "No JSON output support" else null

            BrainRole.STT -> if (!caps.stt && !caps.audioIn) "No speech-to-text / audio-in support" else null

            BrainRole.TTS -> if (!caps.tts && !caps.audioOut) "No speech synthesis / audio-out support" else null

            BrainRole.CONVERSATION -> if (!caps.text && !caps.realtimeAudio) "No text or realtime audio" else null

            BrainRole.REASONING -> if (!caps.text) "No text support" else null

            BrainRole.RELAY, BrainRole.FALLBACK -> if (!caps.text) "No text support" else null
        }
    }

    fun pick(
        role: BrainRole,
        models: List<ModelInfo>,
        checklist: ApprovalChecklist,
        roles: ModelRoles,
        freeOnly: Boolean = false,
        priorityOrder: Map<String, Int> = emptyMap()
    ): ModelInfo? {
        val allowed = models.filter { isAllowedByBudget(it, checklist, freeOnly) && isCompatible(role, it) }
        if (allowed.isEmpty()) return null
        roles.selected(role)?.let { selectedId ->
            allowed.firstOrNull { it.id == selectedId }?.let { return it }
        }
        return allowed.sortedWith(
            compareBy<ModelInfo> { !it.free }
                .thenBy { it.unknownPrice }
                .thenBy { if (role == BrainRole.REASONING) it.capabilities?.reasoning != true else false }
                .thenBy { priorityOrder[it.provider] ?: Int.MAX_VALUE }
                .thenBy { it.pricePerMillion }
        ).firstOrNull()
    }
}
