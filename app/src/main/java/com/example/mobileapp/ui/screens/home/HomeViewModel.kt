package com.example.mobileapp.ui.screens.home

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

const val DESCRIPTION_MAX_LENGTH = 300

data class HomeUiState(
    val description: String = "",
    val selectedMood: GardenMood? = null,
    // Placeholder token count until the backend provides the real quota.
    val quotaRemaining: Int = 12,
    val quotaTotal: Int = 12,
) {
    val canGenerate: Boolean get() = description.isNotBlank() && quotaRemaining > 0
}

@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun onDescriptionChange(value: String) =
        _uiState.update { it.copy(description = value.take(DESCRIPTION_MAX_LENGTH)) }

    /**
     * Toggles the selected mood and optionally pre-fills the narrative input
     * when tapped, matching the "Tap to fill" cue in the UI.
     */
    fun onMoodClick(mood: GardenMood, starterPrompt: String) =
        _uiState.update { current ->
            val isDeselecting = current.selectedMood == mood
            current.copy(
                selectedMood = if (isDeselecting) null else mood,
                description = if (!isDeselecting) starterPrompt.take(DESCRIPTION_MAX_LENGTH) else current.description,
            )
        }

    fun onGenerateClick() {
        // TODO:
        // 1. Run ML Kit to extract key structured points from user's narrative (and optional photo)
        //    as plant-matching guidance.
        // 2. Send extracted key points + narrative + mood to the backend / LLM recommendation API.
    }
}
