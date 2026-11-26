package com.example.myapplication.data.remote

import kotlinx.serialization.Serializable

/**
 * Request body for the Gemini generateContent REST API.
 */
@Serializable
data class GeminiRequest(
    val contents: List<GeminiContent>,
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
data class GeminiPart(
    val text: String = "",
)

/**
 * Response body returned by the Gemini generateContent REST API.
 */
@Serializable
data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList(),
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null,
)

/**
 * Response body for the public Advice Slip fallback endpoint.
 */
@Serializable
data class AdviceSlipResponse(
    val slip: AdviceSlip = AdviceSlip(),
)

@Serializable
data class AdviceSlip(
    val id: Int = 0,
    val advice: String = "",
)
