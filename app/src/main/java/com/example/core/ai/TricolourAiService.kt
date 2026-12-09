package com.example.core.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TricolourAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

enum class AiArtStyle(val displayName: String, val promptStyle: String) {
    TRADITIONAL_POWDER("Rangoli Powder Art", "overhead photograph of authentic coloured rangoli powder art on clean stone floor"),
    FLORAL_PETALS("Flower Petal Rangoli", "overhead photograph of traditional Indian rangoli crafted from marigold, jasmine, and green leaves"),
    DIGITAL_VECTOR("Crisp Digital Mandala", "high-precision flat editorial Indian mandala illustration with crisp symmetrical geometry"),
    WATERCOLOUR_POSTER("Watercolour Competition Poster", "fine Indian watercolour and ink national festival art poster on textured handmade paper"),
    MINIMAL_MODERN("Modern Minimalist Art", "clean contemporary graphic art composition with bold negative space and sharp Indian Tricolour geometry")
}

data class AiDesignConcept(
    val title: String,
    val enhancedPrompt: String,
    val compositionNotes: String,
    val suggestedMaterials: List<String>
)

data class AiCompetitionReview(
    val isCompetitionReady: Boolean,
    val colorAccuracyScore: Int,
    val symmetryScore: Int,
    val chakraStructureScore: Int,
    val verdict: String,
    val recommendations: List<String>
)

sealed interface AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>
    data class Error(val message: String) : AiResult<Nothing>
}

/**
 * Optional online AI service powered exclusively by Firebase AI Logic (`Firebase.ai`).
 * - Image synthesis & variations: `gemini-nano-banana-2.1`
 * - Prompt enhancement, structured concepts & multimodal competition readiness review:
 *   `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic failover to `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL).
 */
class TricolourAiService {

    private val conceptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short poetic artwork title"),
            "enhancedPrompt" to Schema.string(description = "Rich detailed image generation prompt specifying official Indian Tricolour Saffron #FF9933, White #FFFFFF, India Green #138808, and 24-spoke Navy Blue Ashoka Chakra #000080"),
            "compositionNotes" to Schema.string(description = "Brief 2-sentence explanation of visual balance and cultural motifs"),
            "suggestedMaterials" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 practical physical art or rangoli materials"
            )
        )
    )

    private val reviewSchema = Schema.obj(
        properties = mapOf(
            "isCompetitionReady" to Schema.boolean(description = "True if Tricolour accuracy, symmetry, and Chakra structure are strong enough for a national festival competition"),
            "colorAccuracyScore" to Schema.integer(description = "Score from 0 to 100 for authentic Indian Tricolour Saffron, White, India Green, and Navy Blue balance"),
            "symmetryScore" to Schema.integer(description = "Score from 0 to 100 for geometric balance and radial/compositional symmetry"),
            "chakraStructureScore" to Schema.integer(description = "Score from 0 to 100 for clarity and 24-spoke accuracy of the Ashoka Chakra, or 85 if no Chakra was requested"),
            "verdict" to Schema.string(description = "Concise 1-2 sentence jury-style quality verdict"),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 actionable suggestions to elevate competition readiness"
            )
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryConceptModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, conceptSchema)
    }

    private val fallbackConceptModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, conceptSchema)
    }

    private val primaryReviewModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, reviewSchema)
    }

    private val fallbackReviewModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, reviewSchema)
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun enhancePromptAndConcept(
        userPrompt: String,
        style: AiArtStyle,
        competitionContext: String?
    ): AiResult<AiDesignConcept> {
        return try {
            val instruction = buildString {
                appendLine("You are an expert Indian Tricolour art director and national rangoli competition coach.")
                appendLine("Enhance the user's artwork idea into a vivid, culturally respectful, competition-ready prompt.")
                appendLine("Always preserve authentic Indian National Tricolour hues: Saffron (#FF9933), Pure White (#FFFFFF), India Green (#138808), and a precise 24-spoke Navy Blue (#000080) Ashoka Chakra.")
                appendLine("Target style: ${style.displayName} (${style.promptStyle}).")
                if (!competitionContext.isNullOrBlank()) {
                    appendLine("Competition category: $competitionContext.")
                }
                appendLine("User idea: \"$userPrompt\"")
            }
            val jsonStr = runWithFallback(primaryConceptModel, fallbackConceptModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(instruction).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) {
                return AiResult.Error("Model returned an empty concept response.")
            }
            val json = JSONObject(jsonStr)
            val matArr = json.optJSONArray("suggestedMaterials")
            val materials = buildList {
                if (matArr != null) {
                    for (i in 0 until matArr.length()) {
                        add(matArr.getString(i))
                    }
                }
            }
            AiResult.Success(
                AiDesignConcept(
                    title = json.optString("title", "Tiranga Concept"),
                    enhancedPrompt = json.optString("enhancedPrompt", userPrompt),
                    compositionNotes = json.optString("compositionNotes", ""),
                    suggestedMaterials = materials
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Prompt enhancement timed out", e)
            AiResult.Error("Prompt enhancement timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prompt enhancement failed", e)
            AiResult.Error(e.localizedMessage ?: "Failed to enhance prompt.")
        }
    }

    suspend fun generateArtworkImage(
        promptText: String,
        style: AiArtStyle,
        competitionCategory: String? = null,
        referenceBitmap: Bitmap? = null,
        isVariation: Boolean = false
    ): AiResult<Bitmap> {
        return try {
            val fullPrompt = buildString {
                if (isVariation && referenceBitmap != null) {
                    append("Create a fresh, distinctly different artistic composition inspired by this Indian Tricolour design. ")
                } else if (referenceBitmap != null) {
                    append("Transform the visual motif and structure of this reference photo into an original Indian National Tricolour rangoli artwork. ")
                }
                append(promptText.trim())
                append(". Visual style: ${style.promptStyle}.")
                if (!competitionCategory.isNullOrBlank()) {
                    append(" Designed for $competitionCategory.")
                }
                append(" Strictly honour official Indian National Flag colours: Saffron (#FF9933), Pure White (#FFFFFF), India Green (#138808), and a crisp, symmetrical 24-spoke Navy Blue (#000080) Ashoka Chakra. Clean centered composition, no text, no watermark.")
            }

            val bitmap = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
                val response = if (referenceBitmap != null) {
                    imageGenModel.generateContent(
                        content {
                            image(referenceBitmap)
                            text(fullPrompt)
                        }
                    )
                } else {
                    imageGenModel.generateContent(fullPrompt)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }

            if (bitmap != null) {
                AiResult.Success(bitmap)
            } else {
                AiResult.Error("No image was returned by the AI model. Try rephrasing your prompt.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            AiResult.Error("AI image generation timed out after 60 seconds. Please try again.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Quota exceeded during image generation", e)
            AiResult.Error("AI image generation rate limit or quota reached. Please try again later.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            AiResult.Error(e.localizedMessage ?: "AI image generation failed. Offline procedural generator remains available.")
        }
    }

    suspend fun evaluateCompetitionReadiness(artwork: Bitmap): AiResult<AiCompetitionReview> {
        return try {
            val prompt = content {
                image(artwork)
                text(
                    "Inspect this AI-generated Indian Tricolour artwork or rangoli for competition readiness. " +
                        "Evaluate: (1) Colour accuracy against official Saffron #FF9933, White #FFFFFF, India Green #138808, and Navy Blue #000080; " +
                        "(2) Symmetry and compositional balance; " +
                        "(3) Ashoka Chakra structure (clear wheel rim, hub, and symmetrical 24-spoke appearance without distortion). " +
                        "Return strict JSON matching the schema."
                )
            }
            val jsonStr = runWithFallback(primaryReviewModel, fallbackReviewModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) {
                return AiResult.Error("Model returned an empty quality check.")
            }
            val json = JSONObject(jsonStr)
            val recArr = json.optJSONArray("recommendations")
            val recs = buildList {
                if (recArr != null) {
                    for (i in 0 until recArr.length()) {
                        add(recArr.getString(i))
                    }
                }
            }
            AiResult.Success(
                AiCompetitionReview(
                    isCompetitionReady = json.optBoolean("isCompetitionReady", false),
                    colorAccuracyScore = json.optInt("colorAccuracyScore", 80).coerceIn(0, 100),
                    symmetryScore = json.optInt("symmetryScore", 80).coerceIn(0, 100),
                    chakraStructureScore = json.optInt("chakraStructureScore", 80).coerceIn(0, 100),
                    verdict = json.optString("verdict", "Artwork evaluated."),
                    recommendations = recs
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quality check timed out", e)
            AiResult.Error("Quality inspection timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quality check failed", e)
            AiResult.Error(e.localizedMessage ?: "Competition readiness check failed.")
        }
    }
}
