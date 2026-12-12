package com.example.data

import android.util.Log
import com.example.model.AiCarouselCopyResult
import com.example.model.AiSlideCopy
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "AiCopyRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCopyRepository {

    private val copySchema = Schema.obj(
        properties = mapOf(
            "hooks" to Schema.array(
                items = Schema.string(),
                description = "Three short, scroll-stopping opening hook variations for slide 1"
            ),
            "slides" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slideIndex" to Schema.integer(description = "Zero-based slide index"),
                        "headline" to Schema.string(description = "Concise editorial headline (2-7 words)"),
                        "body" to Schema.string(description = "Short supporting copy (6-18 words)")
                    )
                ),
                description = "Slide-by-slide headlines and short editorial body text"
            ),
            "caption" to Schema.string(description = "Ready-to-post social media caption in the requested tone"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 curated relevant hashtags without spaces"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are an editorial creative director crafting minimalist Instagram and LinkedIn carousel copy. " +
                "Keep headlines crisp, punchy, and visually scannable so they look refined on design slides. " +
                "Avoid cliches, excessive emojis, and filler."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = copySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateCarouselCopy(
        topic: String,
        tone: String,
        slideCount: Int,
        platform: String
    ): Result<AiCarouselCopyResult> {
        val safeSlideCount = slideCount.coerceIn(2, 10)
        val prompt = buildString {
            appendLine("Create a cohesive $safeSlideCount-slide visual carousel for $platform.")
            appendLine("Topic: ${topic.trim()}")
            appendLine("Editorial Tone: $tone")
            appendLine("Requirements:")
            appendLine("- Generate exactly $safeSlideCount items in 'slides' with slideIndex from 0 to ${safeSlideCount - 1}.")
            appendLine("- Slide 0 is the cover hook; middle slides unfold the narrative; the final slide has a subtle reflection or call to action.")
            appendLine("- Keep each headline concise (2 to 6 words) and each body concise (8 to 16 words) so it fits cleanly over photography.")
            appendLine("- Provide 3 alternative opening hooks in 'hooks', a polished post caption, and 6 clean hashtags.")
        }

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response. Please try again."))
            }

            val root = JSONObject(jsonString)
            val hooksArray = root.optJSONArray("hooks")
            val hooks = buildList {
                if (hooksArray != null) {
                    for (i in 0 until hooksArray.length()) {
                        val h = hooksArray.optString(i).trim()
                        if (h.isNotEmpty()) add(h)
                    }
                }
            }

            val slidesArray = root.optJSONArray("slides")
            val slides = buildList {
                if (slidesArray != null) {
                    for (i in 0 until slidesArray.length()) {
                        val obj = slidesArray.optJSONObject(i) ?: continue
                        add(
                            AiSlideCopy(
                                slideIndex = obj.optInt("slideIndex", i).coerceIn(0, safeSlideCount - 1),
                                headline = obj.optString("headline").trim(),
                                body = obj.optString("body").trim()
                            )
                        )
                    }
                }
            }

            val caption = root.optString("caption").trim()
            val tagsArray = root.optJSONArray("hashtags")
            val hashtags = buildList {
                if (tagsArray != null) {
                    for (i in 0 until tagsArray.length()) {
                        val tag = tagsArray.optString(i).trim()
                        if (tag.isNotEmpty()) {
                            add(if (tag.startsWith("#")) tag else "#$tag")
                        }
                    }
                }
            }

            Result.success(
                AiCarouselCopyResult(
                    hooks = hooks,
                    slides = slides,
                    caption = caption,
                    hashtags = hashtags
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Carousel copy generation timed out after fallback attempt", e)
            Result.failure(Exception("Generation timed out. Please check your connection and try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Carousel copy generation failed", e)
            Result.failure(e)
        }
    }
}
