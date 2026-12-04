package com.example.mobileapp.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.data.remote.dto.GardenProfileDto
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val fullName: String = "Alex Rivera",
    val email: String = "alex.rivera@rindawn.app",
    val avatarUrl: String? = null,
    val savedDesignsCount: Int = 0,
    val myPlantsCount: Int = 0,
    val aiTokensLeft: Int = 12,
    val profileTags: List<String> = emptyList(),
    val careRemindersEnabled: Boolean = true,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    private fun initialState(): ProfileUiState {
        return if (repository.isLoggedIn) {
            ProfileUiState(
                fullName = repository.cachedUserName.orEmpty().ifBlank { "Pengguna Rindawn" },
                email = repository.cachedUserEmail.orEmpty(),
                avatarUrl = repository.cachedUserAvatarUrl,
                aiTokensLeft = repository.quota.value?.quotaRemaining ?: 12,
            )
        } else {
            ProfileUiState(
                fullName = "Pengguna Rindawn",
                email = "pengguna@rindawn.app",
                profileTags = listOf("Dalam Ruangan", "Sedang", "Matahari Penuh", "Minimalis"),
            )
        }
    }

    fun refresh() {
        if (!repository.isLoggedIn) return

        // Tampilkan data sesi lokal seketika tanpa menunggu jaringan
        _uiState.update { state ->
            state.copy(
                fullName = repository.cachedUserName?.takeIf { it.isNotBlank() } ?: state.fullName,
                email = repository.cachedUserEmail?.takeIf { it.isNotBlank() } ?: state.email,
                avatarUrl = repository.cachedUserAvatarUrl ?: state.avatarUrl,
            )
        }

        viewModelScope.launch {
            val meDeferred = async { repository.getMe() }
            val profileDeferred = async { repository.getGardenProfile() }
            val savedDeferred = async { repository.getSavedDesigns() }
            val plantsDeferred = async { repository.getSelectedPlantIds() }
            val quotaDeferred = async { repository.refreshQuota() }

            val me = meDeferred.await().getOrNull()
            val gardenProfile = profileDeferred.await().getOrNull()
            val savedDesigns = savedDeferred.await().getOrNull()
            val selectedPlants = plantsDeferred.await().getOrNull()
            val quota = quotaDeferred.await().getOrNull()

            _uiState.update { state ->
                state.copy(
                    fullName = me?.name ?: state.fullName,
                    email = me?.email ?: state.email,
                    avatarUrl = me?.avatarUrl ?: state.avatarUrl,
                    savedDesignsCount = savedDesigns?.size ?: state.savedDesignsCount,
                    myPlantsCount = selectedPlants?.size ?: state.myPlantsCount,
                    aiTokensLeft = quota?.quotaRemaining ?: state.aiTokensLeft,
                    profileTags = gardenProfile?.toDisplayTags() ?: state.profileTags,
                )
            }
        }
    }

    fun onToggleCareReminders() {
        _uiState.update { it.copy(careRemindersEnabled = !it.careRemindersEnabled) }
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logout()
            onSignedOut()
        }
    }

    private fun GardenProfileDto.toDisplayTags(): List<String> = buildList {
        when (location) {
            "indoor" -> add("Dalam Ruangan")
            "outdoor" -> add("Luar Ruangan")
        }
        when (this@toDisplayTags.size) {
            "small" -> add("Kecil")
            "medium" -> add("Sedang")
            "large" -> add("Besar")
            "custom" -> customSizeText?.takeIf { it.isNotBlank() }?.let(::add)
        }
        when (sunlight) {
            "full_sun" -> add("Matahari Penuh")
            "partial_shade" -> add("Teduh Sebagian")
            "full_shade" -> add("Teduh Penuh")
        }
        when (atmosphere) {
            "tropical" -> add("Tropis")
            "minimalist" -> add("Minimalis")
            "elegant" -> add("Elegan")
            "natural" -> add("Alami")
        }
        when (maintenance) {
            "low" -> add("Perawatan Rendah")
            "medium" -> add("Perawatan Sedang")
            "high" -> add("Perawatan Tinggi")
        }
    }
}
