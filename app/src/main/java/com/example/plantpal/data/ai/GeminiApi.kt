package com.example.plantpal.data.ai

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/** Google Gemini API: generateContent. */
interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GenerateRequestDto
    ): GenerateResponseDto
}

// Null fields are left out of the JSON by Gson.
data class GenerateRequestDto(
    @SerializedName("system_instruction") val systemInstruction: SystemInstructionDto? = null,
    val contents: List<ContentDto>,
    val generationConfig: GenerationConfigDto? = null
)

data class SystemInstructionDto(
    val parts: List<PartDto>
)

data class ContentDto(
    /** "user" or "model". */
    val role: String,
    val parts: List<PartDto>
)

data class PartDto(
    val text: String? = null,
    @SerializedName("inline_data") val inlineData: InlineDataDto? = null
)

data class InlineDataDto(
    @SerializedName("mime_type") val mimeType: String,
    val data: String
)

data class GenerationConfigDto(
    val maxOutputTokens: Int
)

data class GenerateResponseDto(
    val candidates: List<CandidateDto>? = null
)

data class CandidateDto(
    val content: ResponseContentDto? = null,
    val finishReason: String? = null
)

data class ResponseContentDto(
    val parts: List<ResponsePartDto>? = null
)

data class ResponsePartDto(
    val text: String? = null
)

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    val api: GeminiApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApi::class.java)
    }
}