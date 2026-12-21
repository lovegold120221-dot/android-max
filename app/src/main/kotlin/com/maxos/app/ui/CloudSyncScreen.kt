package com.maxos.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.maxos.app.cloud.ALLOWED_NOTE_CATEGORIES
import com.maxos.app.cloud.CloudAiService
import com.maxos.app.cloud.CloudAiUiState
import com.maxos.app.cloud.CloudCopy
import com.maxos.app.cloud.CloudNote
import com.maxos.app.cloud.CloudRepository
import com.maxos.app.cloud.CloudRoutine
import com.maxos.app.cloud.CloudSyncViewModel
import com.maxos.app.cloud.CloudUiState
import com.maxos.app.cloud.attemptAutoSignIn
import com.maxos.app.cloud.onGoogleSignInClicked
import com.maxos.app.cloud.signOutCloud
import com.maxos.app.storage.MemoryStore

/** Auth-gated cloud sync & built-in assistant screen backed by Firebase. */
@Composable
fun CloudSyncScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(CloudCopy.SCREEN_TITLE, onBack)

        if (currentUser == null) {
            CloudAuthCard(
                error = authError,
                onSignInSuccess = {
                    authError = null
                    currentUser = Firebase.auth.currentUser
                },
                onSignInError = { authError = it },
                credentialManager = credentialManager
            )
        } else {
            val uid = currentUser!!.uid
            val emailLabel = currentUser?.email ?: uid.take(8)
            key(uid) {
                val repo = remember(uid) { CloudRepository(context.applicationContext) }
                val vm: CloudSyncViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer { CloudSyncViewModel(repo, CloudAiService()) }
                    }
                )
                CloudDashboard(
                    accountLabel = emailLabel,
                    vm = vm,
                    onImportLocalNotes = {
                        val local = runCatching { MemoryStore.open(context.applicationContext).facts.map { it.text } }.getOrDefault(emptyList())
                        vm.importLocalNotes(local)
                    },
                    onSignOut = {
                        signOutCloud(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CloudAuthCard(
    error: String?,
    credentialManager: CredentialManager,
    onSignInSuccess: () -> Unit,
    onSignInError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    Section(CloudCopy.SCREEN_TITLE) {
        Note(CloudCopy.AUTH_INTRO)
        error?.let { Note(it, color = MaxColors.error) }
        Button(
            onClick = {
                isLoading = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isLoading = false
                        onSignInSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        onSignInError(msg)
                    },
                    scope = scope,
                    onAuthCancelled = { isLoading = false }
                )
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cloud_sign_in_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(CloudCopy.SIGN_IN_BUTTON)
            }
        }
    }
}

@Composable
private fun CloudDashboard(
    accountLabel: String,
    vm: CloudSyncViewModel,
    onImportLocalNotes: () -> Unit,
    onSignOut: () -> Unit
) {
    val notesState by vm.notesState.collectAsStateWithLifecycle()
    val routinesState by vm.routinesState.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val status by vm.statusMessage.collectAsStateWithLifecycle()

    var noteDraft by remember { mutableStateOf("") }
    var noteCategory by remember { mutableStateOf("general") }
    var routineName by remember { mutableStateOf("") }
    var routineSteps by remember { mutableStateOf("") }
    var aiPrompt by remember { mutableStateOf("") }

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
            Text("Signed in", style = MaterialTheme.typography.titleSmall, color = MaxColors.ember)
            Text(accountLabel, style = MaterialTheme.typography.bodySmall, color = MaxColors.textSecondary)
        }
        TextButton(onClick = onSignOut, modifier = Modifier.testTag("cloud_sign_out_button")) {
            Text(CloudCopy.SIGN_OUT_BUTTON)
        }
    }

    status?.let { Note(it, color = MaxColors.amber) }

    Section(CloudCopy.AI_SECTION_TITLE) {
        Note(CloudCopy.AI_SECTION_NOTE)
        OutlinedTextField(
            value = aiPrompt,
            onValueChange = { aiPrompt = it },
            placeholder = { Text(CloudCopy.AI_HINT) },
            modifier = Modifier.fillMaxWidth().testTag("cloud_ai_input"),
            maxLines = 4
        )
        Button(
            onClick = { vm.askStream(aiPrompt.trim()) },
            enabled = aiPrompt.isNotBlank() && aiState !is CloudAiUiState.Loading && aiState !is CloudAiUiState.Streaming,
            modifier = Modifier.testTag("cloud_ai_submit")
        ) { Text(CloudCopy.AI_RUN_BUTTON) }

        when (val s = aiState) {
            CloudAiUiState.Idle -> {}

            CloudAiUiState.Loading -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaxColors.ember)
                Note("Thinking…")
            }

            is CloudAiUiState.Streaming -> Note(s.text, color = MaxColors.text)

            is CloudAiUiState.Success -> Note(s.text, color = MaxColors.text)

            is CloudAiUiState.Error -> Note(s.message, color = MaxColors.error)
        }
    }

    Section(CloudCopy.NOTES_SECTION_TITLE) {
        OutlinedTextField(
            value = noteDraft,
            onValueChange = { noteDraft = it.take(500) },
            placeholder = { Text(CloudCopy.NOTE_HINT) },
            modifier = Modifier.fillMaxWidth().testTag("cloud_note_input"),
            maxLines = 3
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ALLOWED_NOTE_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = noteCategory == cat,
                    onClick = { noteCategory = cat },
                    label = { Text(cat.replaceFirstChar { it.uppercase() }) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    vm.addNote(noteDraft, noteCategory)
                    noteDraft = ""
                },
                enabled = noteDraft.isNotBlank(),
                modifier = Modifier.testTag("cloud_note_save")
            ) { Text("Save note") }
            OutlinedButton(onClick = onImportLocalNotes) {
                Text(CloudCopy.SYNC_LOCAL_NOTES)
            }
        }
        when (val state = notesState) {
            CloudUiState.Loading -> Note("Loading notes…")

            is CloudUiState.Error -> Note(state.message, color = MaxColors.error)

            is CloudUiState.Success -> {
                if (state.data.isEmpty()) {
                    Note(CloudCopy.EMPTY_NOTES)
                } else {
                    state.data.forEach { note ->
                        CloudNoteRow(note = note, onDelete = { vm.deleteNote(note.id) })
                    }
                }
            }
        }
    }

    Section(CloudCopy.ROUTINES_SECTION_TITLE) {
        OutlinedTextField(
            value = routineName,
            onValueChange = { routineName = it.take(80) },
            placeholder = { Text(CloudCopy.ROUTINE_NAME_HINT) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("cloud_routine_name")
        )
        OutlinedTextField(
            value = routineSteps,
            onValueChange = { routineSteps = it },
            placeholder = { Text(CloudCopy.ROUTINE_STEPS_HINT) },
            modifier = Modifier.fillMaxWidth().testTag("cloud_routine_steps"),
            maxLines = 3
        )
        Button(
            onClick = {
                vm.addRoutine(routineName, routineSteps)
                routineName = ""
                routineSteps = ""
            },
            enabled = routineName.isNotBlank(),
            modifier = Modifier.testTag("cloud_routine_save")
        ) { Text("Save routine") }

        when (val state = routinesState) {
            CloudUiState.Loading -> Note("Loading routines…")

            is CloudUiState.Error -> Note(state.message, color = MaxColors.error)

            is CloudUiState.Success -> {
                if (state.data.isEmpty()) {
                    Note(CloudCopy.EMPTY_ROUTINES)
                } else {
                    state.data.forEach { routine ->
                        CloudRoutineRow(
                            routine = routine,
                            onSummarize = { vm.summarizeRoutine(routine) },
                            onDelete = { vm.deleteRoutine(routine.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudNoteRow(note: CloudNote, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaxColors.menu)
            .border(Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(note.text, style = MaterialTheme.typography.bodyMedium)
            Text(note.category, style = MaterialTheme.typography.labelSmall, color = MaxColors.textTertiary)
        }
        TextButton(onClick = onDelete) { Text("Delete") }
    }
}

@Composable
private fun CloudRoutineRow(routine: CloudRoutine, onSummarize: () -> Unit, onDelete: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaxColors.menu)
            .border(Hairline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(routine.name, style = MaterialTheme.typography.titleSmall)
        if (routine.steps.isNotEmpty()) {
            Note(routine.steps.joinToString(" → "))
        }
        routine.aiSummary?.let { Note(it, color = MaxColors.amber) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onSummarize) { Text(CloudCopy.SUMMARIZE_ACTION) }
            TextButton(onClick = onDelete) { Text("Delete") }
        }
    }
}
