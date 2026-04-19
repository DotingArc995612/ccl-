package com.example.spamcalldetector.assistant

import android.content.Context
import com.example.spamcalldetector.data.AssistantReview
import com.example.spamcalldetector.data.CallMetadataStore
import com.example.spamcalldetector.network.NetworkModule
import com.example.spamcalldetector.network.TranscriptPredictRequest
import com.example.spamcalldetector.network.TranscriptPredictResponse
import com.example.spamcalldetector.screening.ContactLookup

class TranscriptRepository(context: Context) {
    private val appContext = context.applicationContext
    private val metadataStore = CallMetadataStore(appContext)

    fun getReportCount(phoneNumber: String): Int = metadataStore.getReportCount(phoneNumber)

    fun getRecentCallCount(phoneNumber: String): Int = metadataStore.getRecentCallCount(phoneNumber)

    fun getLastSeenDays(phoneNumber: String): Double = metadataStore.getLastSeenDays(phoneNumber)

    fun isInContacts(phoneNumber: String): Boolean = ContactLookup.isInContacts(appContext, phoneNumber)

    fun getSavedTranscript(phoneNumber: String): String {
        return metadataStore.getAssistantTranscript(phoneNumber).orEmpty()
    }

    fun getAssistantReview(phoneNumber: String): AssistantReview? {
        return metadataStore.getAssistantReview(phoneNumber)
    }

    fun saveTranscript(phoneNumber: String, transcript: String) {
        metadataStore.saveAssistantTranscript(phoneNumber, transcript)
    }

    suspend fun predictTranscript(request: TranscriptPredictRequest): TranscriptPredictResponse {
        return NetworkModule.api.predictTranscript(request)
    }

    fun saveVerdict(phoneNumber: String, response: TranscriptPredictResponse) {
        metadataStore.saveAssistantVerdict(
            phoneNumber = phoneNumber,
            verdict = response.label,
            confidence = response.confidence,
        )
    }

    fun saveAction(phoneNumber: String, action: String) {
        when (action) {
            ACTION_ACCEPT -> metadataStore.clearReportCount(phoneNumber)
            ACTION_REPORT_SPAM -> metadataStore.incrementReportCount(phoneNumber)
        }
        metadataStore.saveAssistantAction(phoneNumber, action)
    }

    companion object {
        const val ACTION_ACCEPT = "accept"
        const val ACTION_REJECT = "reject"
        const val ACTION_BLOCK = "block"
        const val ACTION_REPORT_SPAM = "report_spam"
    }
}
