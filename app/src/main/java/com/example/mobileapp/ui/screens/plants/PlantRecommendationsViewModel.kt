package com.example.mobileapp.ui.screens.plants

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.data.remote.dto.CuratedPlantDto
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PlantCategory(@StringRes val labelRes: Int, val displayCount: Int, val apiValue: String) {
    ALL(R.string.plants_filter_all, 16, "all"),
    TREES(R.string.plants_filter_trees, 4, "trees"),
    SHRUBS(R.string.plants_filter_shrubs, 6, "shrubs"),
    GROUNDCOVER(R.string.plants_filter_groundcover, 6, "groundcover"),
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
    val imageUrl: String? = null,
    val isAdded: Boolean = false,
)

data class PlantRecommendationsUiState(
    val selectedCategory: PlantCategory = PlantCategory.ALL,
    val profileSummary: String = "",
    val plants: List<CuratedPlantUi> = defaultCuratedPlants(),
    val isGenerating: Boolean = false,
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
class PlantRecommendationsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlantRecommendationsUiState())
    val uiState: StateFlow<PlantRecommendationsUiState> = _uiState.asStateFlow()

    init {
        if (repository.isLoggedIn) {
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            repository.getPlantRecommendations("all").onSuccess { dto ->
                _uiState.update { state ->
                    state.copy(
                        profileSummary = dto.profileSummary,
                        plants = dto.plants.map { it.toUi() },
                    )
                }
            }
        }
    }

    fun onCategorySelect(category: PlantCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onToggleAddPlant(plantId: String) {
        val target = _uiState.value.plants.find { it.id == plantId } ?: return
        val nextAdded = !target.isAdded
        _uiState.update { state ->
            state.copy(
                plants = state.plants.map { plant ->
                    if (plant.id == plantId) plant.copy(isAdded = nextAdded) else plant
                },
            )
        }
        if (repository.isLoggedIn) {
            viewModelScope.launch { repository.toggleSelectedPlant(plantId, nextAdded) }
        }
    }

    fun onGenerateWithSelected(onGenerated: () -> Unit) {
        val selectedIds = _uiState.value.plants.filter { it.isAdded }.map { it.id }
        if (!repository.isLoggedIn || selectedIds.isEmpty()) {
            onGenerated()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            repository.generateGarden(description = null, mood = null, selectedPlantIds = selectedIds)
                .onSuccess {
                    _uiState.update { it.copy(isGenerating = false) }
                    onGenerated()
                }
                .onFailure {
                    _uiState.update { it.copy(isGenerating = false) }
                    onGenerated()
                }
        }
    }

    private fun CuratedPlantDto.toUi(): CuratedPlantUi {
        val cat = when (category.lowercase()) {
            "trees" -> PlantCategory.TREES
            "shrubs" -> PlantCategory.SHRUBS
            else -> PlantCategory.GROUNDCOVER
        }
        val fallbackRes = when (cat) {
            PlantCategory.TREES -> R.drawable.design_plant_maple
            PlantCategory.SHRUBS -> R.drawable.design_plant_hydrangea
            else -> R.drawable.design_plant_fern
        }
        return CuratedPlantUi(
            id = id,
            matchPercent = matchPercent,
            name = name,
            description = description,
            category = cat,
            lightLabel = lightLabel,
            waterLabel = waterLabel,
            careLabel = careLabel,
            imageRes = fallbackRes,
            imageUrl = imageUrl,
            isAdded = isAdded,
        )
    }
}
