package com.maxos.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxos.app.R
import com.maxos.app.access.MaxOsAccessibilityService
import com.maxos.app.agent.ToolPermissionGroup
import com.maxos.app.core.ActivityBridge
import com.maxos.app.core.ActivityState
import com.maxos.app.core.AgentStateHolder
import com.maxos.app.service.AndroidReminderClock
import com.maxos.app.service.MaxOsForegroundService
import com.maxos.app.skills.NeedsAccess
import com.maxos.app.skills.Reminder
import com.maxos.app.skills.Routine
import com.maxos.app.skills.TeachRecorder
import com.maxos.app.storage.AgentSettings
import com.maxos.app.storage.ControlMode
import com.maxos.app.storage.ThinkingStyle
import com.maxos.app.storage.reminderStore
import com.maxos.app.storage.routineStore
import java.time.LocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow

enum class AutomationTab(val label: String, @DrawableRes val icon: Int, val tag: String) {
    ROUTINES("Routines", R.drawable.ic_bolt, "automation_tab_routines"),
    PERMISSIONS("Permissions", R.drawable.ic_shield, "automation_tab_permissions"),
    BACKGROUND("Background", R.drawable.ic_schedule, "automation_tab_background")
}

data class SystemReadiness(
    val phoneControl: Boolean,
    val microphone: Boolean,
    val notifications: Boolean,
    val exactAlarms: Boolean,
    val backgroundLocation: Boolean
)

/** Dedicated console for autonomous routines, tool execution permissions, and background tasks. */
@Composable
fun AutomationScreen(
    onBack: () -> Unit,
    initialTab: AutomationTab = AutomationTab.ROUTINES
) {
    val context = LocalContext.current
    val settings = remember(context) { AgentSettings(context) }
    val routinesRepo = remember(context) { routineStore(context) }
    val remindersRepo = remember(context) { reminderStore(context) }
    val reminderClock = remember(context) { AndroidReminderClock(context) }

    val agentState by AgentStateHolder.state.collectAsStateWithLifecycle()
    val phoneService by MaxOsAccessibilityService.instance.collectAsStateWithLifecycle()
    val activityFlow = remember(agentState.active) { ActivityBridge.tracker?.state ?: MutableStateFlow(ActivityState()) }
    val activityState by activityFlow.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var routines by remember { mutableStateOf(routinesRepo.all) }
    var reminders by remember { mutableStateOf(remindersRepo.all) }
    var controlMode by remember { mutableStateOf(settings.controlMode) }
    var thinkingStyle by remember { mutableStateOf(settings.thinkingStyle) }
    var actionDelayMs by remember { mutableStateOf(settings.actionDelayMs) }
    var actionTrail by remember { mutableStateOf(settings.actionTrail) }
    var powerInput by remember { mutableStateOf(settings.powerInput) }
    var wakeWordOn by remember { mutableStateOf(settings.wakeWord) }
    var disabledGroups by remember { mutableStateOf(settings.disabledToolGroups) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var confirmAutonomous by remember { mutableStateOf(false) }

    fun readReadiness(): SystemReadiness {
        val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val notif = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val alarms = if (Build.VERSION.SDK_INT >= 31) {
            runCatching { context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }.getOrDefault(true)
        } else {
            true
        }
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val bgLoc = fine && (
            Build.VERSION.SDK_INT < 29 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
            )
        return SystemReadiness(
            phoneControl = phoneService != null,
            microphone = mic,
            notifications = notif,
            exactAlarms = alarms,
            backgroundLocation = bgLoc
        )
    }

    var readiness by remember(phoneService) { mutableStateOf(readReadiness()) }

    LifecycleResumeEffect(phoneService) {
        readiness = readReadiness()
        routines = routinesRepo.all
        reminders = remindersRepo.all
        wakeWordOn = settings.wakeWord
        controlMode = settings.controlMode
        disabledGroups = settings.disabledToolGroups
        onPauseOrDispose {}
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        readiness = readReadiness()
    }

    val requestCorePermissions = {
        val needed = buildList {
            if (!readiness.microphone) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33 && !readiness.notifications) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) permLauncher.launch(needed.toTypedArray())
    }

    val openAppInfo = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        )
    }
    val openExactAlarms: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 31) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }.onFailure { openAppInfo() }
        } else {
            openAppInfo()
        }
    }

    val enabledGroupCount = ToolPermissionGroup.entries.count { it.id !in disabledGroups }
    val activeTaskCount = activityState.tasks.count { it.status == "running" }

    if (confirmAutonomous) {
        AlertDialog(
            onDismissRequest = { confirmAutonomous = false },
            title = { Text("Enable full autonomous control?") },
            text = {
                Text(
                    "Max will act across allowed tool groups without asking before sensitive steps. " +
                        "Hard safety blocks remain active: accessibility and permission changes, Max OS settings, " +
                        "blind taps on protected screens, and model-invented passwords."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmAutonomous = false
                        settings.controlMode = ControlMode.AUTONOMOUS
                        controlMode = ControlMode.AUTONOMOUS
                        if (agentState.active) MaxOsForegroundService.controlModeChanged(context, true)
                    },
                    modifier = Modifier.testTag("confirm_autonomous_button")
                ) { Text("Allow full control", color = MaxColors.ember) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAutonomous = false }) { Text("Keep asking") }
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaxColors.ink),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader("Agent & automation", onBack)

            AutomationHeroCard(
                phoneControlOn = phoneService != null,
                controlMode = controlMode,
                routineCount = routines.size,
                enabledGroups = enabledGroupCount,
                totalGroups = ToolPermissionGroup.entries.size,
                activeTasks = activeTaskCount,
                scheduledTasks = reminders.size,
                sessionActive = agentState.active
            )

            statusMessage?.let { msg ->
                InlineBanner(
                    text = msg,
                    tint = MaxColors.amber,
                    onDismiss = { statusMessage = null }
                )
            }

            AutomationTabBar(
                selectedTab = selectedTab,
                onSelect = {
                    selectedTab = it
                    statusMessage = null
                }
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                        fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                },
                label = "automation_tab_content"
            ) { tab ->
                when (tab) {
                    AutomationTab.ROUTINES -> RoutinesTab(
                        routines = routines,
                        teachingActive = TeachRecorder.active != null,
                        phoneControlOn = phoneService != null,
                        onSaveRoutine = { routine ->
                            routinesRepo.put(routine)
                            routines = routinesRepo.all
                            statusMessage = "Saved \"${routine.name}\"."
                        },
                        onDeleteRoutine = { name ->
                            routinesRepo.remove(name)
                            routines = routinesRepo.all
                            statusMessage = "Deleted \"$name\"."
                        },
                        onRunRoutine = { routine ->
                            val prompt = buildString {
                                append("Run routine \"${routine.name}\": ")
                                append(routine.steps.joinToString("; "))
                            }
                            MaxOsForegroundService.message(context, prompt)
                            statusMessage = "Started \"${routine.name}\"."
                        },
                        onStopTeach = {
                            TeachRecorder.active = null
                            statusMessage = "Stopped recording steps."
                        }
                    )

                    AutomationTab.PERMISSIONS -> PermissionsTab(
                        controlMode = controlMode,
                        onSelectMode = { mode ->
                            if (mode == ControlMode.AUTONOMOUS && controlMode != ControlMode.AUTONOMOUS) {
                                confirmAutonomous = true
                            } else {
                                settings.controlMode = mode
                                controlMode = mode
                                if (agentState.active) {
                                    MaxOsForegroundService.controlModeChanged(context, mode == ControlMode.AUTONOMOUS)
                                }
                            }
                        },
                        thinkingStyle = thinkingStyle,
                        onThinkingChange = {
                            settings.thinkingStyle = it
                            thinkingStyle = it
                        },
                        actionDelayMs = actionDelayMs,
                        onActionDelayChange = {
                            settings.actionDelayMs = it
                            actionDelayMs = it
                        },
                        actionTrail = actionTrail,
                        onActionTrailChange = {
                            settings.actionTrail = it
                            phoneService?.setActionTrail(it)
                            actionTrail = it
                        },
                        powerInput = powerInput,
                        onPowerInputChange = {
                            settings.powerInput = it
                            powerInput = it
                        },
                        disabledGroups = disabledGroups,
                        onToggleGroup = { group, enabled ->
                            settings.setToolGroupEnabled(group, enabled)
                            disabledGroups = settings.disabledToolGroups
                        },
                        onAllowAll = {
                            settings.disabledToolGroups = emptySet()
                            disabledGroups = emptySet()
                        },
                        onApplySafeDefaults = {
                            settings.disabledToolGroups = ToolPermissionGroup.SAFE_DEFAULT_DISABLED
                            disabledGroups = settings.disabledToolGroups
                        },
                        readiness = readiness,
                        onOpenAccessibility = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        onRequestPermissions = requestCorePermissions,
                        onOpenAppInfo = openAppInfo,
                        onOpenExactAlarms = openExactAlarms
                    )

                    AutomationTab.BACKGROUND -> BackgroundTab(
                        activityState = activityState,
                        sessionActive = agentState.active,
                        workingIn = agentState.workingIn,
                        wakeWordOn = wakeWordOn,
                        onWakeWordChange = { on ->
                            settings.wakeWord = on
                            wakeWordOn = on
                            MaxOsForegroundService.applyWakeSetting(context)
                        },
                        reminders = reminders,
                        onScheduleTask = { text, at, repeat, autonomous ->
                            val created = remindersRepo.add { id ->
                                Reminder(
                                    id = id,
                                    text = text.trim(),
                                    at = at.toString(),
                                    repeat = repeat,
                                    act = autonomous
                                )
                            }
                            try {
                                reminderClock.schedule(created)
                                reminders = remindersRepo.all
                                statusMessage = if (autonomous) {
                                    "Scheduled autonomous task."
                                } else {
                                    "Scheduled background reminder."
                                }
                            } catch (e: NeedsAccess) {
                                remindersRepo.replace(created.id, null)
                                statusMessage = "Missing permission: ${e.message ?: "check system settings"}."
                            }
                        },
                        onToggleAutonomous = { reminder ->
                            val updated = reminder.copy(act = !reminder.act)
                            remindersRepo.replace(reminder.id, updated)
                            runCatching { reminderClock.schedule(updated) }
                            reminders = remindersRepo.all
                        },
                        onCancelTask = { reminder ->
                            reminderClock.cancel(reminder)
                            remindersRepo.replace(reminder.id, null)
                            reminders = remindersRepo.all
                            statusMessage = "Cancelled scheduled task."
                        },
                        onStopRunningTasks = {
                            MaxOsForegroundService.stopTasks(context)
                            statusMessage = "Stop signal sent to running tasks."
                        },
                        onStopSession = {
                            MaxOsForegroundService.stop(context)
                            statusMessage = "Stopping active session."
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AutomationHeroCard(
    phoneControlOn: Boolean,
    controlMode: ControlMode,
    routineCount: Int,
    enabledGroups: Int,
    totalGroups: Int,
    activeTasks: Int,
    scheduledTasks: Int,
    sessionActive: Boolean
) {
    val shape = RoundedCornerShape(22.dp)
    val glow = Brush.radialGradient(
        colors = listOf(
            if (phoneControlOn) MaxColors.ember.copy(alpha = 0.24f) else MaxColors.violet.copy(alpha = 0.22f),
            MaxColors.surface
        )
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaxColors.surface)
            .background(glow)
            .border(Hairline, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Autonomous Agent Control",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaxColors.text
                )
                Text(
                    if (phoneControlOn) {
                        if (sessionActive) "Session live · phone control ready" else "Phone control ready"
                    } else {
                        "Phone control off · enable Accessibility"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaxColors.textSecondary
                )
            }
            StatusBadge(
                text = if (controlMode == ControlMode.AUTONOMOUS) "Full control" else "Approval",
                color = if (controlMode == ControlMode.AUTONOMOUS) MaxColors.rose else MaxColors.ember
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroMetric("Routines", routineCount.toString(), Modifier.weight(1f))
            HeroMetric("Tools", "$enabledGroups/$totalGroups", Modifier.weight(1f))
            HeroMetric("Running", activeTasks.toString(), Modifier.weight(1f))
            HeroMetric("Queued", scheduledTasks.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaxColors.ink.copy(alpha = 0.55f))
            .border(Hairline, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
            color = MaxColors.text
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaxColors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AutomationTabBar(selectedTab: AutomationTab, onSelect: (AutomationTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaxColors.surface)
            .border(Hairline, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AutomationTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val bg by animateColorAsState(
                if (isSelected) MaxColors.menu else Color.Transparent,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "tab_bg"
            )
            val tint by animateColorAsState(
                if (isSelected) MaxColors.ember else MaxColors.textSecondary,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "tab_tint"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) MaxColors.ember.copy(alpha = 0.35f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics { selected = isSelected }
                    .testTag(tab.tag)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(tab.icon), null, Modifier.size(16.dp), tint = tint)
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isSelected) MaxColors.text else MaxColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun StatusBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun InlineBanner(text: String, tint: Color, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaxColors.text)
        TextButton(onClick = onDismiss) { Text("Dismiss", color = tint) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0C0E, heightDp = 900)
@Composable
private fun AutomationPreview() = MaxTheme {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenHeader("Agent & automation") {}
        AutomationHeroCard(
            phoneControlOn = true,
            controlMode = ControlMode.APPROVAL,
            routineCount = 3,
            enabledGroups = 7,
            totalGroups = 9,
            activeTasks = 1,
            scheduledTasks = 2,
            sessionActive = true
        )
        AutomationTabBar(AutomationTab.ROUTINES) {}
        RoutinesTab(
            routines = listOf(
                Routine("Morning briefing", listOf("Open Calendar", "Read notifications", "Summarize top priorities")),
                Routine("Check messages", listOf("Open Messages", "Read unread threads for {{contact}}"))
            ),
            teachingActive = false,
            phoneControlOn = true,
            onSaveRoutine = {},
            onDeleteRoutine = {},
            onRunRoutine = {},
            onStopTeach = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0C0E, heightDp = 900)
@Composable
private fun BackgroundTabPreview() = MaxTheme {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BackgroundTab(
            activityState = ActivityState(),
            sessionActive = false,
            workingIn = null,
            wakeWordOn = true,
            onWakeWordChange = {},
            reminders = listOf(
                Reminder(1, "Summarize unread mail and morning calendar", LocalDateTime.now().plusHours(2).toString(), "daily", act = true)
            ),
            onScheduleTask = { _, _, _, _ -> },
            onToggleAutonomous = {},
            onCancelTask = {},
            onStopRunningTasks = {},
            onStopSession = {}
        )
    }
}
