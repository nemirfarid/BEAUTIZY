package com.example.ui.viewmodel

import android.util.Log
import com.example.data.AiAnswerCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiBeautyAssistantViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

/** Longest question sent to the AI assistant; longer text is cut, to limit cost and abuse. */
const val AI_MAX_PROMPT_CHARS = 1_000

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
    "deadline exceeded"
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiBeautyAssistantViewModel : ViewModel() {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback model", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun consultBeautyAssistant(userPrompt: String) {
        if (userPrompt.isBlank()) return
        // One question at a time: taps while an answer is coming are ignored.
        if (_uiState.value is AiUiState.Loading || _uiState.value is AiUiState.Streaming) return
        val prompt = userPrompt.trim().take(AI_MAX_PROMPT_CHARS)
        // Same question already answered: no new paid call.
        AiAnswerCache.shared.get(prompt)?.let { saved ->
            _uiState.value = AiUiState.Success(saved)
            return
        }
        viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                val systemPrompt = "Tu es le Directeur Artistique et Expert Beauté en chef de BEAUTIZY DZ. " +
                    "Tu proposes des conseils personnalisés haut de gamme (skincare, parfumerie, rituels de spa, coiffure) " +
                    "adaptés aux spécificités du marché algérien (climat, produits d'exception, traditions de soin). " +
                    "Sois inspirant, élégant, professionnel et concis.\n\nDemande de l'utilisatrice/utilisateur : $prompt"

                val fullText = runWithFallback { model ->
                    val accumulated = StringBuilder()
                    model.generateContentStream(systemPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.value = AiUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (fullText.isNotBlank()) {
                    AiAnswerCache.shared.put(prompt, fullText)
                    _uiState.value = AiUiState.Success(fullText)
                } else {
                    _uiState.value = AiUiState.Error("L'assistant n'a pas renvoyé de réponse.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI consultation timed out", e)
                _uiState.value = AiUiState.Error("Délai d'attente dépassé. Veuillez réessayer.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI consultation failed", e)
                _uiState.value = AiUiState.Error(e.localizedMessage ?: "Erreur de connexion à l'assistant beauté.")
            }
        }
    }

    fun resetState() {
        _uiState.value = AiUiState.Idle
    }
}
