package com.maxos.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxos.app.R
import com.maxos.app.agent.ToolPermissionGroup
import com.maxos.app.agent.ToolRisk
import com.maxos.app.core.ActivityState
import com.maxos.app.skills.MacroStep
import com.maxos.app.skills.Reminder
import com.maxos.app.skills.Routine
import com.maxos.app.storage.ControlMode
import com.maxos.app.storage.MemoryStore
import com.maxos.app.storage.ThinkingStyle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ROUTINE_TEMPLATES = listOf(
    Routine(
        name = "Morning briefing",
        steps = listOf("Read today's calendar events", "Summarize important notifications", "Read out top priorities")
    ),
    Routine(
        name = "Focus mode",
        steps = listOf("Open Settings", "Turn on Do Not Disturb", "Check pending reminders")
    ),
    Routine(
        name = "Quick message check",
        steps = listOf("Read unread notifications", "Group messages by sender", "Ask before replying")
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoutinesTab(
    routines: List<Routine>,
    teachingActive: Boolean,
    phoneControlOn: Boolean,
    onSaveRoutine: (Routine) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRunRoutine: (Routine) -> Unit,
    onStopTeach: () -> Unit
) {
    var editing by remember { mutableStateOf<Routine?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Routine?>(null) }
    var search by remember { mutableStateOf("") }

    if (showEditor) {
        RoutineEditorDialog(
            initial = editing,
            onDismiss = {
                showEditor = false
                editing = null
            },
            onSave = { routine ->
                onSaveRoutine(routine)
                showEditor = false
                editing = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("This removes the saved routine and its automated steps from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutine(target.name)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_routine_button")
                ) { Text("Delete", color = MaxColors.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (teachingActive) {
            Section("Recording active") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Teach mode is listening", style = MaterialTheme.typography.titleMedium, color = MaxColors.ember)
                        Note("Perform the task on your phone. Say \"done teaching\" or stop below.")
                    }
                    OutlinedButton(onClick = onStopTeach, modifier = Modifier.testTag("stop_teach_button")) {
                        Text("Stop")
                    }
                }
            }
        }

        Section("Saved routines") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Note("Reusable multi-step workflows run under your safety and tool rules.", Modifier.weight(1f))
                Button(
                    onClick = {
                        editing = null
                        showEditor = true
                    },
                    modifier = Modifier.padding(start = 10.dp).testTag("create_routine_button")
                ) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp))
                    Text("New", Modifier.padding(start = 6.dp))
                }
            }

            if (routines.size > 3) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter routines") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("routine_search_input")
                )
            }

            val filtered = if (search.isBlank()) {
                routines
            } else {
                routines.filter { r ->
                    r.name.contains(search, ignoreCase = true) ||
                        r.steps.any { it.contains(search, ignoreCase = true) }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = R.drawable.ic_bolt,
                    title = if (routines.isEmpty()) "No routines yet" else "No matching routines",
                    detail = if (routines.isEmpty()) {
                        "Create a routine below, start from a quick template, or teach one by voice."
                    } else {
                        "Try a different search term."
                    }
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filtered.forEach { routine ->
                        RoutineCard(
                            routine = routine,
                            phoneControlOn = phoneControlOn,
                            onRun = { onRunRoutine(routine) },
                            onEdit = {
                                editing = routine
                                showEditor = true
                            },
                            onDelete = { deleteTarget = routine }
                        )
                    }
                }
            }
        }

        Section("Quick templates") {
            Note("Tap a template to save it immediately and customize steps whenever you like.")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ROUTINE_TEMPLATES.forEach { template ->
                    val alreadySaved = routines.any { it.name.equals(template.name, ignoreCase = true) }
                    OutlinedButton(
                        onClick = { onSaveRoutine(template) },
                        enabled = !alreadySaved,
                        modifier = Modifier.testTag("template_${template.name.lowercase().replace(' ', '_')}")
                    ) {
                        Text(if (alreadySaved) "${template.name} · saved" else "+ ${template.name}")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineCard(
    routine: Routine,
    phoneControlOn: Boolean,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val params = remember(routine.actions, routine.steps) {
        val actionParams = MacroStep.placeholdersIn(routine.actions)
        val regex = Regex("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}")
        val stepParams = routine.steps.flatMap { s -> regex.findAll(s).map { it.groupValues[1] }.toList() }.toSet()
        actionParams + stepParams
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaxColors.ink.copy(alpha = 0.65f))
            .border(Hairline, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(routine.name, style = MaterialTheme.typography.titleMedium, color = MaxColors.text)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge("${routine.steps.size} steps", MaxColors.textSecondary)
                    if (routine.actions.isNotEmpty()) {
                        StatusBadge("${routine.actions.size} auto", MaxColors.ember)
                    }
                    if (params.isNotEmpty()) {
                        StatusBadge("${params.size} params", MaxColors.amber)
                    }
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.semantics { contentDescription = "Delete ${routine.name}" }) {
                Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(20.dp), tint = MaxColors.textTertiary)
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                routine.steps.forEachIndexed { idx, step ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            "${idx + 1}.",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MaxColors.ember
                        )
                        Text(step, style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
                    }
                }
                if (params.isNotEmpty()) {
                    Note("Variables: ${params.joinToString(", ") { "{{$it}}" }}", color = MaxColors.amber)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onRun,
                modifier = Modifier.weight(1f).testTag("run_routine_${routine.name.lowercase().replace(' ', '_')}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (phoneControlOn) MaxColors.ember else MaxColors.menu,
                    contentColor = if (phoneControlOn) MaxColors.ink else MaxColors.text
                )
            ) {
                Icon(painterResource(R.drawable.ic_play), null, Modifier.size(16.dp))
                Text(if (phoneControlOn) "Run now" else "Run in chat", Modifier.padding(start = 6.dp))
            }
            OutlinedButton(onClick = onEdit, modifier = Modifier.testTag("edit_routine_${routine.name.lowercase().replace(' ', '_')}")) {
                Text("Edit")
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide" else "Steps")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PermissionsTab(
    controlMode: ControlMode,
    onSelectMode: (ControlMode) -> Unit,
    thinkingStyle: ThinkingStyle,
    onThinkingChange: (ThinkingStyle) -> Unit,
    actionDelayMs: Long,
    onActionDelayChange: (Long) -> Unit,
    actionTrail: Boolean,
    onActionTrailChange: (Boolean) -> Unit,
    powerInput: Boolean,
    onPowerInputChange: (Boolean) -> Unit,
    disabledGroups: Set<String>,
    onToggleGroup: (ToolPermissionGroup, Boolean) -> Unit,
    onAllowAll: () -> Unit,
    onApplySafeDefaults: () -> Unit,
    readiness: SystemReadiness,
    onOpenAccessibility: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenExactAlarms: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section("Execution authority") {
            AuthorityOption(
                title = "Approval mode (recommended)",
                detail = "Holds calls, messages, payments, deletes, account changes, and passwords for your explicit yes.",
                selected = controlMode == ControlMode.APPROVAL,
                onClick = { onSelectMode(ControlMode.APPROVAL) },
                testTag = "authority_approval"
            )
            AuthorityOption(
                title = "Autonomous full control",
                detail = "Executes allowed tool groups immediately without asking between sensitive steps.",
                selected = controlMode == ControlMode.AUTONOMOUS,
                onClick = { onSelectMode(ControlMode.AUTONOMOUS) },
                testTag = "authority_autonomous"
            )

            HorizontalDivider(color = MaxColors.hairline)

            Text("Planner depth", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThinkingStyle.entries.forEach { style ->
                    FilterChip(
                        selected = thinkingStyle == style,
                        onClick = { onThinkingChange(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Note(thinkingStyle.detail)

            Text("Action pacing", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0L to "Fast", 400L to "Steady", 900L to "Slow").forEach { (ms, label) ->
                    FilterChip(
                        selected = actionDelayMs == ms,
                        onClick = { onActionDelayChange(ms) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            SwitchRow("Visual action trail", actionTrail, onActionTrailChange)
            SwitchRow("Power input helper (Shizuku)", powerInput, onPowerInputChange)
        }

        Section("System readiness") {
            ReadinessRow(
                title = "Phone control (Accessibility)",
                ready = readiness.phoneControl,
                actionLabel = "Open",
                onAction = onOpenAccessibility
            )
            ReadinessRow(
                title = "Microphone access",
                ready = readiness.microphone,
                actionLabel = "Allow",
                onAction = onRequestPermissions
            )
            ReadinessRow(
                title = "Notifications",
                ready = readiness.notifications,
                actionLabel = "Allow",
                onAction = onRequestPermissions
            )
            ReadinessRow(
                title = "Exact alarms (schedules)",
                ready = readiness.exactAlarms,
                actionLabel = "Allow",
                onAction = onOpenExactAlarms
            )
            ReadinessRow(
                title = "Background location (places)",
                ready = readiness.backgroundLocation,
                actionLabel = "App info",
                onAction = onOpenAppInfo
            )
        }

        Section("Tool execution permissions") {
            Note("Turn off any tool category to immediately block both voice calls and background Operator tasks from using it.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAllowAll, modifier = Modifier.weight(1f).testTag("allow_all_tools_button")) {
                    Text("Allow all")
                }
                OutlinedButton(onClick = onApplySafeDefaults, modifier = Modifier.weight(1f).testTag("safe_defaults_tools_button")) {
                    Text("Safe defaults")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolPermissionGroup.entries.forEach { group ->
                    ToolGroupRow(
                        group = group,
                        enabled = group.id !in disabledGroups,
                        autonomous = controlMode == ControlMode.AUTONOMOUS,
                        onToggle = { onToggleGroup(group, it) }
                    )
                }
            }
        }

        Section("Always protected") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(20.dp), tint = MaxColors.ember)
                Note(
                    "Even with every group enabled or full control active, hard safety blocks stop accessibility " +
                        "tampering, permission grants, Max OS settings edits, blind taps on protected screens, and " +
                        "model-invented passwords. Session controls (stop, confirm, status) always stay enabled."
                )
            }
        }
    }
}

@Composable
private fun ToolGroupRow(
    group: ToolPermissionGroup,
    enabled: Boolean,
    autonomous: Boolean,
    onToggle: (Boolean) -> Unit
) {
    var showTools by remember { mutableStateOf(false) }
    val riskColor = when (group.risk) {
        ToolRisk.HIGH -> if (enabled && autonomous) MaxColors.rose else MaxColors.amber
        ToolRisk.MEDIUM -> MaxColors.ember
        ToolRisk.LOW -> MaxColors.textSecondary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaxColors.ink.copy(alpha = 0.6f))
            .border(Hairline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button) { showTools = !showTools }
                    .heightIn(min = 48.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        group.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (enabled) MaxColors.text else MaxColors.textSecondary,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusBadge(group.risk.label, riskColor)
                }
                Note(group.description)
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier
                    .semantics { contentDescription = "Allow ${group.title}" }
                    .testTag("tool_group_switch_${group.id}")
            )
        }
        AnimatedVisibility(visible = showTools) {
            Text(
                group.tools.sorted().joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = MaxColors.textTertiary
            )
        }
    }
}

@Composable
private fun AuthorityOption(
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaxColors.ember.copy(alpha = 0.08f) else MaxColors.ink.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = if (selected) MaxColors.ember.copy(alpha = 0.45f) else MaxColors.hairline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaxColors.text)
            Note(detail)
        }
    }
}

@Composable
private fun ReadinessRow(title: String, ready: Boolean, actionLabel: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaxColors.text)
        if (ready) {
            StatusBadge("Ready", MaxColors.ember)
        } else {
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackgroundTab(
    activityState: ActivityState,
    sessionActive: Boolean,
    workingIn: String?,
    wakeWordOn: Boolean,
    onWakeWordChange: (Boolean) -> Unit,
    reminders: List<Reminder>,
    onScheduleTask: (text: String, at: LocalDateTime, repeat: String, autonomous: Boolean) -> Unit,
    onToggleAutonomous: (Reminder) -> Unit,
    onCancelTask: (Reminder) -> Unit,
    onStopRunningTasks: () -> Unit,
    onStopSession: () -> Unit
) {
    var showScheduler by remember { mutableStateOf(false) }

    if (showScheduler) {
        ScheduleTaskDialog(
            onDismiss = { showScheduler = false },
            onSave = { text, at, repeat, auto ->
                onScheduleTask(text, at, repeat, auto)
                showScheduler = false
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Section("Active execution queue") {
            if (activityState.tasks.isEmpty() && !sessionActive) {
                EmptyStateCard(
                    icon = R.drawable.ic_schedule,
                    title = "No active background tasks",
                    detail = "Multi-step Operator tasks will appear here live with step progress and stop controls."
                )
            } else {
                if (sessionActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Voice agent active", style = MaterialTheme.typography.titleSmall)
                            Note(workingIn?.let { "Operating in $it" } ?: activityState.nowLine().ifBlank { "Idle, ready for tasks" })
                        }
                        StatusBadge("Live", MaxColors.ember)
                    }
                }

                activityState.tasks.forEach { task ->
                    val progress = if (task.maxSteps > 0) (task.step.toFloat() / task.maxSteps.toFloat()).coerceIn(0f, 1f) else 0f
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaxColors.ink.copy(alpha = 0.65f))
                            .border(Hairline, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(task.goal, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            StatusBadge(task.status, if (task.status == "running") MaxColors.ember else MaxColors.amber)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                            color = MaxColors.ember,
                            trackColor = MaxColors.menu
                        )
                        Note("Step ${task.step} of ${task.maxSteps}" + if (task.lastAction.isNotBlank()) " · ${task.lastAction}" else "")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onStopRunningTasks,
                        modifier = Modifier.weight(1f).testTag("stop_background_tasks_button")
                    ) {
                        Icon(painterResource(R.drawable.ic_stop), null, Modifier.size(16.dp))
                        Text("Stop tasks", Modifier.padding(start = 6.dp))
                    }
                    if (sessionActive) {
                        OutlinedButton(
                            onClick = onStopSession,
                            modifier = Modifier.weight(1f).testTag("stop_session_button")
                        ) { Text("End session", color = MaxColors.error) }
                    }
                }
            }
        }

        Section("Background runtime") {
            SwitchRow("Listen for \"Hey Max\"", wakeWordOn, onWakeWordChange)
            Note("Keeps on-device wake detection active across apps. Parallel Operator limit: up to 3 tasks with serialized screen access.")
        }

        Section("Scheduled tasks & reminders") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Note("Alarms fire even when Max OS is closed. Mark tasks Auto-run to execute them when due.", Modifier.weight(1f))
                Button(
                    onClick = { showScheduler = true },
                    modifier = Modifier.padding(start = 10.dp).testTag("schedule_task_button")
                ) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp))
                    Text("Schedule", Modifier.padding(start = 6.dp))
                }
            }

            if (reminders.isEmpty()) {
                EmptyStateCard(
                    icon = R.drawable.ic_schedule,
                    title = "Nothing scheduled",
                    detail = "Add a timed or repeating task for Max to remind you about or carry out automatically."
                )
            } else {
                val formatter = remember { DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.US) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reminders.forEach { reminder ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaxColors.ink.copy(alpha = 0.65f))
                                .border(Hairline, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(reminder.text, style = MaterialTheme.typography.titleSmall, color = MaxColors.text)
                                    val whenText = reminder.time?.format(formatter)
                                        ?: reminder.place?.let { (if (reminder.leaving) "Leaving " else "Arriving at ") + it }
                                        ?: "Scheduled"
                                    val repeatText = if (reminder.repeat == "none") "Once" else reminder.repeat.replaceFirstChar { it.uppercase() }
                                    Note("$whenText · $repeatText")
                                }
                                IconButton(
                                    onClick = { onCancelTask(reminder) },
                                    modifier = Modifier.semantics { contentDescription = "Cancel ${reminder.text}" }
                                ) {
                                    Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(20.dp), tint = MaxColors.textTertiary)
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = reminder.act,
                                    onClick = { onToggleAutonomous(reminder) },
                                    label = { Text(if (reminder.act) "Auto-run enabled" else "Notify only") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(icon: Int, title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaxColors.ink.copy(alpha = 0.45f))
            .border(Hairline, RoundedCornerShape(14.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(painterResource(icon), null, Modifier.size(28.dp), tint = MaxColors.textTertiary)
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaxColors.text)
        Note(detail, color = MaxColors.textSecondary)
    }
}

@Composable
private fun RoutineEditorDialog(
    initial: Routine?,
    onDismiss: () -> Unit,
    onSave: (Routine) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var stepsText by remember { mutableStateOf(initial?.steps?.joinToString("\n").orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New routine" else "Edit routine") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        error = null
                    },
                    label = { Text("Routine name") },
                    placeholder = { Text("Morning briefing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("routine_name_input")
                )
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = {
                        stepsText = it
                        error = null
                    },
                    label = { Text("Steps (one per line)") },
                    placeholder = { Text("Open Calendar\nRead today's events\nSummarize priorities") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("routine_steps_input")
                )
                Note("Supports {{parameter}} placeholders. Never store passwords or codes in steps.")
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaxColors.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = name.trim()
                    val steps = stepsText.lines().map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(30)
                    when {
                        cleanName.isEmpty() -> error = "Enter a routine name."

                        steps.isEmpty() -> error = "Add at least one step."

                        steps.any(MemoryStore::isSecret) -> error = "Remove passwords, codes, or card numbers."

                        else -> onSave(
                            Routine(
                                name = cleanName,
                                steps = steps,
                                apps = initial?.apps.orEmpty(),
                                actions = if (initial?.steps == steps) initial.actions else emptyList()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_routine_button")
            ) { Text("Save", color = MaxColors.ember) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleTaskDialog(
    onDismiss: () -> Unit,
    onSave: (text: String, at: LocalDateTime, repeat: String, autonomous: Boolean) -> Unit
) {
    val now = remember { LocalDateTime.now().withSecond(0).withNano(0) }
    val presets = remember(now) {
        listOf(
            "In 15 min" to now.plusMinutes(15),
            "In 1 hour" to now.plusHours(1),
            "Tonight 20:00" to now.toLocalDate().atTime(20, 0).let { if (it <= now) it.plusDays(1) else it },
            "Tomorrow 09:00" to now.toLocalDate().plusDays(1).atTime(9, 0)
        )
    }
    var prompt by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf(presets.first().second) }
    var repeat by remember { mutableStateOf("none") }
    var autonomous by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule background task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = {
                        prompt = it.take(300)
                        error = null
                    },
                    label = { Text("Task or reminder") },
                    placeholder = { Text("Summarize unread mail and calendar") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_prompt_input")
                )
                Text("When", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { (label, time) ->
                        FilterChip(
                            selected = selectedTime == time,
                            onClick = { selectedTime = time },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none" to "Once", "daily" to "Daily", "weekdays" to "Weekdays", "weekly" to "Weekly").forEach { (value, label) ->
                        FilterChip(
                            selected = repeat == value,
                            onClick = { repeat = value },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                SwitchRow("Execute automatically when due", autonomous) { autonomous = it }
                Note(if (autonomous) "Max will open a session and carry out this instruction under your tool permissions." else "Max will post a reminder notification only.")
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaxColors.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = prompt.trim()
                    when {
                        clean.isEmpty() -> error = "Enter a task or reminder."
                        MemoryStore.isSecret(clean) -> error = "Remove private codes or passwords."
                        else -> onSave(clean, selectedTime, repeat, autonomous)
                    }
                },
                modifier = Modifier.testTag("confirm_schedule_button")
            ) { Text("Schedule", color = MaxColors.ember) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
