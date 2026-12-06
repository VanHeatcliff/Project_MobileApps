package com.example.mobileapp.ui.screens.plants

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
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
    val categoryCounts: Map<PlantCategory, Int> = emptyMap(),
    val plants: List<CuratedPlantUi> = defaultCuratedPlants(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
) {
    val visiblePlants: List<CuratedPlantUi>
        get() = if (selectedCategory == PlantCategory.ALL) {
            plants
        } else {
            plants.filter { it.category == selectedCategory }
        }

    fun countFor(category: PlantCategory): Int = categoryCounts[category] ?: category.displayCount
}

private fun defaultCuratedPlants(): List<CuratedPlantUi> = listOf(
    CuratedPlantUi(
        id = "japanese_maple",
        matchPercent = 98,
        name = "Maple Jepang",
        description = "Tumbuh subur di cahaya pagi teduh & area terlindung…",
        category = PlantCategory.TREES,
        lightLabel = "Teduh Sebagian",
        waterLabel = "Sedang",
        careLabel = "Mudah",
        imageRes = R.drawable.design_plant_maple,
    ),
    CuratedPlantUi(
        id = "white_hydrangea",
        matchPercent = 95,
        name = "Hydrangea Putih",
        description = "Menghadirkan bunga cerah yang indah di sudut taman…",
        category = PlantCategory.SHRUBS,
        lightLabel = "Sinar Pagi",
        waterLabel = "Rutin",
        careLabel = "Sedang",
        imageRes = R.drawable.design_plant_hydrangea,
    ),
    CuratedPlantUi(
        id = "autumn_fern",
        matchPercent = 92,
        name = "Pakis Musim Gugur",
        description = "Penutup tanah hijau abadi dengan daun bernuansa hangat…",
        category = PlantCategory.GROUNDCOVER,
        lightLabel = "Teduh Penuh",
        waterLabel = "Lembap",
        careLabel = "Mudah",
        imageRes = R.drawable.design_plant_fern,
    ),
)

@HiltViewModel
class PlantRecommendationsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<PlantRecommendationsUiState> = _uiState.asStateFlow()

    init {
        if (repository.isLoggedIn) {
            refresh()
        }
    }

    private fun initialState(): PlantRecommendationsUiState {
        if (!repository.isLoggedIn) return PlantRecommendationsUiState()
        val cached = repository.plantRecommendations.value
        return if (cached != null) {
            cached.toUiState()
        } else {
            PlantRecommendationsUiState(
                profileSummary = "",
                categoryCounts = mapOf(
                    PlantCategory.ALL to 0,
                    PlantCategory.TREES to 0,
                    PlantCategory.SHRUBS to 0,
                    PlantCategory.GROUNDCOVER to 0,
                ),
                plants = emptyList(),
                isLoading = true,
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (_uiState.value.plants.isEmpty()) {
                _uiState.update { it.copy(isLoading = true) }
            }
            repository.getPlantRecommendations("all").onSuccess { dto ->
                _uiState.update { state ->
                    dto.toUiState(selectedCategory = state.selectedCategory, isGenerating = state.isGenerating)
                }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun com.example.mobileapp.data.remote.dto.PlantRecommendationsDto.toUiState(
        selectedCategory: PlantCategory = PlantCategory.ALL,
        isGenerating: Boolean = false,
    ): PlantRecommendationsUiState = PlantRecommendationsUiState(
        selectedCategory = selectedCategory,
        profileSummary = profileSummary,
        categoryCounts = mapOf(
            PlantCategory.ALL to counts.all,
            PlantCategory.TREES to counts.trees,
            PlantCategory.SHRUBS to counts.shrubs,
            PlantCategory.GROUNDCOVER to counts.groundcover,
        ),
        plants = plants.map { it.toUi() },
        isLoading = false,
        isGenerating = isGenerating,
    )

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
            imageUrl = resolveBackendImageUrl(imageUrl),
            isAdded = isAdded,
        )
    }
}
