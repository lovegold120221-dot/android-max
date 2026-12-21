package com.maxos.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Live automation observability counters for the current session (never stores screen text or args). */
data class AutomationMetricsSnapshot(
    val actionsTotal: Int = 0,
    val verifiedOk: Int = 0,
    val recovered: Int = 0,
    val failed: Int = 0,
    val blocked: Int = 0,
    val deltasUsed: Int = 0,
    val charsSaved: Long = 0,
    val tasksCompleted: Int = 0,
    val macrosRun: Int = 0
) {
    val successRatePercent: Int
        get() = if (actionsTotal == 0) 100 else ((verifiedOk * 100) / actionsTotal).coerceIn(0, 100)

    fun summaryLine(): String = buildString {
        append(verifiedOk).append('/').append(actionsTotal).append(" ok")
        if (recovered > 0) append(" · ").append(recovered).append(" healed")
        if (charsSaved > 0) append(" · ").append(charsSaved / 1024).append("KB saved")
    }
}

/** Process-wide lightweight metrics collector for autonomous phone/app actions. */
object AutomationMetrics {
    private val _snapshot = MutableStateFlow(AutomationMetricsSnapshot())
    val snapshot: StateFlow<AutomationMetricsSnapshot> = _snapshot

    fun recordAction(ok: Boolean, blocked: Boolean = false, recovered: Boolean = false) {
        _snapshot.update { s ->
            s.copy(
                actionsTotal = s.actionsTotal + 1,
                verifiedOk = s.verifiedOk + if (ok) 1 else 0,
                failed = s.failed + if (!ok && !blocked) 1 else 0,
                blocked = s.blocked + if (blocked) 1 else 0,
                recovered = s.recovered + if (recovered) 1 else 0
            )
        }
    }

    fun recordDiff(used: Boolean, savedChars: Int) {
        if (!used || savedChars <= 0) return
        _snapshot.update { it.copy(deltasUsed = it.deltasUsed + 1, charsSaved = it.charsSaved + savedChars) }
    }

    fun recordTaskCompleted() {
        _snapshot.update { it.copy(tasksCompleted = it.tasksCompleted + 1) }
    }

    fun recordMacroRun() {
        _snapshot.update { it.copy(macrosRun = it.macrosRun + 1) }
    }

    fun reset() {
        _snapshot.value = AutomationMetricsSnapshot()
    }
}
