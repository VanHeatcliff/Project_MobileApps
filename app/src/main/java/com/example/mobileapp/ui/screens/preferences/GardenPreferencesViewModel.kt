package com.example.mobileapp.ui.screens.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.data.remote.dto.GardenProfileDto
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class GardenLocation(val apiValue: String) {
    INDOOR("indoor"),
    OUTDOOR("outdoor"),
}

enum class GardenSize(val apiValue: String) {
    SMALL("small"),
    MEDIUM("medium"),
    LARGE("large"),
    CUSTOM("custom"),
}

enum class SunlightLevel(val apiValue: String) {
    FULL_SUN("full_sun"),
    PARTIAL_SHADE("partial_shade"),
    FULL_SHADE("full_shade"),
}

enum class GardenAtmosphere(val apiValue: String) {
    TROPICAL("tropical"),
    MINIMALIST("minimalist"),
    ELEGANT("elegant"),
    NATURAL("natural"),
}

enum class MaintenanceLevel(val apiValue: String) {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high"),
}

data class GardenPreferencesUiState(
    val location: GardenLocation? = GardenLocation.INDOOR,
    val size: GardenSize? = GardenSize.MEDIUM,
    val customSizeText: String = "",
    val sunlight: SunlightLevel? = SunlightLevel.FULL_SUN,
    val atmosphere: GardenAtmosphere? = GardenAtmosphere.MINIMALIST,
    val maintenance: MaintenanceLevel? = MaintenanceLevel.LOW,
    val isSaving: Boolean = false,
)

@HiltViewModel
class GardenPreferencesViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GardenPreferencesUiState())
    val uiState: StateFlow<GardenPreferencesUiState> = _uiState.asStateFlow()

    fun onLocationClick(value: GardenLocation) = _uiState.update {
        it.copy(location = if (it.location == value) null else value)
    }

    fun onSizeClick(value: GardenSize) = _uiState.update {
        it.copy(size = if (it.size == value) null else value)
    }

    fun onCustomSizeChange(text: String) = _uiState.update {
        it.copy(customSizeText = text.take(60))
    }

    fun onSunlightClick(value: SunlightLevel) = _uiState.update {
        it.copy(sunlight = if (it.sunlight == value) null else value)
    }

    fun onAtmosphereClick(value: GardenAtmosphere) = _uiState.update {
        it.copy(atmosphere = if (it.atmosphere == value) null else value)
    }

    fun onMaintenanceClick(value: MaintenanceLevel) = _uiState.update {
        it.copy(maintenance = if (it.maintenance == value) null else value)
    }

    fun savePreferences(onDone: () -> Unit = {}) {
        val state = _uiState.value
        val dto = GardenProfileDto(
            location = state.location?.apiValue,
            size = state.size?.apiValue,
            customSizeText = if (state.size == GardenSize.CUSTOM) state.customSizeText.ifBlank { null } else null,
            sunlight = state.sunlight?.apiValue,
            atmosphere = state.atmosphere?.apiValue,
            maintenance = state.maintenance?.apiValue,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            if (repository.isLoggedIn) {
                repository.saveGardenProfile(dto)
            }
            _uiState.update { it.copy(isSaving = false) }
            onDone()
        }
    }
}
