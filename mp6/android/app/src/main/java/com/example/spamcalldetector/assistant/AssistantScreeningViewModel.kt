package com.example.spamcalldetector.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.spamcalldetector.assistant.model.AssistantUiState
import com.example.spamcalldetector.network.TranscriptPredictRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AssistantScreeningViewModel(
    private val repository: TranscriptRepository,
    phoneNumber: String,
) : ViewModel() {
    private val normalizedPhoneNumber = phoneNumber.ifBlank { DEFAULT_PHONE_NUMBER }
    private val savedReview = repository.getAssistantReview(normalizedPhoneNumber)

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            phoneNumber = normalizedPhoneNumber,
            inContacts = repository.isInContacts(normalizedPhoneNumber),
            reportCount = repository.getReportCount(normalizedPhoneNumber),
            recentCallCount = repository.getRecentCallCount(normalizedPhoneNumber),
            transcript = repository.getSavedTranscript(normalizedPhoneNumber),
            savedTranscript = savedReview?.transcript,
            savedVerdict = savedReview?.verdict,
            savedConfidence = savedReview?.confidence,
            savedActionTaken = savedReview?.actionTaken,
        ),
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun onTranscriptChanged(transcript: String) {
        _uiState.update {
            it.copy(
                transcript = transcript,
                errorMessage = null,
            )
        }
    }

    fun analyzeTranscript() {
        val currentState = _uiState.value
        val transcript = currentState.transcript.trim()
        if (transcript.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter what the caller said first.") }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                actionTaken = null,
            )
        }

        viewModelScope.launch {
            runCatching {
                val request = buildTranscriptRequest(transcript)
                repository.saveTranscript(normalizedPhoneNumber, transcript)
                repository.predictTranscript(request)
            }.onSuccess { response ->
                repository.saveVerdict(normalizedPhoneNumber, response)
                val updatedReview = repository.getAssistantReview(normalizedPhoneNumber)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        label = response.label,
                        confidence = response.confidence,
                        recommendedAction = response.recommended_action,
                        reasons = response.reasons,
                        reportCount = repository.getReportCount(normalizedPhoneNumber),
                        recentCallCount = repository.getRecentCallCount(normalizedPhoneNumber),
                        savedTranscript = updatedReview?.transcript,
                        savedVerdict = updatedReview?.verdict,
                        savedConfidence = updatedReview?.confidence,
                        savedActionTaken = updatedReview?.actionTaken,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Assistant screening failed.",
                    )
                }
            }
        }
    }

    private fun buildTranscriptRequest(transcript: String): TranscriptPredictRequest {
        val reportCount = repository.getReportCount(normalizedPhoneNumber)
        val recentCallCount = repository.getRecentCallCount(normalizedPhoneNumber)
        val inContacts = repository.isInContacts(normalizedPhoneNumber)
        val lastSeenDays = repository.getLastSeenDays(normalizedPhoneNumber)

        _uiState.update {
            it.copy(
                inContacts = inContacts,
                reportCount = reportCount,
                recentCallCount = recentCallCount,
            )
        }

        return TranscriptPredictRequest(
            phone_number = normalizedPhoneNumber,
            transcript = transcript,
            recent_call_count = recentCallCount,
            user_report_count = reportCount,
            in_contacts = inContacts,
            last_seen_days = lastSeenDays,
        )
    }

    fun takeAction(action: String) {
        repository.saveAction(normalizedPhoneNumber, action)
        val updatedReview = repository.getAssistantReview(normalizedPhoneNumber)
        _uiState.update {
            it.copy(
                actionTaken = action,
                reportCount = repository.getReportCount(normalizedPhoneNumber),
                savedTranscript = updatedReview?.transcript,
                savedVerdict = updatedReview?.verdict,
                savedConfidence = updatedReview?.confidence,
                savedActionTaken = updatedReview?.actionTaken,
            )
        }
    }

    class Factory(
        private val repository: TranscriptRepository,
        private val phoneNumber: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AssistantScreeningViewModel::class.java)) {
                return AssistantScreeningViewModel(repository, phoneNumber) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        const val EXTRA_PHONE_NUMBER = "assistant_phone_number"
        private const val DEFAULT_PHONE_NUMBER = "Unknown caller"
    }
}
