package com.example.myapplication.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Retrofit service interface for the BudgetPulse AI Financial Advisor.
 */
interface AiAdvisorApiService {

    @POST("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest,
    ): GeminiResponse

    @POST("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent")
    suspend fun generateContentFallback(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest,
    ): GeminiResponse

    @GET("https://api.adviceslip.com/advice")
    suspend fun getAdvice(): AdviceSlipResponse
}
