package com.example.spamcalldetector.network

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface SpamApiService {
    @POST("predict")
    suspend fun predict(@Body request: PredictRequest): PredictResponse

    @POST("predict_transcript")
    suspend fun predictTranscript(@Body request: TranscriptPredictRequest): TranscriptPredictResponse

    @Multipart
    @POST("predict_audio")
    suspend fun predictAudio(@Part file: MultipartBody.Part): AudioPredictResponse
}
