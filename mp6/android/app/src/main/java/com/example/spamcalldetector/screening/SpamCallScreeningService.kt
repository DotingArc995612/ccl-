package com.example.spamcalldetector.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.spamcalldetector.data.CachedPrediction
import com.example.spamcalldetector.data.CallMetadataStore
import com.example.spamcalldetector.network.NetworkModule
import com.example.spamcalldetector.network.PredictRequest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class SpamCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val incomingNumber = callDetails.handle?.schemeSpecificPart ?: run {
            allowCall(callDetails)
            return
        }

        val metadataStore = CallMetadataStore(this)
        val recentCallCount = metadataStore.getRecentCallCount(incomingNumber) + 1
        val userReportCount = metadataStore.getReportCount(incomingNumber)
        val inContacts = ContactLookup.isInContacts(this, incomingNumber)
        val lastSeenDays = metadataStore.getLastSeenDays(incomingNumber)
        val cachedPrediction = metadataStore.getCachedPrediction(
            phoneNumber = incomingNumber,
            maxAgeMs = CACHE_MAX_AGE_MS,
        )

        val prediction = cachedPrediction?.toScreeningResult() ?: runBlocking {
            withTimeoutOrNull(API_TIMEOUT_MS) {
                NetworkModule.api.predict(
                    PredictRequest(
                        phone_number = incomingNumber,
                        recent_call_count = recentCallCount,
                        user_report_count = userReportCount,
                        in_contacts = inContacts,
                        last_seen_days = lastSeenDays,
                    ),
                )
            }?.toScreeningResult()
        }

        metadataStore.incrementRecentCallCount(incomingNumber)
        metadataStore.setLastSeenNow(incomingNumber)

        if (prediction == null) {
            metadataStore.saveLastResult(incomingNumber, "Backend unavailable, allowing call")
            allowCall(callDetails)
            return
        }

        val summary =
            "${prediction.label.uppercase()} ${(prediction.confidence * 100).toInt()}% (${prediction.modelName})"
        metadataStore.saveLastResult(incomingNumber, summary)
        metadataStore.cachePrediction(
            phoneNumber = incomingNumber,
            label = prediction.label,
            confidence = prediction.confidence,
            modelName = prediction.modelName,
        )

        if (prediction.label == "spam" && prediction.confidence >= AUTO_REJECT_THRESHOLD) {
            rejectCall(callDetails)
        } else {
            allowCall(callDetails)
        }
    }

    private fun allowCall(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build(),
        )
    }

    private fun rejectCall(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build(),
        )
    }

    companion object {
        private const val AUTO_REJECT_THRESHOLD = 0.92
        private const val CACHE_MAX_AGE_MS = 6 * 60 * 60 * 1000L
        private const val API_TIMEOUT_MS = 1500L
    }
}

private data class ScreeningResult(
    val label: String,
    val confidence: Double,
    val modelName: String,
)

private fun CachedPrediction.toScreeningResult(): ScreeningResult =
    ScreeningResult(
        label = label,
        confidence = confidence,
        modelName = modelName,
    )

private fun com.example.spamcalldetector.network.PredictResponse.toScreeningResult(): ScreeningResult =
    ScreeningResult(
        label = label,
        confidence = confidence,
        modelName = model_name,
    )
