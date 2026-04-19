package com.example.spamcalldetector.network

data class PredictRequest(
    val phone_number: String,
    val recent_call_count: Int,
    val user_report_count: Int,
    val in_contacts: Boolean,
    val last_seen_days: Double,
)

data class PredictResponse(
    val label: String,
    val confidence: Double,
    val model_name: String,
    val features: Map<String, Double>,
)

data class TranscriptPredictRequest(
    val phone_number: String,
    val transcript: String,
    val recent_call_count: Int,
    val user_report_count: Int,
    val in_contacts: Boolean,
    val last_seen_days: Double,
)

data class TranscriptPredictResponse(
    val label: String,
    val confidence: Double,
    val recommended_action: String,
    val model_name: String,
    val metadata_label: String,
    val metadata_confidence: Double,
    val transcript_score: Double,
    val combined_score: Double,
    val reasons: List<String>,
    val transcript_features: Map<String, Any>,
    val metadata_features: Map<String, Double>,
)

data class AudioPredictResponse(
    val label: String,
    val confidence: Double,
    val model_name: String,
    val features: Map<String, Double>
)
