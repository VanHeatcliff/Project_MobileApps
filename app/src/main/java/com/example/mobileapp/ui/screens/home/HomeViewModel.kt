package com.example.mobileapp.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.data.repository.ConversationHistoryItem
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

const val DESCRIPTION_MAX_LENGTH = 300

data class HomeUiState(
    val description: String = "",
    val selectedMood: GardenMood? = null,
    val attachedPhotoBase64: String? = null,
    val quotaRemaining: Int = 3,
    val quotaTotal: Int = 3,
    val isPro: Boolean = false,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val resumedConversation: ConversationHistoryItem? = null,
) {
    val canGenerate: Boolean get() = description.isNotBlank() && quotaRemaining > 0 && !isGenerating
    val hasAttachedPhoto: Boolean get() = !attachedPhotoBase64.isNullOrBlank()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.quota.collect { q ->
                if (q != null) {
                    val pro = q.tier.equals("paid", ignoreCase = true) || q.tier.equals("pro", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            quotaRemaining = q.quotaRemaining,
                            quotaTotal = q.quotaTotal,
                            isPro = pro,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.resumedConversation.collect { conv ->
                _uiState.update { state ->
                    val matchedMood = conv?.mood?.let { apiMood ->
                        GardenMood.entries.find { it.apiValue.equals(apiMood, ignoreCase = true) }
                    }
                    state.copy(
                        resumedConversation = conv,
                        selectedMood = matchedMood ?: state.selectedMood,
                    )
                }
            }
        }
        if (repository.isLoggedIn) {
            viewModelScope.launch { repository.refreshQuota() }
        }
    }

    fun onClearResumedConversation() {
        repository.clearResumedConversation()
    }

    fun onUpgradeToPro() {
        viewModelScope.launch {
            if (repository.isLoggedIn) {
                repository.simulateUpgradeToPro().onFailure {
                    _uiState.update { it.copy(isPro = true, quotaRemaining = 15, quotaTotal = 15) }
                }
            } else {
                _uiState.update { it.copy(isPro = true, quotaRemaining = 15, quotaTotal = 15) }
            }
        }
    }

    fun onDowngradeToFree() {
        viewModelScope.launch {
            if (repository.isLoggedIn) {
                repository.simulateDowngradeToFree().onFailure {
                    _uiState.update { it.copy(isPro = false, quotaRemaining = 3, quotaTotal = 3) }
                }
            } else {
                _uiState.update { it.copy(isPro = false, quotaRemaining = 3, quotaTotal = 3) }
            }
        }
    }

    fun onDescriptionChange(value: String) =
        _uiState.update { it.copy(description = value.take(DESCRIPTION_MAX_LENGTH), errorMessage = null) }

    fun onMoodClick(mood: GardenMood, starterPrompt: String) =
        _uiState.update { current ->
            val isDeselecting = current.selectedMood == mood
            current.copy(
                selectedMood = if (isDeselecting) null else mood,
                description = if (!isDeselecting) starterPrompt.take(DESCRIPTION_MAX_LENGTH) else current.description,
                errorMessage = null,
            )
        }

    fun onPhotoSelected(base64: String?) =
        _uiState.update { it.copy(attachedPhotoBase64 = base64, errorMessage = null) }

    /**
     * 1. Ekstraksi key points on-device (TFLite / rules) dilakukan di [RindawnRepository.generateGarden].
     * 2. Kirim narasi + mood + key points (+ foto opsional) ke `POST /api/v1/gardens/generate` (Ktor + Gemini API).
     * 3. Jika belum login / server offline, tetap lanjut ke hasil agar preview UI tetap bisa diuji.
     */
    fun onGenerateClick(onGenerated: () -> Unit) {
        val state = _uiState.value
        if (!state.canGenerate) return
        if (!repository.isLoggedIn) {
            onGenerated()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            repository.generateGarden(
                description = state.description.trim(),
                mood = state.selectedMood?.apiValue,
                imageBase64 = state.attachedPhotoBase64,
            ).onSuccess {
                _uiState.update { it.copy(isGenerating = false, attachedPhotoBase64 = null) }
                onGenerated()
            }.onFailure { err ->
                _uiState.update { it.copy(isGenerating = false, errorMessage = err.message ?: "Gagal membuat desain taman.") }
            }
        }
    }
}
