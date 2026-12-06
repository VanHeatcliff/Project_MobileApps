package com.example.mobileapp.ui.screens.results

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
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

data class SavedDesignSummaryUi(
    val designId: String,
    val title: String,
    val styleTag: String,
    val heroImageUrl: String?,
)

data class GardenResultsUiState(
    val designId: String? = null,
    val isSaved: Boolean = false,
    val heroImageUrl: String? = null,
    val imageStatus: String = "pending",
    val isLoading: Boolean = false,
    val title: String = "Taman Halaman\nTenang & Asri",
    val subtitle: String = "Taman teduh berlapis yang tenang, dirancang untuk kopi pagi santai dan keindahan alami sepanjang musim.",
    val styleTag: String = "Zen Jepang",
    val lightTag: String = "Teduh Sebagian",
    val maintenanceTag: String = "Perawatan Rendah",
    val plants: List<RecommendedPlantUi> = defaultSamplePlants(),
    val savedHistory: List<SavedDesignSummaryUi> = emptyList(),
)

private fun defaultSamplePlants(): List<RecommendedPlantUi> = listOf(
    RecommendedPlantUi(
        number = "01",
        name = "Maple Jepang",
        description = "Pohon fokus berdaun anggun dengan kanopi teduh.",
        lightLabel = "Teduh Sebagian",
        waterLabel = "Sedang",
        imageRes = R.drawable.design_plant_maple,
    ),
    RecommendedPlantUi(
        number = "02",
        name = "Hydrangea Putih",
        description = "Bunga mekar lembut untuk sudut taman yang terang.",
        lightLabel = "Sinar Pagi",
        waterLabel = "Rutin",
        imageRes = R.drawable.design_plant_hydrangea,
    ),
    RecommendedPlantUi(
        number = "03",
        name = "Pakis Musim Gugur",
        description = "Tanaman penutup tanah hijau sepanjang tahun.",
        lightLabel = "Teduh Penuh",
        waterLabel = "Rendah–Sedang",
        imageRes = R.drawable.design_plant_fern,
    ),
)

@HiltViewModel
class GardenResultsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<GardenResultsUiState> = _uiState.asStateFlow()

    private var savedDesignsCache: List<GardenDesignDto> = emptyList()

    private fun initialState(): GardenResultsUiState {
        if (!repository.isLoggedIn) return GardenResultsUiState()
        val cached = repository.activeDesign.value
        return if (cached != null) {
            cached.toUiState(savedHistory = emptyList())
        } else {
            GardenResultsUiState(
                title = "",
                subtitle = "",
                styleTag = "",
                lightTag = "",
                maintenanceTag = "",
                plants = emptyList(),
                isLoading = true,
            )
        }
    }

    init {
        viewModelScope.launch {
            repository.activeDesign.collect { design ->
                if (design != null) {
                    _uiState.update { current ->
                        design.toUiState(savedHistory = current.savedHistory)
                    }
                }
            }
        }
        refresh()
    }

    fun refresh() {
        if (!repository.isLoggedIn) return
        viewModelScope.launch {
            if (repository.activeDesign.value == null) {
                _uiState.update { it.copy(isLoading = true) }
                repository.loadLatestDesign()
                _uiState.update { it.copy(isLoading = false) }
            }
            repository.getSavedDesigns().onSuccess { list ->
                savedDesignsCache = list
                _uiState.update { current ->
                    current.copy(
                        savedHistory = list.map { dto ->
                            SavedDesignSummaryUi(
                                designId = dto.designId,
                                title = dto.title,
                                styleTag = dto.tags.style,
                                heroImageUrl = resolveBackendImageUrl(dto.heroImageUrl),
                            )
                        },
                    )
                }
            }
        }
    }

    fun onSelectHistoryDesign(designId: String) {
        val target = savedDesignsCache.find { it.designId == designId } ?: return
        _uiState.update { current -> target.toUiState(savedHistory = current.savedHistory) }
    }

    fun onToggleSave() {
        val current = _uiState.value
        val nextSaved = !current.isSaved
        _uiState.update { it.copy(isSaved = nextSaved) }
        val designId = current.designId ?: return
        if (repository.isLoggedIn) {
            viewModelScope.launch {
                repository.toggleSaveDesign(designId, nextSaved)
                    .onSuccess { refresh() }
                    .onFailure {
                        _uiState.update { it.copy(isSaved = !nextSaved) }
                    }
            }
        }
    }

    private fun GardenDesignDto.toUiState(
        savedHistory: List<SavedDesignSummaryUi>,
    ): GardenResultsUiState {
        val fallbacks = listOf(
            R.drawable.design_plant_maple,
            R.drawable.design_plant_hydrangea,
            R.drawable.design_plant_fern,
        )
        return GardenResultsUiState(
            designId = designId,
            isSaved = isSaved,
            heroImageUrl = resolveBackendImageUrl(heroImageUrl),
            imageStatus = imageStatus,
            isLoading = false,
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
                    imageUrl = resolveBackendImageUrl(p.imageUrl),
                )
            },
            savedHistory = savedHistory,
        )
    }
}
