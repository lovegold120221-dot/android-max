package com.maxos.app.ui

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
import com.maxos.app.brains.BrainRole
import com.maxos.app.brains.ModelInfo
import com.maxos.app.brains.ProviderId
import com.maxos.app.brains.ProviderSettings
import com.maxos.app.brains.ProviderStore
import com.maxos.app.brains.ProviderTestResult
import com.maxos.app.brains.gatewayRuntime
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private const val INITIAL_MODEL_LIMIT = 24

/** Direct multi-provider model settings: keys stay encrypted on this phone. */
@Composable
fun BrainsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val runtime = remember { gatewayRuntime(context.applicationContext, OkHttpClient()) }
    val scope = rememberCoroutineScope()

    var version by remember { mutableIntStateOf(0) }
    var models by remember { mutableStateOf(runtime.router.availableModels()) }
    var busy by remember { mutableStateOf(false) }
    var globalMessage by remember { mutableStateOf<String?>(null) }
    var refreshErrors by remember { mutableStateOf<Map<ProviderId, String>>(emptyMap()) }
    var query by remember { mutableStateOf("") }
    var filterProvider by remember { mutableStateOf<ProviderId?>(null) }
    var showAllModels by remember { mutableStateOf(false) }

    val configured = remember(version) { runtime.providers.configuredProviders() }
    val expandedMap = remember {
        mutableStateMapOf<ProviderId, Boolean>().apply {
            val anyReady = runtime.providers.configuredProviders()
            if (anyReady.isEmpty()) {
                put(ProviderId.OPENROUTER, true)
            } else {
                anyReady.forEach { put(it, true) }
            }
        }
    }

    val filteredModels = remember(models, query, filterProvider, version) {
        val q = query.trim().lowercase()
        models.filter { m ->
            (filterProvider == null || m.provider == filterProvider!!.key) &&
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
        Note("Connect providers directly over HTTPS for Operator, Vision, Studio, Coding and summaries. Credentials are encrypted on this phone and never placed in URLs or logs.")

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
                    if (configured.isEmpty()) "No providers active yet" else "${configured.size} of ${ProviderId.entries.size} providers active",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (configured.isEmpty()) MaxColors.text else MaxColors.ember
                )
                Text(
                    "${models.size} models · ${models.count { runtime.checklist.isApproved(it) }} approved",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaxColors.textSecondary
                )
            }
            TextButton(
                enabled = !busy && configured.isNotEmpty(),
                onClick = {
                    scope.launch {
                        busy = true
                        globalMessage = null
                        val res = runtime.router.refreshModels()
                        refreshErrors = res.errors
                        models = runtime.router.availableModels()
                        globalMessage = when {
                            res.errors.isNotEmpty() -> "Updated with ${res.errors.size} provider error(s)."
                            models.isEmpty() -> "No models returned. Check your saved credentials or custom URL."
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

        Section("Model providers") {
            Note("Tap any provider to enter credentials, optional custom endpoint, or default model ID.")
            ProviderId.entries.forEach { preset ->
                ProviderCard(
                    preset = preset,
                    store = runtime.providers,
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
                            refreshErrors = res.errors
                            models = runtime.router.availableModels()
                            version++
                        }
                        busy = false
                        result
                    }
                )
            }
        }

        Section("Models and approval") {
            val approvedCount = models.count { runtime.checklist.isApproved(it) }
            Text(
                "Approved $approvedCount of ${models.size} · unknown prices count as paid unless approved",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && configured.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            busy = true
                            val res = runtime.router.refreshModels()
                            refreshErrors = res.errors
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
                refreshErrors.forEach { (prov, err) ->
                    Note("${prov.displayName}: $err", color = MaxColors.error)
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
                if (configured.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterProvider == null,
                            onClick = { filterProvider = null },
                            label = { Text("All") }
                        )
                        configured.forEach { prov ->
                            FilterChip(
                                selected = filterProvider == prov,
                                onClick = { filterProvider = if (filterProvider == prov) null else prov },
                                label = { Text(prov.displayName) }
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
            Note("Each role uses an approved model from your active providers. Auto picks the cheapest approved capable model.")
            BrainRole.entries.forEach { role ->
                RolePicker(
                    role = role,
                    models = models,
                    selected = runtime.roles.selected(role),
                    approved = { model -> runtime.checklist.isApproved(model) },
                    onSelect = { id ->
                        runtime.roles.set(role, id)
                        version++
                    }
                )
            }
        }
        Note("If a model hits a rate limit, Max automatically switches to another approved model (up to 5 switches per request) and logs the switch without prompts or secrets. Voice stays on the built-in live connection configured during setup.")
    }
}

@Composable
private fun ProviderCard(
    preset: ProviderId,
    store: ProviderStore,
    busy: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onChanged: (explicitModel: String?) -> Unit,
    onTest: suspend () -> ProviderTestResult
) {
    val scope = rememberCoroutineScope()
    val savedSettings = remember(preset) { store.settings(preset) }
    var enabled by remember(preset) { mutableStateOf(savedSettings.enabled) }
    var keyDraft by remember(preset) { mutableStateOf(store.apiKey(preset).orEmpty()) }
    var urlDraft by remember(preset) { mutableStateOf(savedSettings.baseUrl.ifBlank { preset.defaultBaseUrl }) }
    var modelDraft by remember(preset) { mutableStateOf(savedSettings.defaultModel) }
    var showKey by remember(preset) { mutableStateOf(false) }
    var showUrl by remember(preset) { mutableStateOf(preset.showBaseUrlByDefault || savedSettings.baseUrl.isNotBlank()) }
    var feedback by remember(preset) { mutableStateOf<Pair<Boolean, String>?>(null) }

    val hasKey = store.apiKey(preset) != null
    val ready = store.isConfigured(preset)
    val badgeText = when {
        ready -> "Ready"
        enabled && !preset.keyOptional && !hasKey -> "Needs key"
        enabled && urlDraft.isBlank() -> "Needs URL"
        hasKey -> "Saved"
        else -> "Off"
    }
    val badgeColor = when {
        ready -> MaxColors.ember
        enabled -> MaxColors.amber
        else -> MaxColors.textTertiary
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
                    store.saveSettings(
                        preset,
                        ProviderSettings(
                            enabled = next,
                            baseUrl = urlDraft,
                            defaultModel = modelDraft
                        )
                    )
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
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "Hide" else "Show")
                        }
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
                } else {
                    TextButton(onClick = { showUrl = true }) { Text("Custom endpoint URL") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            val trimmedKey = keyDraft.trim()
                            val trimmedUrl = ProviderStore.normalizeBaseUrl(urlDraft)
                            val trimmedModel = modelDraft.trim()
                            if (trimmedKey.isNotEmpty()) {
                                store.setApiKey(preset, trimmedKey)
                            }
                            val autoEnable = trimmedKey.isNotEmpty() || (preset.keyOptional && trimmedUrl.isNotEmpty())
                            enabled = autoEnable || enabled
                            urlDraft = trimmedUrl.ifBlank { preset.defaultBaseUrl }
                            store.saveSettings(
                                preset,
                                ProviderSettings(
                                    enabled = enabled,
                                    baseUrl = if (trimmedUrl == preset.defaultBaseUrl && !preset.showBaseUrlByDefault) "" else trimmedUrl,
                                    defaultModel = trimmedModel
                                )
                            )
                            feedback = true to if (enabled) "Saved securely on this phone." else "Saved (currently off)."
                            onChanged(trimmedModel.takeIf { it.isNotBlank() })
                        },
                        modifier = Modifier.testTag("provider_save_${preset.key}")
                    ) { Text("Save") }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            // Persist unsaved edits before testing so Test matches what the user typed.
                            val trimmedKey = keyDraft.trim()
                            if (trimmedKey.isNotEmpty()) store.setApiKey(preset, trimmedKey)
                            store.saveSettings(
                                preset,
                                ProviderSettings(
                                    enabled = true,
                                    baseUrl = ProviderStore.normalizeBaseUrl(urlDraft).let {
                                        if (it == preset.defaultBaseUrl && !preset.showBaseUrlByDefault) "" else it
                                    },
                                    defaultModel = modelDraft.trim()
                                )
                            )
                            enabled = true
                            scope.launch {
                                feedback = null
                                val res = onTest()
                                feedback = res.ok to res.message
                                onChanged(modelDraft.trim().takeIf { it.isNotBlank() })
                            }
                        },
                        modifier = Modifier.testTag("provider_test_${preset.key}")
                    ) { Text("Test") }

                    if (hasKey || savedSettings.baseUrl.isNotBlank() || savedSettings.defaultModel.isNotBlank()) {
                        TextButton(
                            enabled = !busy,
                            onClick = {
                                store.clearApiKey(preset)
                                store.saveSettings(preset, ProviderSettings(enabled = false))
                                keyDraft = ""
                                modelDraft = ""
                                urlDraft = preset.defaultBaseUrl
                                enabled = false
                                feedback = true to "Cleared."
                                onChanged(null)
                            },
                            modifier = Modifier.testTag("provider_clear_${preset.key}")
                        ) { Text("Clear") }
                    }
                }

                feedback?.let { (ok, msg) ->
                    Note(msg, color = if (ok) MaxColors.ember else MaxColors.error)
                }
            }
        }
    }
}

@Composable
private fun ModelRow(model: ModelInfo, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val shortName = ProviderStore.displayModelId(model.id)
    val providerName = ProviderId.byKey(model.provider)?.displayName ?: model.provider
    val price = when {
        model.free -> "Free"
        model.unknownPrice -> "Custom · check cost"
        else -> "$${"%.2f".format(model.pricePerMillion)} / 1M"
    }
    val caps = buildList {
        if (model.capabilities?.vision == true) add("Vision")
        if (model.capabilities?.tools == true) add("Tools")
    }.joinToString(" · ")

    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onToggle)
        Column(Modifier.weight(1f)) {
            Text(
                shortName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
            Text(
                listOfNotNull(providerName, price, caps.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RolePicker(
    role: BrainRole,
    models: List<ModelInfo>,
    selected: String?,
    approved: (ModelInfo) -> Boolean,
    onSelect: (String?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val usable = models.filter(approved)
    val label = selected?.let { ProviderStore.displayModelId(it) } ?: "Auto"
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(role.label, style = MaterialTheme.typography.titleSmall)
            Text(role.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box {
            TextButton(onClick = { open = true }) { Text(label, maxLines = 1) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text("Auto") },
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
