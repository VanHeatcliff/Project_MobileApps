package com.example.mobileapp.ui.screens.plants

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
import com.example.mobileapp.data.remote.dto.CuratedPlantDto
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.data.repository.RindawnRepository
import com.example.mobileapp.ui.components.PlantDetailPopupState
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
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val isAdded: Boolean = false,
)

data class PlantRecommendationsUiState(
    val selectedCategory: PlantCategory = PlantCategory.ALL,
    val profileSummary: String = "",
    val categoryCounts: Map<PlantCategory, Int> = emptyMap(),
    val plants: List<CuratedPlantUi> = emptyList(),
    val isLoading: Boolean = false,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val detailPopup: PlantDetailPopupState? = null,
) {
    /** Skeleton hanya tampil saat memuat pertama kali (belum ada data asli). */
    val showSkeleton: Boolean get() = isLoading && plants.isEmpty()

    val visiblePlants: List<CuratedPlantUi>
        get() = if (selectedCategory == PlantCategory.ALL) {
            plants
        } else {
            plants.filter { it.category == selectedCategory }
        }

    fun countFor(category: PlantCategory): Int = categoryCounts[category] ?: 0
}

/** Data contoh KHUSUS untuk @Preview Android Studio — tidak pernah dipakai saat runtime. */
internal fun previewCuratedPlants(): List<CuratedPlantUi> = listOf(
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
        // Tidak pernah memakai data dummy saat runtime: cache memori atau skeleton.
        val cached = repository.plantRecommendations.value
        return cached?.toUiState() ?: PlantRecommendationsUiState(isLoading = repository.isLoggedIn)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getPlantRecommendations("all").onSuccess { dto ->
                _uiState.update { state ->
                    dto.toUiState(selectedCategory = state.selectedCategory, isGenerating = state.isGenerating)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Gagal memuat rekomendasi tanaman.") }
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

    fun onPlantCardClick(plantId: String) {
        _uiState.update { it.copy(detailPopup = PlantDetailPopupState.Loading) }
        viewModelScope.launch {
            repository.getPlantFullDetail(plantId)
                .onSuccess { dto ->
                    val resolved = dto.copy(imageUrl = resolveBackendImageUrl(dto.imageUrl))
                    _uiState.update { it.copy(detailPopup = PlantDetailPopupState.Loaded(resolved)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            detailPopup = PlantDetailPopupState.Error(
                                err.message ?: "Gagal memuat detail tanaman.",
                            ),
                        )
                    }
                }
        }
    }

    fun onDismissDetailPopup() {
        _uiState.update { it.copy(detailPopup = null) }
    }

    fun onContactSeller(seller: PlantSellerDto, plantId: String, onOpenUrl: (String) -> Unit) {
        if (repository.isLoggedIn) {
            viewModelScope.launch {
                repository.contactPartner(
                    type = "nursery",
                    partnerId = seller.id,
                    plantId = plantId,
                    asalKlik = "detail_tanaman",
                ).onSuccess { res ->
                    (seller.productUrl?.takeIf { it.isNotBlank() } ?: res.whatsappUrl)?.let(onOpenUrl)
                }.onFailure {
                    seller.productUrl?.takeIf { it.isNotBlank() }?.let(onOpenUrl)
                }
            }
        } else {
            seller.productUrl?.takeIf { it.isNotBlank() }?.let(onOpenUrl)
        }
    }

    fun onToggleAddPlant(plantId: String) {
        val target = _uiState.value.plants.find { it.id == plantId } ?: return
        val nextAdded = !target.isAdded
        _uiState.update { state ->
            val updatedPopup = (state.detailPopup as? PlantDetailPopupState.Loaded)?.let { loaded ->
                if (loaded.detail.id == plantId) {
                    PlantDetailPopupState.Loaded(loaded.detail.copy(isAdded = nextAdded))
                } else {
                    loaded
                }
            } ?: state.detailPopup
            state.copy(
                plants = state.plants.map { plant ->
                    if (plant.id == plantId) plant.copy(isAdded = nextAdded) else plant
                },
                detailPopup = updatedPopup,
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
        return CuratedPlantUi(
            id = id,
            matchPercent = matchPercent,
            name = name,
            description = description,
            category = cat,
            lightLabel = lightLabel,
            waterLabel = waterLabel,
            careLabel = careLabel,
            imageRes = null,
            imageUrl = resolveBackendImageUrl(imageUrl),
            isAdded = isAdded,
        )
    }
}
