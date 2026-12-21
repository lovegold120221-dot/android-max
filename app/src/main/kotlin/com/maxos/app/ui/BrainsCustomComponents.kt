package com.maxos.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import com.maxos.app.brains.BrainsCopy
import com.maxos.app.brains.CustomProviderProfile
import com.maxos.app.brains.ProviderStore
import com.maxos.app.brains.ProviderTarget
import com.maxos.app.brains.ProviderTestResult
import com.maxos.app.brains.RemoteEndpointPreset
import com.maxos.app.brains.UsageAggregate
import kotlinx.coroutines.launch

@Composable
internal fun CustomProfileCard(
    profile: CustomProviderProfile,
    store: ProviderStore,
    busy: Boolean,
    onChanged: (explicitModel: String?) -> Unit,
    onTest: suspend (ProviderTarget.Custom) -> ProviderTestResult,
    onTestTools: suspend (ProviderTarget.Custom, String?) -> ProviderTestResult,
    onDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var expanded by remember(profile.id) { mutableStateOf(!profile.enabled) }
    var enabled by remember(profile.id) { mutableStateOf(profile.enabled) }
    var nameDraft by remember(profile.id) { mutableStateOf(profile.displayName) }
    var urlDraft by remember(profile.id) { mutableStateOf(profile.baseUrl) }
    var modelDraft by remember(profile.id) { mutableStateOf(profile.defaultModel) }
    var keyDraft by remember(profile.id) { mutableStateOf(store.customApiKey(profile.id).orEmpty()) }
    var pathDraft by remember(profile.id) { mutableStateOf(profile.endpointPath) }
    var authHeaderDraft by remember(profile.id) { mutableStateOf(profile.authHeaderName) }
    var headersDraft by remember(profile.id) { mutableStateOf(ProviderStore.formatCustomHeaders(profile.customHeaders)) }
    var contextDraft by remember(profile.id) { mutableStateOf(profile.contextWindow.toString()) }
    var timeoutDraft by remember(profile.id) { mutableStateOf(profile.timeoutMs.toString()) }
    var showKey by remember(profile.id) { mutableStateOf(false) }
    var showAdvanced by remember(profile.id) { mutableStateOf(false) }
    var feedback by remember(profile.id) { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun currentProfile(forceEnabled: Boolean = enabled): CustomProviderProfile = CustomProviderProfile(
        id = profile.id,
        displayName = nameDraft.trim().ifBlank { profile.id },
        baseUrl = ProviderStore.normalizeBaseUrl(urlDraft),
        defaultModel = modelDraft.trim(),
        endpointPath = pathDraft.trim().ifBlank { "/chat/completions" },
        authHeaderName = authHeaderDraft.trim().ifBlank { "Authorization" },
        authScheme = if (authHeaderDraft.trim().ifBlank { "Authorization" }.equals("Authorization", ignoreCase = true)) "Bearer" else "",
        keyOptional = true,
        customHeaders = ProviderStore.parseCustomHeaders(headersDraft),
        contextWindow = contextDraft.toIntOrNull()?.coerceIn(1024, 2_000_000) ?: 32_000,
        timeoutMs = timeoutDraft.toLongOrNull()?.coerceIn(5_000L, 300_000L) ?: 60_000L,
        enabled = forceEnabled,
        priority = profile.priority
    )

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
                .clickable(role = Role.Button) { expanded = !expanded }
                .heightIn(min = 48.dp)
                .testTag("custom_profile_header_${profile.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron),
                contentDescription = if (expanded) "Collapse $nameDraft" else "Expand $nameDraft",
                modifier = Modifier.size(18.dp).rotate(if (expanded) 90f else 0f),
                tint = MaxColors.textSecondary
            )
            Column(Modifier.weight(1f)) {
                Text(nameDraft.ifBlank { profile.id }, style = MaterialTheme.typography.titleSmall)
                val ready = store.isConfigured(currentProfile(enabled))
                Text(
                    if (ready) {
                        "Ready · ${pathDraft.ifBlank { "/chat/completions" }}"
                    } else if (enabled) {
                        "Needs valid URL"
                    } else {
                        "Off"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ready) MaxColors.ember else MaxColors.textSecondary
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { next ->
                    enabled = next
                    val updated = currentProfile(next)
                    store.saveCustomProfile(updated)
                    onChanged(updated.defaultModel.takeIf { it.isNotBlank() })
                },
                modifier = Modifier.semantics { contentDescription = "Enable $nameDraft" }
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(BrainsCopy.REMOTE_TEMPLATES_LABEL, style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemoteEndpointPreset.entries.forEach { tpl ->
                        FilterChip(
                            selected = urlDraft.startsWith(tpl.baseUrl),
                            onClick = {
                                if (nameDraft.startsWith("Custom")) nameDraft = tpl.label
                                urlDraft = tpl.baseUrl
                                modelDraft = tpl.defaultModel
                                pathDraft = tpl.endpointPath
                                feedback = null
                            },
                            label = { Text(tpl.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = { Text("Base URL") },
                    placeholder = { Text("http://10.0.2.2:11434/v1 or https://...") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = MaxColors.text),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelDraft,
                    onValueChange = { modelDraft = it },
                    label = { Text("Default model ID") },
                    placeholder = { Text("llama3.2") },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = MaxColors.text),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("Optional secret credential") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(onClick = { showAdvanced = !showAdvanced }) {
                    Text(if (showAdvanced) "Hide advanced headers & limits" else "Advanced headers, path & timeout")
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pathDraft,
                            onValueChange = { pathDraft = it },
                            label = { Text(BrainsCopy.ENDPOINT_PATH_LABEL) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = MaxColors.text),
                            modifier = Modifier.fillMaxWidth()
                        )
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
                            textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, color = MaxColors.text),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = contextDraft,
                                onValueChange = { contextDraft = it.filter(Char::isDigit) },
                                label = { Text("Context window") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = timeoutDraft,
                                onValueChange = { timeoutDraft = it.filter(Char::isDigit) },
                                label = { Text("Timeout (ms)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            if (keyDraft.isNotBlank()) store.setCustomApiKey(profile.id, keyDraft) else store.clearCustomApiKey(profile.id)
                            val autoEnable = ProviderStore.isSafeBaseUrl(urlDraft)
                            enabled = enabled || autoEnable
                            val updated = currentProfile(enabled)
                            store.saveCustomProfile(updated)
                            feedback = if (autoEnable) true to "Saved profile securely." else false to "Enter an HTTPS or local/LAN HTTP URL."
                            onChanged(updated.defaultModel.takeIf { it.isNotBlank() })
                        }
                    ) { Text("Save") }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            if (keyDraft.isNotBlank()) store.setCustomApiKey(profile.id, keyDraft)
                            enabled = true
                            val updated = currentProfile(true)
                            store.saveCustomProfile(updated)
                            scope.launch {
                                val res = onTest(ProviderTarget.Custom(updated))
                                feedback = res.ok to res.message
                                onChanged(updated.defaultModel.takeIf { it.isNotBlank() })
                            }
                        }
                    ) { Text("Test") }

                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            val updated = currentProfile(true)
                            store.saveCustomProfile(updated)
                            scope.launch {
                                val res = onTestTools(ProviderTarget.Custom(updated), modelDraft)
                                feedback = res.ok to res.message
                            }
                        }
                    ) { Text(BrainsCopy.TEST_TOOLS) }

                    TextButton(enabled = !busy, onClick = onDelete) { Text("Remove") }
                }

                feedback?.let { (ok, msg) -> Note(msg, color = if (ok) MaxColors.ember else MaxColors.error) }
            }
        }
    }
}

@Composable
internal fun UsageRow(item: UsageAggregate) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaxColors.menu)
            .border(Hairline, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            item.key,
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            "reqs ${item.requests} · err ${item.errors} · fallback ${item.fallbacks} · tokens ${item.totalTokens}",
            style = MaterialTheme.typography.bodySmall,
            color = MaxColors.textSecondary
        )
        Text(
            "p50 ${item.p50LatencyMs}ms · p95 ${item.p95LatencyMs}ms · p99 ${item.p99LatencyMs}ms" +
                if (item.estimatedCostUsd > 0.0) " · ~\$${"%.4f".format(item.estimatedCostUsd)}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaxColors.textTertiary
        )
    }
}
