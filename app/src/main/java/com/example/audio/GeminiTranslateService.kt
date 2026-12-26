package com.example.audio

import android.util.Log
import com.example.domain.TranslateLanguage
import com.example.domain.TranslateMode
import com.example.domain.TranslateSpeed
import com.example.domain.TranslationResult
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

private const val TAG = "GeminiTranslateService"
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

/**
 * Real Live Translate service powered by Firebase AI Logic (`Firebase.ai`) — zero hardcoded API key.
 * - [TranslateSpeed.FAST] (default): calls `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) directly
 *   for lower spoken latency.
 * - [TranslateSpeed.QUALITY]: calls `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic failover
 *   to `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL) on timeouts, 429 quota, and transient 503/504 errors.
 */
class GeminiTranslateService {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "detectedSourceLang" to Schema.string(description = "Detected source language name"),
            "translatedText" to Schema.string(description = "Natural spoken translation in target language"),
        ),
    )

    private val systemInstructionContent = content {
        text(
            "You are Wavers Live Translate, a real-time spoken interpreter for Bluetooth earbuds. " +
                "Translate concisely and naturally for voice playback. Preserve tone and names. " +
                "Return ONLY valid JSON matching the schema with no commentary.",
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstructionContent,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@GeminiTranslateService.responseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun translate(
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        mode: TranslateMode,
        transcript: String,
        speed: TranslateSpeed = TranslateSpeed.FAST,
    ): TranslationResult {
        val started = System.currentTimeMillis()
        val modeHint = when (mode) {
            TranslateMode.EARBUD_LISTEN -> "Listener wearing earbuds — prioritize immediate spoken clarity."
            TranslateMode.CONVERSATION -> "Two-way conversation — keep phrasing natural and polite."
            TranslateMode.AMBIENT -> "Ambient announcements or distant speech — keep concise."
        }
        val prompt = buildString {
            appendLine("Mode: $modeHint")
            appendLine("Source language hint: ${sourceLang.label}")
            appendLine("Target language: ${targetLang.label} (${targetLang.bcp47})")
            appendLine("Utterance to translate: \"$transcript\"")
        }

        val streamCollect: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        val rawJson = when (speed) {
            TranslateSpeed.FAST -> withTimeout(PRIMARY_TIMEOUT_MS) { streamCollect(fallbackModel) }
            TranslateSpeed.QUALITY -> runWithFallback(streamCollect)
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Translation model returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val translatedText = json.getString("translatedText")
        val detected = json.optString("detectedSourceLang", sourceLang.label)
        val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)

        return TranslationResult(
            sourceText = transcript,
            detectedSourceLang = detected,
            translatedText = translatedText,
            latencyMs = elapsed,
        )
    }

    fun friendlyErrorMessage(e: Exception): String {
        val msg = e.message.orEmpty().lowercase()
        return when {
            e is TimeoutCancellationException -> "Translation timed out — please try again."
            e is QuotaExceededException || "429" in msg || "resource_exhausted" in msg ->
                "Gemini quota limit reached (429). Wait a moment and retry."
            "503" in msg || "unavailable" in msg || "overloaded" in msg ->
                "Translation service temporarily busy (503). Retry in a few seconds."
            "app check" in msg || "403" in msg ->
                "App Check attestation failed (403). Verify Firebase provisioning."
            else -> e.localizedMessage ?: "Live translation failed."
        }
    }
}
