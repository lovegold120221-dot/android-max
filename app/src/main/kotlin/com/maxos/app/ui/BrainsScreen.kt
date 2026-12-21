package com.maxos.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxos.app.R
import com.maxos.app.brains.ApiSpec
import com.maxos.app.brains.BrainRole
import com.maxos.app.brains.BrainsCopy
import com.maxos.app.brains.CircuitState
import com.maxos.app.brains.CustomProviderProfile
import com.maxos.app.brains.ModelInfo
import com.maxos.app.brains.ProviderHealthTracker
import com.maxos.app.brains.ProviderId
import com.maxos.app.brains.ProviderSettings
import com.maxos.app.brains.ProviderStore
import com.maxos.app.brains.ProviderTarget
import com.maxos.app.brains.ProviderTestResult
import com.maxos.app.brains.QwenRegion
import com.maxos.app.brains.RemoteEndpointPreset
import com.maxos.app.brains.RoleRouting
import com.maxos.app.brains.gatewayRuntime
import java.util.UUID
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private const val INITIAL_MODEL_LIMIT = 24

private enum class CapFilter(val label: String, val match: (ModelInfo) -> Boolean) {
    FREE("Free", { it.free && !it.unknownPrice }),
    VISION("Vision", { it.capabilities?.vision == true }),
    TOOLS("Tools", { it.capabilities?.tools == true }),
    REASONING("Reasoning", { it.capabilities?.reasoning == true }),
    STREAMING("Stream", { it.capabilities?.streaming != false })
}

/** Direct multi-provider model settings: secrets stay in Keystore encryption on device. */
@Composable
fun BrainsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val runtime = remember { gatewayRuntime(context.applicationContext, OkHttpClient()) }
    val scope = rememberCoroutineScope()

    var version by remember { mutableIntStateOf(0) }
    var models by remember { mutableStateOf(runtime.router.availableModels()) }
    var busy by remember { mutableStateOf(false) }
    var globalMessage by remember { mutableStateOf<String?>(null) }
    var refreshErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var query by remember { mutableStateOf("") }
    var filterProviderKey by remember { mutableStateOf<String?>(null) }
    var activeCapFilter by remember { mutableStateOf<CapFilter?>(null) }
    var showAllModels by remember { mutableStateOf(false) }
    var freeOnly by remember { mutableStateOf(runtime.providers.freeOnly()) }

    val configuredTargets = remember(version) { runtime.providers.configuredTargets() }
    val customProfiles = remember(version) { runtime.providers.customProfiles() }
    val expandedMap = remember {
        mutableStateMapOf<ProviderId, Boolean>().apply {
            val anyReady = runtime.providers.configuredProviders()
            if (anyReady.isEmpty()) put(ProviderId.OPENROUTER, true) else anyReady.forEach { put(it, true) }
        }
    }

    val filteredModels = remember(models, query, filterProviderKey, activeCapFilter, freeOnly, version) {
        val q = query.trim().lowercase()
        models.filter { m ->
            (!freeOnly || (m.free && !m.unknownPrice)) &&
                (filterProviderKey == null || m.provider == filterProviderKey) &&
                (activeCapFilter == null || activeCapFilter!!.match(m)) &&
                (q.isEmpty() || m.id.lowercase().contains(q) || m.provider.lowercase().contains(q))
        }
    }

    fun reloadModels() {
        models = runtime.router.availableModels()
        version++
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader("Brains") { onBack() }
        Note(BrainsCopy.HEADER_SUMMARY)

        // Status summary bar
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(MaxColors.surface)
                .border(Hairline, CardShape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (configuredTargets.isEmpty()) "No providers active yet" else "${configuredTargets.size} endpoint(s) active",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (configuredTargets.isEmpty()) MaxColors.text else MaxColors.ember
                )
                Text(
                    "${models.size} models · ${runtime.router.approved(models).size} approved" +
                        if (freeOnly) " · Free-only" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaxColors.textSecondary
                )
            }
            TextButton(
                enabled = !busy && configuredTargets.isNotEmpty(),
                onClick = {
                    scope.launch {
                        busy = true
                        globalMessage = null
                        val res = runtime.router.refreshModels()
                        refreshErrors = res.errorsByKey
                        models = runtime.router.availableModels()
                        globalMessage = when {
                            res.errorsByKey.isNotEmpty() -> "Updated with ${res.errorsByKey.size} provider error(s)."
                            models.isEmpty() -> "No models returned. Check saved credentials or URL."
                            else -> "Refreshed ${models.size} models."
                        }
                        version++
                        busy = false
                    }
                },
                modifier = Modifier.testTag("brains_refresh_top")
            ) { Text(if (busy) "Syncing…" else "Sync") }
        }

        globalMessage?.let { Note(it, color = MaxColors.amber) }

        Section("Budget & routing") {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(BrainsCopy.FREE_ONLY_TITLE, style = MaterialTheme.typography.titleSmall)
                    Text(BrainsCopy.FREE_ONLY_DETAIL, style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
                }
                Switch(
                    checked = freeOnly,
                    onCheckedChange = {
                        freeOnly = it
                        runtime.providers.setFreeOnly(it)
                        version++
                    },
                    modifier = Modifier
                        .semantics { contentDescription = BrainsCopy.FREE_ONLY_TITLE }
                        .testTag("free_only_switch")
                )
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-approve free models", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = runtime.checklist.autoFree(),
                    onCheckedChange = {
                        runtime.checklist.setAutoFree(it)
                        version++
                    },
                    modifier = Modifier.semantics { contentDescription = "Auto-approve free models" }
                )
            }
            if (configuredTargets.size > 1) {
                Text("Fallback priority order (top tried first)", style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
                configuredTargets.forEachIndexed { idx, target ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaxColors.menu)
                            .border(Hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${idx + 1}. ${target.displayName}", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            TextButton(
                                enabled = idx > 0,
                                onClick = {
                                    val keys = configuredTargets.map { it.providerKey }.toMutableList()
                                    val swapped = keys[idx - 1]
                                    keys[idx - 1] = keys[idx]
                                    keys[idx] = swapped
                                    runtime.providers.setFallbackOrder(keys)
                                    reloadModels()
                                }
                            ) { Text("Up") }
                            TextButton(
                                enabled = idx < configuredTargets.lastIndex,
                                onClick = {
                                    val keys = configuredTargets.map { it.providerKey }.toMutableList()
                                    val swapped = keys[idx + 1]
                                    keys[idx + 1] = keys[idx]
                                    keys[idx] = swapped
                                    runtime.providers.setFallbackOrder(keys)
                                    reloadModels()
                                }
                            ) { Text("Down") }
                        }
                    }
                }
            }
        }

        Section("Model providers (${ProviderId.entries.size})") {
            Note(BrainsCopy.SECRET_HINT)
            ProviderId.entries.forEach { preset ->
                ProviderCard(
                    preset = preset,
                    store = runtime.providers,
                    healthTracker = runtime.healthTracker,
                    busy = busy,
                    expanded = expandedMap[preset] == true,
                    onToggleExpand = { expandedMap[preset] = !(expandedMap[preset] == true) },
                    onChanged = { explicitModel ->
                        if (!explicitModel.isNullOrBlank()) {
                            runtime.checklist.approve(ProviderStore.qualifiedId(preset, explicitModel))
                        }
                        reloadModels()
                    },
                    onTest = {
                        busy = true
                        val result = runtime.client.testConnection(preset)
                        if (result.ok) {
                            val res = runtime.router.refreshModels()
                            refreshErrors = res.errorsByKey
                            models = runtime.router.availableModels()
                            version++
                        }
                        busy = false
                        result
                    },
                    onTestTools = { model ->
                        busy = true
                        val res = runtime.client.testToolCalling(
                            ProviderTarget.Preset(preset, runtime.providers.settings(preset)),
                            model
                        )
                        busy = false
                        res
                    }
                )
            }
        }

        Section("Custom & LAN profiles") {
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    val id = UUID.randomUUID().toString().take(6)
                    runtime.providers.saveCustomProfile(
                        CustomProviderProfile(
                            id = id,
                            displayName = "Custom $id",
                            baseUrl = RemoteEndpointPreset.OLLAMA.baseUrl,
                            defaultModel = RemoteEndpointPreset.OLLAMA.defaultModel,
                            enabled = false
                        )
                    )
                    reloadModels()
                },
                modifier = Modifier.testTag("add_custom_profile_button")
            ) { Text(BrainsCopy.ADD_CUSTOM_PROFILE) }

            if (customProfiles.isEmpty()) {
                Note("Add one or more profiles for Ollama, LM Studio, llama.cpp, vLLM, MLX, LiteLLM, or private gateways.")
            } else {
                customProfiles.forEach { profile ->
                    CustomProfileCard(
                        profile = profile,
                        store = runtime.providers,
                        busy = busy,
                        onChanged = { explicitModel ->
                            if (!explicitModel.isNullOrBlank()) {
                                runtime.checklist.approve(ProviderStore.qualifiedId(profile.providerKey, explicitModel))
                            }
                            reloadModels()
                        },
                        onTest = { target ->
                            busy = true
                            val result = runtime.client.testConnection(target)
                            if (result.ok) {
                                val res = runtime.router.refreshModels()
                                refreshErrors = res.errorsByKey
                                models = runtime.router.availableModels()
                                version++
                            }
                            busy = false
                            result
                        },
                        onTestTools = { target, model ->
                            busy = true
                            val result = runtime.client.testToolCalling(target, model)
                            busy = false
                            result
                        },
                        onDelete = {
                            runtime.providers.deleteCustomProfile(profile.id)
                            reloadModels()
                        }
                    )
                }
            }
        }

        Section("Models and approval") {
            val approvedCount = models.count { RoleRouting.isAllowedByBudget(it, runtime.checklist, freeOnly) }
            Text(
                "Allowed $approvedCount of ${models.size} · unknown prices count as paid unless approved",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && configuredTargets.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            busy = true
                            val res = runtime.router.refreshModels()
                            refreshErrors = res.errorsByKey
                            models = runtime.router.availableModels()
                            globalMessage = if (res.models.isEmpty()) "No models loaded from active providers." else null
                            version++
                            busy = false
                        }
                    },
                    modifier = Modifier.testTag("refresh_models_button")
                ) { Text("Refresh models") }
            }
            if (refreshErrors.isNotEmpty()) {
                refreshErrors.forEach { (key, err) ->
                    val name = ProviderId.byKey(key)?.displayName ?: key
                    Note("$name: $err", color = MaxColors.error)
                }
            }
            if (models.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        showAllModels = false
                    },
                    placeholder = { Text("Filter models…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("models_filter_input")
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapFilter.entries.forEach { cap ->
                        FilterChip(
                            selected = activeCapFilter == cap,
                            onClick = { activeCapFilter = if (activeCapFilter == cap) null else cap },
                            label = { Text(cap.label) }
                        )
                    }
                }
                if (configuredTargets.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterProviderKey == null,
                            onClick = { filterProviderKey = null },
                            label = { Text("All") }
                        )
                        configuredTargets.forEach { target ->
                            FilterChip(
                                selected = filterProviderKey == target.providerKey,
                                onClick = { filterProviderKey = if (filterProviderKey == target.providerKey) null else target.providerKey },
                                label = { Text(target.displayName) }
                            )
                        }
                    }
                }
            } else {
                Note("Enable a provider above and save its credentials to load models.")
            }

            val visible = if (showAllModels) filteredModels else filteredModels.take(INITIAL_MODEL_LIMIT)
            visible.forEach { m ->
                ModelRow(
                    model = m,
                    checked = runtime.checklist.isApproved(m),
                    freeOnlyBlocked = freeOnly && (!m.free || m.unknownPrice),
                    onToggle = { on ->
                        if (on) runtime.checklist.approve(m.id) else runtime.checklist.revoke(m.id)
                        version++
                    }
                )
            }
            if (filteredModels.size > INITIAL_MODEL_LIMIT) {
                TextButton(onClick = { showAllModels = !showAllModels }) {
                    Text(if (showAllModels) "Show fewer" else "Show all (${filteredModels.size})")
                }
            }
        }

        Section("Roles") {
            Note("Only capability-compatible and budget-allowed models appear for each role.")
            BrainRole.entries.forEach { role ->
                RolePicker(
                    role = role,
                    models = models,
                    selected = runtime.roles.selected(role),
                    allowed = { model ->
                        RoleRouting.isAllowedByBudget(model, runtime.checklist, freeOnly) &&
                            RoleRouting.isCompatible(role, model)
                    },
                    onSelect = { id ->
                        runtime.roles.set(role, id)
                        version++
                    }
                )
            }
        }

        val providerUsage = remember(version) { runtime.usageStore.byProvider() }
        Section("Provider usage & latency") {
            if (providerUsage.isEmpty()) {
                Note("No requests recorded in this session yet.")
            } else {
                providerUsage.forEach { UsageRow(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("provider_usage", runtime.usageStore.exportJson()))
                        globalMessage = "Usage telemetry JSON copied."
                    }
                ) { Text("Copy telemetry JSON") }
                TextButton(
                    onClick = {
                        runtime.usageStore.reset()
                        runtime.healthTracker.reset()
                        version++
                    }
                ) { Text("Reset stats") }
            }
        }
    }
}

@Composable
private fun ProviderCard(
    preset: ProviderId,
    store: ProviderStore,
    healthTracker: ProviderHealthTracker,
    busy: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onChanged: (explicitModel: String?) -> Unit,
    onTest: suspend () -> ProviderTestResult,
    onTestTools: suspend (String?) -> ProviderTestResult
) {
    val scope = rememberCoroutineScope()
    val savedSettings = remember(preset) { store.settings(preset) }
    var enabled by remember(preset) { mutableStateOf(savedSettings.enabled) }
    var keyDraft by remember(preset) { mutableStateOf(store.apiKey(preset).orEmpty()) }
    var urlDraft by remember(preset) { mutableStateOf(savedSettings.baseUrl.ifBlank { preset.defaultBaseUrl }) }
    var modelDraft by remember(preset) { mutableStateOf(savedSettings.defaultModel) }
    var pathDraft by remember(preset) { mutableStateOf(savedSettings.endpointPath) }
    var authHeaderDraft by remember(preset) { mutableStateOf(savedSettings.authHeaderName) }
    var headersDraft by remember(preset) { mutableStateOf(ProviderStore.formatCustomHeaders(savedSettings.customHeaders)) }
    var timeoutDraft by remember(preset) { mutableStateOf(savedSettings.timeoutMs.toString()) }
    var showKey by remember(preset) { mutableStateOf(false) }
    var showUrl by remember(preset) { mutableStateOf(preset.showBaseUrlByDefault || savedSettings.baseUrl.isNotBlank()) }
    var showAdvanced by remember(preset) { mutableStateOf(false) }
    var feedback by remember(preset) { mutableStateOf<Pair<Boolean, String>?>(null) }

    val hasKey = store.apiKey(preset) != null
    val ready = store.isConfigured(preset)
    val circuit = healthTracker.status(preset.key)
    val badgeText = when {
        circuit.state == CircuitState.OPEN -> "Cooling down"
        ready -> "Ready"
        enabled && !preset.keyOptional && !hasKey -> "Needs key"
        enabled && urlDraft.isBlank() -> "Needs URL"
        hasKey -> "Saved"
        else -> "Off"
    }
    val badgeColor = when {
        circuit.state == CircuitState.OPEN -> MaxColors.error
        ready -> MaxColors.ember
        enabled -> MaxColors.amber
        else -> MaxColors.textTertiary
    }

    fun buildSettings(nextEnabled: Boolean): ProviderSettings {
        val trimmedUrl = ProviderStore.normalizeBaseUrl(urlDraft)
        return savedSettings.copy(
            enabled = nextEnabled,
            baseUrl = if (trimmedUrl == preset.defaultBaseUrl && !preset.showBaseUrlByDefault) "" else trimmedUrl,
            defaultModel = modelDraft.trim(),
            endpointPath = pathDraft.trim(),
            authHeaderName = authHeaderDraft.trim(),
            customHeaders = ProviderStore.parseCustomHeaders(headersDraft),
            timeoutMs = timeoutDraft.toLongOrNull()?.coerceIn(5_000L, 300_000L) ?: 60_000L
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaxColors.menu)
            .border(Hairline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggleExpand)
                .heightIn(min = 48.dp)
                .testTag("provider_header_${preset.key}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = if (expanded) "Collapse ${preset.displayName}" else "Expand ${preset.displayName}",
                modifier = Modifier.size(18.dp).rotate(if (expanded) 90f else 0f),
                tint = MaxColors.textSecondary
            )
            Column(Modifier.weight(1f)) {
                Text(preset.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${preset.spec.label} · $badgeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = badgeColor
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { next ->
                    enabled = next
                    store.saveSettings(preset, buildSettings(next))
                    onChanged(null)
                },
                modifier = Modifier
                    .semantics { contentDescription = "Enable ${preset.displayName}" }
                    .testTag("provider_switch_${preset.key}")
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (preset.helperNote.isNotBlank()) Note(preset.helperNote)

                if (preset == ProviderId.QWEN) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QwenRegion.entries.forEach { region ->
                            FilterChip(
                                selected = ProviderStore.normalizeBaseUrl(urlDraft) == region.baseUrl,
                                onClick = { urlDraft = region.baseUrl },
                                label = { Text(region.label) }
                            )
                        }
                    }
                }

                if (preset == ProviderId.CUSTOM) {
                    Text(BrainsCopy.REMOTE_TEMPLATES_LABEL, style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RemoteEndpointPreset.entries.forEach { tpl ->
                            FilterChip(
                                selected = urlDraft.startsWith(tpl.baseUrl),
                                onClick = {
                                    urlDraft = tpl.baseUrl
                                    modelDraft = tpl.defaultModel
                                    pathDraft = tpl.endpointPath
                                },
                                label = { Text(tpl.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = {
                        keyDraft = it
                        feedback = null
                    },
                    label = { Text(preset.keyLabel) },
                    placeholder = { Text(preset.keyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("provider_key_${preset.key}")
                )

                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = {
                        modelDraft = it
                        feedback = null
                    },
                    label = { Text("Default model ID (optional)") },
                    placeholder = { Text(preset.defaultModels.firstOrNull() ?: "e.g. deepseek-chat") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = MaxColors.text),
                    modifier = Modifier.fillMaxWidth().testTag("provider_model_${preset.key}")
                )

                if (showUrl) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            feedback = null
                        },
                        label = { Text("Base URL") },
                        placeholder = { Text("https://api.example.com/v1") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = MaxColors.text),
                        modifier = Modifier.fillMaxWidth().testTag("provider_url_${preset.key}")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!showUrl) {
                        TextButton(onClick = { showUrl = true }) { Text("Custom URL") }
                    }
                    TextButton(onClick = { showAdvanced = !showAdvanced }) {
                        Text(if (showAdvanced) "Hide advanced" else "Advanced")
                    }
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (preset.spec == ApiSpec.OPENAI_COMPAT) {
                            OutlinedTextField(
                                value = pathDraft,
                                onValueChange = { pathDraft = it },
                                label = { Text(BrainsCopy.ENDPOINT_PATH_LABEL) },
                                placeholder = { Text("/chat/completions") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = authHeaderDraft,
                            onValueChange = { authHeaderDraft = it },
                            label = { Text(BrainsCopy.AUTH_HEADER_LABEL) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = headersDraft,
                            onValueChange = { headersDraft = it },
                            label = { Text(BrainsCopy.CUSTOM_HEADERS_LABEL) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = timeoutDraft,
                            onValueChange = { timeoutDraft = it.filter(Char::isDigit) },
                            label = { Text("Timeout (ms)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            val trimmedKey = keyDraft.trim()
                            val trimmedUrl = ProviderStore.normalizeBaseUrl(urlDraft)
                            if (trimmedKey.isNotEmpty()) store.setApiKey(preset, trimmedKey)
                            val autoEnable = (trimmedKey.isNotEmpty() || preset.keyOptional) && ProviderStore.isSafeBaseUrl(trimmedUrl)
                            enabled = autoEnable || enabled
                            urlDraft = trimmedUrl.ifBlank { preset.defaultBaseUrl }
                            store.saveSettings(preset, buildSettings(enabled))
                            feedback = true to if (enabled) "Saved securely." else "Saved (off)."
                            onChanged(modelDraft.trim().takeIf { it.isNotBlank() })
                        },
                        modifier = Modifier.testTag("provider_save_${preset.key}")
                    ) { Text("Save") }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            val trimmedKey = keyDraft.trim()
                            if (trimmedKey.isNotEmpty()) store.setApiKey(preset, trimmedKey)
                            enabled = true
                            store.saveSettings(preset, buildSettings(true))
                            scope.launch {
                                feedback = null
                                val res = onTest()
                                feedback = res.ok to res.message
                                onChanged(modelDraft.trim().takeIf { it.isNotBlank() })
                            }
                        },
                        modifier = Modifier.testTag("provider_test_${preset.key}")
                    ) { Text("Test") }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            val trimmedKey = keyDraft.trim()
                            if (trimmedKey.isNotEmpty()) store.setApiKey(preset, trimmedKey)
                            enabled = true
                            store.saveSettings(preset, buildSettings(true))
                            scope.launch {
                                val res = onTestTools(modelDraft.trim().takeIf { it.isNotBlank() })
                                feedback = res.ok to res.message
                            }
                        },
                        modifier = Modifier.testTag("provider_test_tools_${preset.key}")
                    ) { Text(BrainsCopy.TEST_TOOLS) }

                    if (hasKey || savedSettings.baseUrl.isNotBlank() || savedSettings.defaultModel.isNotBlank()) {
                        TextButton(
                            enabled = !busy,
                            onClick = {
                                store.clearApiKey(preset)
                                store.saveSettings(preset, ProviderSettings(enabled = false))
                                keyDraft = ""
                                modelDraft = ""
                                pathDraft = ""
                                authHeaderDraft = ""
                                headersDraft = ""
                                urlDraft = preset.defaultBaseUrl
                                enabled = false
                                feedback = true to "Cleared."
                                onChanged(null)
                            },
                            modifier = Modifier.testTag("provider_clear_${preset.key}")
                        ) { Text("Clear") }
                    }
                }

                feedback?.let { (ok, msg) -> Note(msg, color = if (ok) MaxColors.ember else MaxColors.error) }
            }
        }
    }
}

@Composable
private fun ModelRow(model: ModelInfo, checked: Boolean, freeOnlyBlocked: Boolean, onToggle: (Boolean) -> Unit) {
    val shortName = ProviderStore.displayModelId(model.id)
    val providerName = ProviderId.byKey(model.provider)?.displayName ?: model.provider
    val price = when {
        model.free && !model.unknownPrice -> "Free"
        model.unknownPrice -> "Unknown · treated as paid"
        else -> "$${"%.2f".format(model.pricePerMillion)} / 1M"
    }
    val caps = buildList {
        if (model.capabilities?.vision == true) add("Vision")
        if (model.capabilities?.tools == true) add("Tools")
        if (model.capabilities?.reasoning == true) add("Reasoning")
        if (model.capabilities?.tts == true) add("TTS")
        if (model.capabilities?.stt == true) add("STT")
    }.joinToString(" · ")

    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked && !freeOnlyBlocked, enabled = !freeOnlyBlocked, onCheckedChange = onToggle)
        Column(Modifier.weight(1f)) {
            Text(shortName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(
                listOfNotNull(providerName, price, caps.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (freeOnlyBlocked) MaxColors.textTertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RolePicker(
    role: BrainRole,
    models: List<ModelInfo>,
    selected: String?,
    allowed: (ModelInfo) -> Boolean,
    onSelect: (String?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val usable = models.filter(allowed)
    val label = selected?.takeIf { id -> usable.any { it.id == id } }?.let { ProviderStore.displayModelId(it) } ?: "Auto"
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(role.label, style = MaterialTheme.typography.titleSmall)
            Text(
                if (usable.isEmpty() && models.isNotEmpty()) "${role.detail} · no compatible model ready" else role.detail,
                style = MaterialTheme.typography.bodySmall,
                color = if (usable.isEmpty() && models.isNotEmpty()) MaxColors.amber else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            TextButton(onClick = { open = true }) { Text(label, maxLines = 1) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text("Auto (${usable.size} compatible)") },
                    onClick = {
                        onSelect(null)
                        open = false
                    }
                )
                usable.forEach { m ->
                    val prov = ProviderId.byKey(m.provider)?.displayName ?: m.provider
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(ProviderStore.displayModelId(m.id))
                                Text(prov, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        onClick = {
                            onSelect(m.id)
                            open = false
                        }
                    )
                }
            }
        }
    }
}
