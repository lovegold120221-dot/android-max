package com.maxos.app.coworkers

import com.maxos.app.storage.MemoryStore

/**
 * Tracks an Operator task's sub-goal plan, cross-app scratchpad facts (never secrets),
 * visited screen cycle detection (A→B→A→B), and escalating recovery hints when stuck.
 */
class PlanTracker(private val maxNotes: Int = 8, private val maxPlan: Int = 8) {
    private val _plan = ArrayList<String>()
    private val completedSteps = LinkedHashSet<Int>()
    private val _notes = LinkedHashMap<String, String>()
    private val recentScreens = ArrayDeque<Int>()
    private var invalidReplies = 0
    private var stuckCount = 0

    val plan: List<String> get() = _plan.toList()
    val completedCount: Int get() = completedSteps.size
    val notes: Map<String, String> get() = _notes.toMap()

    fun setPlan(steps: List<String>) {
        val clean = steps.map { it.trim().take(60) }.filter { it.isNotEmpty() && !MemoryStore.isSecret(it) }.take(maxPlan)
        if (clean.isNotEmpty()) {
            _plan.clear()
            _plan.addAll(clean)
            completedSteps.clear()
        }
    }

    fun markDone(index: Int) {
        if (index in _plan.indices) completedSteps += index
    }

    /** Records a short non-secret fact extracted during the task (e.g. price, address, title). */
    fun saveNote(key: String, value: String): Boolean {
        val k = key.trim().take(32)
        val v = value.replace(Regex("\\s+"), " ").trim().take(120)
        if (k.isEmpty() || v.isEmpty()) return false
        if (MemoryStore.isSecret(k) || MemoryStore.isSecret(v)) return false
        if (_notes.size >= maxNotes && k !in _notes) _notes.remove(_notes.keys.first())
        _notes[k] = v
        return true
    }

    fun recordReplyValid(valid: Boolean) {
        invalidReplies = if (valid) 0 else invalidReplies + 1
    }

    fun needsSchemaReminder(): Boolean = invalidReplies >= 2

    /** Records a structural screen fingerprint and returns true if an A→B→A→B bounce loop is occurring. */
    fun visitScreen(structuralHash: Int): Boolean {
        if (structuralHash == 0) return false
        recentScreens.addLast(structuralHash)
        while (recentScreens.size > 8) recentScreens.removeFirst()
        if (recentScreens.size < 4) return false
        val list = recentScreens.toList()
        val n = list.size
        // Detect A, B, A, B ping-pong pattern.
        val pingPong = list[n - 1] == list[n - 3] && list[n - 2] == list[n - 4] && list[n - 1] != list[n - 2]
        // Detect 4 identical consecutive structural screens.
        val stalled = list.takeLast(4).distinct().size == 1
        if (pingPong || stalled) {
            stuckCount++
            return true
        }
        return false
    }

    fun noteNoChange() {
        stuckCount++
    }

    fun resetStuck() {
        stuckCount = 0
    }

    /** Returns an escalating hint when the agent appears stuck, or null when progressing normally. */
    fun recoveryHint(): String? = when {
        stuckCount >= 2 -> "RECOVERY: The last steps did not advance the goal. Try a different approach: scroll to find another control, press back, call look_at_screen if icons lack labels, or ask_user if blocked."
        stuckCount == 1 -> "HINT: That step had no visible effect. Check whether the screen is still loading, a popup is covering it, or you need to scroll first."
        else -> null
    }

    /** Compact text block appended to the Operator prompt when plan/notes exist. */
    fun promptBlock(): String = buildString {
        if (_plan.isNotEmpty()) {
            appendLine("PLAN:")
            _plan.forEachIndexed { idx, item ->
                val mark = if (idx in completedSteps) "[x]" else "[ ]"
                appendLine("$mark ${idx + 1}. $item")
            }
        }
        if (_notes.isNotEmpty()) {
            appendLine("SCRATCHPAD (facts gathered so far):")
            _notes.forEach { (k, v) -> appendLine("- $k: $v") }
        }
    }

    fun checkpointLine(): String = if (_plan.isEmpty()) "" else "plan ${completedSteps.size}/${_plan.size}"
}
