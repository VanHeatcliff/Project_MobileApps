package com.example.mobileapp.ui.screens.results

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.data.remote.dto.GardenDesignDto
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecommendedPlantUi(
    val number: String,
    val name: String,
    val description: String,
    val lightLabel: String,
    val waterLabel: String,
    @DrawableRes val imageRes: Int,
    val imageUrl: String? = null,
)

data class GardenResultsUiState(
    val designId: String? = null,
    val isSaved: Boolean = false,
    val heroImageUrl: String? = null,
    val title: String = "Serene Courtyard\nSanctuary",
    val subtitle: String = "A tranquil, layered shade garden designed for quiet morning coffee and effortless seasonal beauty.",
    val styleTag: String = "Japanese Zen",
    val lightTag: String = "Part Shade",
    val maintenanceTag: String = "Low Maintenance",
    val plants: List<RecommendedPlantUi> = defaultSamplePlants(),
)

private fun defaultSamplePlants(): List<RecommendedPlantUi> = listOf(
    RecommendedPlantUi(
        number = "01",
        name = "Japanese Maple",
        description = "Sculptural focal tree with airy, dappled canopy.",
        lightLabel = "Part Shade",
        waterLabel = "Moderate",
        imageRes = R.drawable.design_plant_maple,
    ),
    RecommendedPlantUi(
        number = "02",
        name = "White Hydrangea",
        description = "Soft, cloud-like summer blooms for bright corners.",
        lightLabel = "Morning Sun",
        waterLabel = "Regular",
        imageRes = R.drawable.design_plant_hydrangea,
    ),
    RecommendedPlantUi(
        number = "03",
        name = "Autumn Fern",
        description = "Evergreen groundcover with warm copper new fronds.",
        lightLabel = "Full Shade",
        waterLabel = "Low–Mod",
        imageRes = R.drawable.design_plant_fern,
    ),
)

@HiltViewModel
class GardenResultsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GardenResultsUiState())
    val uiState: StateFlow<GardenResultsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.activeDesign.collect { design ->
                if (design != null) _uiState.value = design.toUiState()
            }
        }
        if (repository.isLoggedIn && repository.activeDesign.value == null) {
            viewModelScope.launch { repository.loadLatestDesign() }
        }
    }

    fun onToggleSave() {
        val current = _uiState.value
        val nextSaved = !current.isSaved
        _uiState.update { it.copy(isSaved = nextSaved) }
        val designId = current.designId ?: return
        if (repository.isLoggedIn) {
            viewModelScope.launch {
                repository.toggleSaveDesign(designId, nextSaved).onFailure {
                    _uiState.update { it.copy(isSaved = !nextSaved) }
                }
            }
        }
    }

    private fun GardenDesignDto.toUiState(): GardenResultsUiState {
        val fallbacks = listOf(R.drawable.design_plant_maple, R.drawable.design_plant_hydrangea, R.drawable.design_plant_fern)
        return GardenResultsUiState(
            designId = designId,
            isSaved = isSaved,
            heroImageUrl = heroImageUrl,
            title = title,
            subtitle = subtitle,
            styleTag = tags.style,
            lightTag = tags.light,
            maintenanceTag = tags.maintenance,
            plants = plants.mapIndexed { idx, p ->
                RecommendedPlantUi(
                    number = p.order,
                    name = p.name,
                    description = p.description,
                    lightLabel = p.lightLabel,
                    waterLabel = p.waterLabel,
                    imageRes = fallbacks[idx % fallbacks.size],
                    imageUrl = p.imageUrl,
                )
            },
        )
    }
}
