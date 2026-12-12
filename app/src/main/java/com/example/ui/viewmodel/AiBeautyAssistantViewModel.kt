package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

/**
 * Assistant beauté désactivé.
 *
 * L'ancienne version envoyait les questions des utilisatrices à Google (Gemini via Firebase AI),
 * donc hors d'Algérie. Tant qu'aucun modèle n'est hébergé en Algérie, l'assistant ne transmet rien
 * et affiche ce message. Aucune donnée ne quitte le téléphone.
 */
class AiBeautyAssistantViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun consultBeautyAssistant(userPrompt: String) {
        if (userPrompt.isBlank()) return
        _uiState.value = AiUiState.Error(DISABLED_MESSAGE)
    }

    fun resetState() {
        _uiState.value = AiUiState.Idle
    }

    companion object {
        const val DISABLED_MESSAGE =
            "L'assistant beauté est désactivé : il envoyait vos questions à un service hors d'Algérie. " +
                "Il reviendra quand un modèle hébergé en Algérie sera disponible."
    }
}
