package com.example.plantpal.data.ai

import com.example.plantpal.BuildConfig
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** One message of the conversation. [imageBase64] is a JPEG, if the user attached a photo. */
data class ChatTurn(
    val role: String,
    val text: String,
    val imageBase64: String? = null
)

sealed interface AiResult {
    data class Answer(val text: String) : AiResult
    data object NoKey : AiResult
    data object Offline : AiResult
    data class Failed(val message: String) : AiResult
}

class AiRepository(
    private val api: GeminiApi = GeminiClient.api,
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) {

    suspend fun ask(turns: List<ChatTurn>, plantContext: String?): AiResult {
        if (apiKey.isBlank()) return AiResult.NoKey

        val request = GenerateRequestDto(
            systemInstruction = SystemInstructionDto(
                parts = listOf(PartDto(text = buildSystemPrompt(plantContext)))
            ),
            contents = turns.map { it.toDto() },
            generationConfig = GenerationConfigDto(maxOutputTokens = MAX_OUTPUT_TOKENS)
        )

        var lastError: AiResult = AiResult.Failed("Something went wrong. Please try again.")

        // Try each model in turn; move on to the next only when the service is busy or over quota.
        for (model in MODELS) {
            try {
                val response = api.generateContent(model, apiKey, request)
                val candidate = response.candidates.orEmpty().firstOrNull()
                val text = candidate?.content?.parts.orEmpty()
                    .mapNotNull { it.text }
                    .joinToString("")
                    .trim()

                return when {
                    text.isNotEmpty() -> AiResult.Answer(text)
                    candidate?.finishReason == "SAFETY" ->
                        AiResult.Failed("The AI could not answer this because of its safety filter. Try rephrasing.")
                    else -> AiResult.Failed("The AI returned an empty answer. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                lastError = AiResult.Failed(httpMessage(e.code()))
                val retryable = e.code() == 429 || e.code() in 500..599
                if (!retryable) return lastError
            } catch (e: IOException) {
                return AiResult.Offline
            } catch (e: Exception) {
                return AiResult.Failed("Something went wrong. Please try again.")
            }
        }
        return lastError
    }

    private fun ChatTurn.toDto(): ContentDto {
        val parts = buildList {
            // The image goes first, then the question about it.
            imageBase64?.let {
                add(PartDto(inlineData = InlineDataDto(mimeType = "image/jpeg", data = it)))
            }
            add(PartDto(text = text))
        }
        // Gemini calls the assistant role "model".
        return ContentDto(role = if (role == "assistant") "model" else "user", parts = parts)
    }

    private fun buildSystemPrompt(plantContext: String?): String =
        if (plantContext == null) SYSTEM_PROMPT else "$SYSTEM_PROMPT\n\n$plantContext"

    private fun httpMessage(code: Int): String = when (code) {
        400 -> "The request was rejected (400). Check GEMINI_API_KEY in local.properties, or the photo may be too large."
        401, 403 -> "The API key was rejected. Check GEMINI_API_KEY in local.properties."
        404 -> "Model not found. Check the MODEL name in AiRepository."
        429 -> "The free quota is used up or there are too many requests (429). Wait a minute and try again."
        in 500..599 -> "The AI service is busy (error $code). Try again in a moment."
        else -> "The request failed (error $code)."
    }

    private companion object {
        // Tried in order. If one is busy, the next is used.
        val MODELS = listOf("gemini-3.1-flash-lite", "gemini-3.6-flash")

        // Thinking tokens may count towards this limit, so it is set higher than the answer needs.
        const val MAX_OUTPUT_TOKENS = 1500

        const val SYSTEM_PROMPT =
            "You are the plant care assistant inside the PlantPal app. " +
                    "Give short, practical advice in plain English (at most about 150 words). " +
                    "If a photo is attached, describe what you can see and what it may mean. " +
                    "If you are not sure, say so and name what to check. " +
                    "You are not a professional diagnosis: when the user describes a problem, " +
                    "remind them briefly that this is only a suggestion."
    }
}