package com.example.mobileapp.ui.screens.results

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
import com.example.mobileapp.data.remote.dto.GardenDesignDto
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.data.repository.RindawnRepository
import com.example.mobileapp.ui.components.PlantDetailPopupState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

data class RecommendedPlantUi(
    val id: String,
    val number: String,
    val name: String,
    val description: String,
    val lightLabel: String,
    val waterLabel: String,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
)

data class SavedDesignSummaryUi(
    val designId: String,
    val title: String,
    val styleTag: String,
    val heroImageUrl: String?,
)

data class PlantDetailModalUi(
    val plantId: String,
    val name: String,
    val localName: String? = null,
    val scientificName: String? = null,
    val description: String,
    val lightLabel: String,
    val waterLabel: String,
    val careLabel: String = "Sedang",
    val priceRangeText: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val isLoading: Boolean = false,
)

data class PlantSellersModalUi(
    val plantId: String,
    val plantName: String,
    val sellers: List<PlantSellerDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class GardenResultsUiState(
    val designId: String? = null,
    val isSaved: Boolean = false,
    val heroImageUrl: String? = null,
    val imageStatus: String = "pending",
    val isLoading: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val styleTag: String = "",
    val lightTag: String = "",
    val maintenanceTag: String = "",
    val plants: List<RecommendedPlantUi> = emptyList(),
    val savedHistory: List<SavedDesignSummaryUi> = emptyList(),
    val plantDetailPopup: PlantDetailPopupState? = null,
    val plantSellersModal: PlantSellersModalUi? = null,
) {
    /** Skeleton saat desain asli belum masuk dari Back End. */
    val showSkeleton: Boolean get() = isLoading && designId == null
    val isEmpty: Boolean get() = !isLoading && designId == null && title.isBlank()
}

/** Data contoh KHUSUS untuk @Preview Android Studio. */
internal fun previewGardenResultsState(): GardenResultsUiState = GardenResultsUiState(
    title = "Taman Halaman\nTenang & Asri",
    subtitle = "Taman teduh berlapis yang tenang, dirancang untuk kopi pagi santai dan keindahan alami sepanjang musim.",
    styleTag = "Zen Jepang",
    lightTag = "Teduh Sebagian",
    maintenanceTag = "Perawatan Rendah",
    plants = previewSamplePlants(),
)

private fun previewSamplePlants(): List<RecommendedPlantUi> = listOf(
    RecommendedPlantUi(
        id = "japanese_maple",
        number = "01",
        name = "Maple Jepang",
        description = "Pohon fokus berdaun anggun dengan kanopi teduh.",
        lightLabel = "Teduh Sebagian",
        waterLabel = "Sedang",
        imageRes = R.drawable.design_plant_maple,
    ),
    RecommendedPlantUi(
        id = "white_hydrangea",
        number = "02",
        name = "Hydrangea Putih",
        description = "Bunga mekar lembut untuk sudut taman yang terang.",
        lightLabel = "Sinar Pagi",
        waterLabel = "Rutin",
        imageRes = R.drawable.design_plant_hydrangea,
    ),
    RecommendedPlantUi(
        id = "autumn_fern",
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
        val cached = repository.activeDesign.value
        return cached?.toUiState(savedHistory = emptyList())
            ?: GardenResultsUiState(isLoading = repository.isLoggedIn)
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

    fun onOpenPlantDetail(plant: RecommendedPlantUi) {
        _uiState.update { it.copy(plantDetailPopup = PlantDetailPopupState.Loading) }
        if (!repository.isLoggedIn) {
            _uiState.update {
                it.copy(plantDetailPopup = PlantDetailPopupState.Error("Silakan login untuk melihat detail tanaman."))
            }
            return
        }
        viewModelScope.launch {
            repository.getPlantFullDetail(plant.id)
                .onSuccess { dto ->
                    val resolved = dto.copy(imageUrl = resolveBackendImageUrl(dto.imageUrl))
                    _uiState.update { it.copy(plantDetailPopup = PlantDetailPopupState.Loaded(resolved)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            plantDetailPopup = PlantDetailPopupState.Error(
                                err.message ?: "Gagal memuat detail tanaman.",
                            ),
                        )
                    }
                }
        }
    }

    fun onDismissPlantDetail() {
        _uiState.update { it.copy(plantDetailPopup = null) }
    }

    fun onToggleAddPlant(plantId: String) {
        val currentLoaded = _uiState.value.plantDetailPopup as? PlantDetailPopupState.Loaded ?: return
        if (currentLoaded.detail.id != plantId) return
        val nextAdded = !currentLoaded.detail.isAdded
        _uiState.update {
            it.copy(plantDetailPopup = PlantDetailPopupState.Loaded(currentLoaded.detail.copy(isAdded = nextAdded)))
        }
        if (repository.isLoggedIn) {
            viewModelScope.launch { repository.toggleSelectedPlant(plantId, nextAdded) }
        }
    }

    fun onContactSellerFromDetail(seller: PlantSellerDto, plantId: String, onOpenUrl: (String) -> Unit) {
        if (repository.isLoggedIn) {
            viewModelScope.launch {
                repository.contactPartner(
                    type = "nursery",
                    partnerId = seller.id,
                    plantId = plantId,
                    asalKlik = "hasil_desain",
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

    fun onCheckPartners(plant: RecommendedPlantUi) {
        _uiState.update {
            it.copy(
                plantSellersModal = PlantSellersModalUi(
                    plantId = plant.id,
                    plantName = plant.name,
                    isLoading = repository.isLoggedIn,
                ),
            )
        }
        if (!repository.isLoggedIn) return
        viewModelScope.launch {
            repository.getPlantSellers(plant.id).onSuccess { sellers ->
                _uiState.update { state ->
                    val current = state.plantSellersModal ?: return@update state
                    if (current.plantId != plant.id) return@update state
                    state.copy(
                        plantSellersModal = current.copy(
                            sellers = sellers,
                            isLoading = false,
                            errorMessage = null,
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val current = state.plantSellersModal ?: return@update state
                    state.copy(
                        plantSellersModal = current.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Gagal memuat daftar mitra.",
                        ),
                    )
                }
            }
        }
    }

    fun onDismissSellers() {
        _uiState.update { it.copy(plantSellersModal = null) }
    }

    fun onContactSeller(sellerId: String, onOpenUrl: (String) -> Unit) {
        if (!repository.isLoggedIn) return
        viewModelScope.launch {
            repository.contactPartner("nursery", sellerId).onSuccess { res ->
                res.whatsappUrl?.let(onOpenUrl)
            }
        }
    }

    private fun formatPriceRange(minIdr: Int?, maxIdr: Int?): String? {
        if (minIdr == null && maxIdr == null) return null
        val fmt = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return when {
            minIdr != null && maxIdr != null && minIdr != maxIdr -> "Rp ${fmt.format(minIdr)} – Rp ${fmt.format(maxIdr)}"
            minIdr != null -> "Mulai Rp ${fmt.format(minIdr)}"
            maxIdr != null -> "Hingga Rp ${fmt.format(maxIdr)}"
            else -> null
        }
    }

    private fun GardenDesignDto.toUiState(
        savedHistory: List<SavedDesignSummaryUi>,
    ): GardenResultsUiState {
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
                    id = p.id,
                    number = p.order,
                    name = p.name,
                    description = p.description,
                    lightLabel = p.lightLabel,
                    waterLabel = p.waterLabel,
                    imageRes = null,
                    imageUrl = resolveBackendImageUrl(p.imageUrl),
                )
            },
            savedHistory = savedHistory,
        )
    }
}
