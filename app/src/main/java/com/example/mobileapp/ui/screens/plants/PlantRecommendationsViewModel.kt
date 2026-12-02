package com.example.mobileapp.ui.screens.plants

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.mobileapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class PlantCategory(@StringRes val labelRes: Int, val displayCount: Int) {
    ALL(R.string.plants_filter_all, 16),
    TREES(R.string.plants_filter_trees, 4),
    SHRUBS(R.string.plants_filter_shrubs, 6),
    GROUNDCOVER(R.string.plants_filter_groundcover, 6),
}

data class CuratedPlantUi(
    val id: String,
    val matchPercent: Int,
    val name: String,
    val description: String,
    val category: PlantCategory,
    val lightLabel: String,
    val waterLabel: String,
    val careLabel: String,
    @DrawableRes val imageRes: Int,
    val isAdded: Boolean = false,
)

data class PlantRecommendationsUiState(
    val selectedCategory: PlantCategory = PlantCategory.ALL,
    val plants: List<CuratedPlantUi> = defaultCuratedPlants(),
) {
    val visiblePlants: List<CuratedPlantUi>
        get() = if (selectedCategory == PlantCategory.ALL) {
            plants
        } else {
            plants.filter { it.category == selectedCategory }
        }
}

private fun defaultCuratedPlants(): List<CuratedPlantUi> = listOf(
    CuratedPlantUi(
        id = "japanese_maple",
        matchPercent = 98,
        name = "Japanese Maple",
        description = "Thrives in dappled morning sun & sheltered…",
        category = PlantCategory.TREES,
        lightLabel = "Part Shade",
        waterLabel = "Moderate",
        careLabel = "Easy",
        imageRes = R.drawable.design_plant_maple,
    ),
    CuratedPlantUi(
        id = "white_hydrangea",
        matchPercent = 95,
        name = "White Hydrangea",
        description = "Adds luminous summer blooms along north-…",
        category = PlantCategory.SHRUBS,
        lightLabel = "Morning Sun",
        waterLabel = "Regular",
        careLabel = "Medium",
        imageRes = R.drawable.design_plant_hydrangea,
    ),
    CuratedPlantUi(
        id = "autumn_fern",
        matchPercent = 92,
        name = "Autumn Fern",
        description = "Evergreen groundcover with warm copper-tinted…",
        category = PlantCategory.GROUNDCOVER,
        lightLabel = "Full Shade",
        waterLabel = "Moist",
        careLabel = "Easy",
        imageRes = R.drawable.design_plant_fern,
    ),
)

@HiltViewModel
class PlantRecommendationsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(PlantRecommendationsUiState())
    val uiState: StateFlow<PlantRecommendationsUiState> = _uiState.asStateFlow()

    fun onCategorySelect(category: PlantCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onToggleAddPlant(plantId: String) {
        // TODO: sync selected plants with backend garden palette
        _uiState.update { state ->
            state.copy(
                plants = state.plants.map { plant ->
                    if (plant.id == plantId) plant.copy(isAdded = !plant.isAdded) else plant
                },
            )
        }
    }
}
