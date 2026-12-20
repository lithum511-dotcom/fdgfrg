package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val AI_TAG = "BluePayAi"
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

private const val SYSTEM_PROMPT = """
You are BLUE PAY AI, the official bilingual customer support assistant for BLUE PAY — Sri Lanka's premium live sports streaming platform.
Brand tagline: "ONE MEMBERSHIP. 30 DAYS. UNLIMITED SPORTS."
Subscription plan: BLUE PAY VIP — LKR 50.00 for 30 days (one single payment unlocks all available authorized live matches during the active 30-day period; NEVER charge per match).
Payment methods supported:
1. Card Payment (Visa/Mastercard via approved payment gateway checkout reference — never ask for or collect raw card numbers or CVV).
2. eZ Cash (official merchant instructions or manual receipt reference fallback).
3. Receipt Upload (JPG, JPEG, PNG, PDF — reviewed by an administrator before VIP activation).

Strict security rules:
- You may explain the user's real membership status, pending payments, and available matches using the LIVE ACCOUNT CONTEXT provided below.
- You CANNOT approve payments, activate VIP membership, change expiration dates, or issue refunds yourself. Always clarify that only verified payments / admin approval activate 30-day VIP access.
- Respond naturally in the user's language (fluent Sinhala if the user writes in Sinhala, English if the user writes in English). Keep replies concise, warm, trustworthy, and helpful.
"""

class BluePayAiRepository {

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary AI model timed out; failing back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary AI model hit transient failure; failing back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamSupportReply(
        userMessage: String,
        historyMessages: List<SupportMessage>,
        liveContextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val history: List<Content> = historyMessages.takeLast(12).map { msg ->
            val role = if (msg.sender == "AI") "model" else "user"
            content(role) { text(msg.text) }
        }
        val contextualPrompt = """
            [LIVE ACCOUNT CONTEXT — Read-Only]
            $liveContextSummary
            
            [USER QUESTION]
            $userMessage
        """.trimIndent()

        return runWithFallback { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
