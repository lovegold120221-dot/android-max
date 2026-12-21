package com.maxos.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxos.app.core.DiagLog
import com.maxos.app.core.SpeedLog

/** Debug and staging builds: what the model and the phone did last. */
@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val lines by DiagLog.recent.collectAsStateWithLifecycle()
    val samples by SpeedLog.samples.collectAsStateWithLifecycle()
    val metrics by com.maxos.app.core.AutomationMetrics.snapshot.collectAsStateWithLifecycle()
    val speed = remember(samples) { SpeedLog.stats() }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        ScreenHeader("Diagnostics", onBack)
        Note("Names, lengths and outcomes only: no speech, screen text or typed text.")
        if (metrics.actionsTotal > 0 || metrics.tasksCompleted > 0 || metrics.macrosRun > 0) {
            Text("Automation", style = MaterialTheme.typography.titleLarge)
            Text(
                "${metrics.successRatePercent}% verified · ${metrics.verifiedOk}/${metrics.actionsTotal} ok · ${metrics.recovered} healed · ${metrics.failed} failed · ${metrics.blocked} blocked",
                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaxColors.textSecondary)
            )
            Text(
                "Deltas: ${metrics.deltasUsed} (${metrics.charsSaved / 1024} KB saved) · Tasks done: ${metrics.tasksCompleted} · Macros: ${metrics.macrosRun}",
                style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaxColors.textSecondary)
            )
        }
        if (speed.isNotEmpty()) {
            Text("Speed", style = MaterialTheme.typography.titleLarge)
            Note("Last ${samples.size} actions, p50 / p90 in milliseconds.")
            speed.forEach { (tool, s) ->
                Text(
                    "$tool · ${s.count}× · ${s.p50} / ${s.p90} ms",
                    style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaxColors.textSecondary)
                )
            }
        }
        Button(
            onClick = { context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Max diagnostics", lines.joinToString("\n"))) },
            enabled = lines.isNotEmpty()
        ) { Text("Copy") }
        if (lines.isEmpty()) Note("Nothing yet.")
        lines.asReversed().forEach { Text(it, style = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaxColors.textSecondary)) }
    }
}
