package com.example.spamcalldetector.data

import android.content.Context
import android.content.SharedPreferences

class CallMetadataStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getReportCount(phoneNumber: String?): Int {
        if (phoneNumber.isNullOrBlank()) return 0
        return prefs.getInt(reportKey(phoneNumber), 0)
    }

    fun incrementReportCount(phoneNumber: String) {
        val nextCount = getReportCount(phoneNumber) + 1
        prefs.edit().putInt(reportKey(phoneNumber), nextCount).apply()
    }

    fun clearReportCount(phoneNumber: String) {
        prefs.edit().remove(reportKey(phoneNumber)).apply()
    }

    fun getRecentCallCount(phoneNumber: String): Int {
        return prefs.getInt(recentCallKey(phoneNumber), 0)
    }

    fun incrementRecentCallCount(phoneNumber: String) {
        val nextCount = getRecentCallCount(phoneNumber) + 1
        prefs.edit().putInt(recentCallKey(phoneNumber), nextCount).apply()
    }

    fun setLastSeenNow(phoneNumber: String, currentTimeMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(lastSeenKey(phoneNumber), currentTimeMs).apply()
    }

    fun getLastSeenDays(phoneNumber: String, currentTimeMs: Long = System.currentTimeMillis()): Double {
        val lastSeen = prefs.getLong(lastSeenKey(phoneNumber), -1L)
        if (lastSeen <= 0L) return 365.0
        val diffMs = currentTimeMs - lastSeen
        return diffMs / 86_400_000.0
    }

    fun saveLastResult(phoneNumber: String, result: String) {
        prefs.edit()
            .putString(KEY_LAST_NUMBER, phoneNumber)
            .putString(KEY_LAST_RESULT, result)
            .apply()
    }

    fun cachePrediction(
        phoneNumber: String,
        label: String,
        confidence: Double,
        modelName: String,
        savedAtMs: Long = System.currentTimeMillis(),
    ) {
        prefs.edit()
            .putString(predictionLabelKey(phoneNumber), label)
            .putLong(predictionConfidenceKey(phoneNumber), (confidence * CONFIDENCE_SCALE).toLong())
            .putString(predictionModelKey(phoneNumber), modelName)
            .putLong(predictionTimeKey(phoneNumber), savedAtMs)
            .apply()
    }

    fun getCachedPrediction(
        phoneNumber: String,
        maxAgeMs: Long,
        currentTimeMs: Long = System.currentTimeMillis(),
    ): CachedPrediction? {
        val savedAt = prefs.getLong(predictionTimeKey(phoneNumber), -1L)
        if (savedAt <= 0L || currentTimeMs - savedAt > maxAgeMs) {
            return null
        }
        val label = prefs.getString(predictionLabelKey(phoneNumber), null) ?: return null
        val modelName = prefs.getString(predictionModelKey(phoneNumber), null) ?: return null
        val confidence = prefs.getLong(predictionConfidenceKey(phoneNumber), -1L)
        if (confidence < 0L) return null
        return CachedPrediction(
            label = label,
            confidence = confidence / CONFIDENCE_SCALE.toDouble(),
            modelName = modelName,
            savedAtMs = savedAt,
        )
    }

    fun saveAssistantTranscript(phoneNumber: String, transcript: String) {
        prefs.edit()
            .putString(assistantTranscriptKey(phoneNumber), transcript)
            .apply()
    }

    fun getAssistantTranscript(phoneNumber: String): String? {
        return prefs.getString(assistantTranscriptKey(phoneNumber), null)
    }

    fun saveAssistantVerdict(
        phoneNumber: String,
        verdict: String,
        confidence: Double,
        actionTaken: String? = null,
        savedAtMs: Long = System.currentTimeMillis(),
    ) {
        prefs.edit()
            .putString(assistantVerdictKey(phoneNumber), verdict)
            .putLong(assistantConfidenceKey(phoneNumber), (confidence * CONFIDENCE_SCALE).toLong())
            .putString(assistantActionKey(phoneNumber), actionTaken)
            .putLong(assistantTimeKey(phoneNumber), savedAtMs)
            .apply()
    }

    fun saveAssistantAction(phoneNumber: String, actionTaken: String) {
        prefs.edit()
            .putString(assistantActionKey(phoneNumber), actionTaken)
            .apply()
    }

    fun getAssistantReview(phoneNumber: String): AssistantReview? {
        val transcript = getAssistantTranscript(phoneNumber)
        val verdict = prefs.getString(assistantVerdictKey(phoneNumber), null) ?: return null
        val confidence = prefs.getLong(assistantConfidenceKey(phoneNumber), -1L)
        val actionTaken = prefs.getString(assistantActionKey(phoneNumber), null)
        val savedAtMs = prefs.getLong(assistantTimeKey(phoneNumber), -1L)
        if (confidence < 0L || savedAtMs <= 0L) return null
        return AssistantReview(
            phoneNumber = phoneNumber,
            transcript = transcript,
            verdict = verdict,
            confidence = confidence / CONFIDENCE_SCALE.toDouble(),
            actionTaken = actionTaken,
            savedAtMs = savedAtMs,
        )
    }

    fun getLastResult(): String? = prefs.getString(KEY_LAST_RESULT, null)

    fun getLastScreenedNumber(): String? = prefs.getString(KEY_LAST_NUMBER, null)

    private fun reportKey(phoneNumber: String) = "reports_$phoneNumber"
    private fun recentCallKey(phoneNumber: String) = "recent_$phoneNumber"
    private fun lastSeenKey(phoneNumber: String) = "last_seen_$phoneNumber"
    private fun predictionLabelKey(phoneNumber: String) = "prediction_label_$phoneNumber"
    private fun predictionConfidenceKey(phoneNumber: String) = "prediction_confidence_$phoneNumber"
    private fun predictionModelKey(phoneNumber: String) = "prediction_model_$phoneNumber"
    private fun predictionTimeKey(phoneNumber: String) = "prediction_time_$phoneNumber"
    private fun assistantTranscriptKey(phoneNumber: String) = "assistant_transcript_$phoneNumber"
    private fun assistantVerdictKey(phoneNumber: String) = "assistant_verdict_$phoneNumber"
    private fun assistantConfidenceKey(phoneNumber: String) = "assistant_confidence_$phoneNumber"
    private fun assistantTimeKey(phoneNumber: String) = "assistant_time_$phoneNumber"
    private fun assistantActionKey(phoneNumber: String) = "assistant_action_$phoneNumber"

    companion object {
        private const val PREFS_NAME = "spam_call_detector_prefs"
        private const val KEY_LAST_NUMBER = "last_number"
        private const val KEY_LAST_RESULT = "last_result"
        private const val CONFIDENCE_SCALE = 10_000
    }
}

data class CachedPrediction(
    val label: String,
    val confidence: Double,
    val modelName: String,
    val savedAtMs: Long,
)

data class AssistantReview(
    val phoneNumber: String,
    val transcript: String?,
    val verdict: String,
    val confidence: Double,
    val actionTaken: String?,
    val savedAtMs: Long,
)
