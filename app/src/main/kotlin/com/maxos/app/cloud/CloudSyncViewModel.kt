package com.maxos.app.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CloudSyncViewModel"

class CloudSyncViewModel(
    private val repository: CloudRepository,
    private val aiService: CloudAiService = CloudAiService()
) : ViewModel() {

    val notesState: StateFlow<CloudUiState<List<CloudNote>>> = repository.observeNotes()
        .map<List<CloudNote>, CloudUiState<List<CloudNote>>> { CloudUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(CloudUiState.Error(root.message ?: "Failed to observe notes."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    val routinesState: StateFlow<CloudUiState<List<CloudRoutine>>> = repository.observeRoutines()
        .map<List<CloudRoutine>, CloudUiState<List<CloudRoutine>>> { CloudUiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(CloudUiState.Error(root.message ?: "Failed to observe routines."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    private val _aiState = MutableStateFlow<CloudAiUiState>(CloudAiUiState.Idle)
    val aiState: StateFlow<CloudAiUiState> = _aiState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun addNote(text: String, category: String = "general") {
        viewModelScope.launch {
            _statusMessage.value = null
            repository.addNote(text, category)
                .onSuccess { _statusMessage.value = "Note saved to cloud." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't save note." }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't delete note." }
        }
    }

    fun importLocalNotes(notes: List<String>) {
        if (notes.isEmpty()) {
            _statusMessage.value = "No local notes to import."
            return
        }
        viewModelScope.launch {
            var saved = 0
            notes.take(20).forEach { note ->
                if (repository.addNote(note, "general").isSuccess) saved++
            }
            _statusMessage.value = "Imported $saved note(s)."
        }
    }

    fun addRoutine(name: String, rawSteps: String) {
        val steps = rawSteps.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            _statusMessage.value = null
            repository.addRoutine(name, steps)
                .onSuccess { _statusMessage.value = "Routine saved to cloud." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't save routine." }
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            repository.deleteRoutine(routineId)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't delete routine." }
        }
    }

    fun summarizeRoutine(routine: CloudRoutine) {
        viewModelScope.launch {
            _aiState.value = CloudAiUiState.Loading
            try {
                val result = aiService.summarizeRoutine(routine.name, routine.steps)
                val combined = if (result.tip.isBlank()) result.summary else "${result.summary} Tip: ${result.tip}"
                repository.updateRoutineAiSummary(routine.id, combined)
                    .onFailure { _statusMessage.value = it.localizedMessage ?: "Couldn't save summary." }
                _aiState.value = CloudAiUiState.Success(combined)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Routine summary timed out", e)
                _aiState.value = CloudAiUiState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Routine summary failed", e)
                _aiState.value = CloudAiUiState.Error(e.localizedMessage ?: "Summary failed.")
            }
        }
    }

    fun askStream(prompt: String) {
        viewModelScope.launch {
            _aiState.value = CloudAiUiState.Loading
            try {
                val full = aiService.generateStream(prompt) { partial ->
                    _aiState.value = CloudAiUiState.Streaming(partial)
                }
                _aiState.value = if (full.isNotBlank()) {
                    CloudAiUiState.Success(full)
                } else {
                    CloudAiUiState.Error("Model returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming timed out", e)
                _aiState.value = CloudAiUiState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Streaming failed", e)
                _aiState.value = CloudAiUiState.Error(e.localizedMessage ?: "Generation failed.")
            }
        }
    }
}
