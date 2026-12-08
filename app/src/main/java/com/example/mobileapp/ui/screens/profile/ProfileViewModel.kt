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
    val fullName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    val savedDesignsCount: Int = 0,
    val myPlantsCount: Int = 0,
    val aiTokensLeft: Int? = null,
    val isPro: Boolean = false,
    val profileTags: List<String> = emptyList(),
    val careRemindersEnabled: Boolean = true,
    val isLoading: Boolean = false,
) {
    val showSkeleton: Boolean get() = isLoading && fullName.isBlank()
    val showStatsSkeleton: Boolean get() = isLoading && aiTokensLeft == null
}

/** Data contoh KHUSUS untuk @Preview Android Studio. */
internal fun previewProfileState(): ProfileUiState = ProfileUiState(
    fullName = "Pengguna Rindawn",
    email = "pengguna@rindawn.app",
    savedDesignsCount = 4,
    myPlantsCount = 9,
    aiTokensLeft = 3,
    profileTags = listOf("Dalam Ruangan", "Sedang", "Matahari Penuh", "Minimalis"),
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
                fullName = repository.cachedUserName.orEmpty(),
                email = repository.cachedUserEmail.orEmpty(),
                avatarUrl = repository.cachedUserAvatarUrl,
                aiTokensLeft = repository.quota.value?.quotaRemaining,
                isLoading = true,
            )
        } else {
            ProfileUiState()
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
            _uiState.update { it.copy(isLoading = true) }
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
                val pro = quota?.tier?.let { it.equals("paid", ignoreCase = true) || it.equals("pro", ignoreCase = true) }
                    ?: state.isPro
                state.copy(
                    fullName = me?.name ?: state.fullName,
                    email = me?.email ?: state.email,
                    avatarUrl = me?.avatarUrl ?: state.avatarUrl,
                    savedDesignsCount = savedDesigns?.size ?: state.savedDesignsCount,
                    myPlantsCount = selectedPlants?.size ?: state.myPlantsCount,
                    aiTokensLeft = quota?.quotaRemaining ?: state.aiTokensLeft,
                    isPro = pro,
                    profileTags = gardenProfile?.toDisplayTags() ?: state.profileTags,
                    isLoading = false,
                )
            }
        }
    }

    fun onUpgradeToPro() {
        viewModelScope.launch {
            if (repository.isLoggedIn) {
                repository.simulateUpgradeToPro()
                    .onSuccess { q -> _uiState.update { it.copy(isPro = true, aiTokensLeft = q.quotaRemaining) } }
                    .onFailure { _uiState.update { it.copy(isPro = true, aiTokensLeft = 15) } }
            } else {
                _uiState.update { it.copy(isPro = true, aiTokensLeft = 15) }
            }
        }
    }

    fun onDowngradeToFree() {
        viewModelScope.launch {
            if (repository.isLoggedIn) {
                repository.simulateDowngradeToFree()
                    .onSuccess { q -> _uiState.update { it.copy(isPro = false, aiTokensLeft = q.quotaRemaining) } }
                    .onFailure { _uiState.update { it.copy(isPro = false, aiTokensLeft = 3) } }
            } else {
                _uiState.update { it.copy(isPro = false, aiTokensLeft = 3) }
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
