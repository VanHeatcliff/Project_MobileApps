package com.example.mobileapp.ui.screens.results

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import com.example.mobileapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class RecommendedPlantUi(
    val number: String,
    val name: String,
    val description: String,
    val lightLabel: String,
    val waterLabel: String,
    @DrawableRes val imageRes: Int,
)

data class GardenResultsUiState(
    val isSaved: Boolean = false,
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
class GardenResultsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(GardenResultsUiState())
    val uiState: StateFlow<GardenResultsUiState> = _uiState.asStateFlow()

    fun onToggleSave() {
        // TODO: persist saved design via backend API (POST /api/v1/gardens/{id}/save)
        _uiState.update { it.copy(isSaved = !it.isSaved) }
    }
}
