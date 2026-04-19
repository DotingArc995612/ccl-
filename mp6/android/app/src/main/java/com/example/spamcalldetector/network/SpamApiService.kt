package com.example.spamcalldetector.network

import retrofit2.http.Body
import retrofit2.http.POST

interface SpamApiService {
    @POST("predict")
    suspend fun predict(@Body request: PredictRequest): PredictResponse

    @POST("predict_transcript")
    suspend fun predictTranscript(@Body request: TranscriptPredictRequest): TranscriptPredictResponse
}
