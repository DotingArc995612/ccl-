package com.example.spamcalldetector.assistant.model

data class AssistantUiState(
    val phoneNumber: String = "Unknown caller",
    val inContacts: Boolean = false,
    val reportCount: Int = 0,
    val recentCallCount: Int = 0,
    val transcript: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val label: String? = null,
    val confidence: Double? = null,
    val recommendedAction: String? = null,
    val reasons: List<String> = emptyList(),
    val actionTaken: String? = null,
    val savedTranscript: String? = null,
    val savedVerdict: String? = null,
    val savedConfidence: Double? = null,
    val savedActionTaken: String? = null,
)

val AssistantUiState.hasRecommendation: Boolean
    get() = label != null && confidence != null

val AssistantUiState.hasSavedReview: Boolean
    get() = savedVerdict != null && savedConfidence != null
