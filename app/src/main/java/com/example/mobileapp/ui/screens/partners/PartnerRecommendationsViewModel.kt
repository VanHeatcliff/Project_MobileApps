package com.example.mobileapp.ui.screens.partners

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
import com.example.mobileapp.data.remote.dto.SupplierProfileSummaryDto
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PartnerTab { CONTRACTORS, SUPPLIERS }

data class ContractorPartnerUi(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val rating: String,
    val reviewCount: Int,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val isRecommended: Boolean = false,
)

data class SupplierPartnerUi(
    val id: String,
    val name: String,
    val stockBadge: String,
    val rating: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val isRecommended: Boolean = false,
)

sealed interface SupplierProfilePopupState {
    data object Loading : SupplierProfilePopupState
    data class Loaded(val summary: SupplierProfileSummaryDto) : SupplierProfilePopupState
    data class Error(val message: String) : SupplierProfilePopupState
}

data class PartnerRecommendationsUiState(
    val selectedTab: PartnerTab = PartnerTab.CONTRACTORS,
    val contractors: List<ContractorPartnerUi> = emptyList(),
    val suppliers: List<SupplierPartnerUi> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val supplierProfilePopup: SupplierProfilePopupState? = null,
    val showContractorDevDialog: Boolean = false,
) {
    val totalPartners: Int get() = contractors.size + suppliers.size
    val showSkeleton: Boolean get() = isLoading && contractors.isEmpty() && suppliers.isEmpty()
}

/** Data contoh KHUSUS untuk @Preview Android Studio. */
internal fun previewContractors(): List<ContractorPartnerUi> = listOf(
    ContractorPartnerUi(
        id = "verdant",
        name = "Studio Lanskap Verdant",
        location = "Jakarta Selatan",
        description = "Penanaman lokal, jalan setapak batu alam, dan taman halaman yang tenang.",
        rating = "4.9",
        reviewCount = 48,
        imageRes = R.drawable.partner_verdant,
    ),
    ContractorPartnerUi(
        id = "cedar_stone",
        name = "Desain Cedar & Batu",
        location = "Bandung",
        description = "Taman hujan, dek kayu ramah lingkungan, dan sistem drainase alami.",
        rating = "4.8",
        reviewCount = 34,
        imageRes = R.drawable.partner_cedar,
    ),
)

internal fun previewSuppliers(): List<SupplierPartnerUi> = listOf(
    SupplierPartnerUi(
        id = "moss_meadow",
        name = "Nursery Lumut & Padang",
        stockBadge = "140+ spesies tersedia",
        rating = "4.9",
        subtitle = "Bogor • Pakis hutan, lumut & tanaman teduh",
        imageRes = R.drawable.partner_moss_meadow,
    ),
    SupplierPartnerUi(
        id = "willamette_flora",
        name = "Flora Lokal Nusantara",
        stockBadge = "85+ tanaman lokal",
        rating = "4.7",
        subtitle = "Depok • Tanaman ramah penyerbuk & tahan panas",
        imageRes = R.drawable.partner_willamette,
    ),
)

@HiltViewModel
class PartnerRecommendationsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<PartnerRecommendationsUiState> = _uiState.asStateFlow()

    init {
        if (repository.isLoggedIn) {
            refresh()
        }
    }

    private fun initialState(): PartnerRecommendationsUiState {
        val cached = repository.partnerRecommendations.value
        return cached?.toUiState() ?: PartnerRecommendationsUiState(isLoading = repository.isLoggedIn)
    }

    fun onTabSelect(tab: PartnerTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onViewContractorProfile() {
        _uiState.update { it.copy(showContractorDevDialog = true) }
    }

    fun onDismissContractorDevDialog() {
        _uiState.update { it.copy(showContractorDevDialog = false) }
    }

    fun onViewSupplierProfile(supplierId: String) {
        _uiState.update { it.copy(supplierProfilePopup = SupplierProfilePopupState.Loading) }
        viewModelScope.launch {
            repository.getSupplierSummary(supplierId)
                .onSuccess { dto ->
                    val resolved = dto.copy(imageUrl = resolveBackendImageUrl(dto.imageUrl))
                    _uiState.update { it.copy(supplierProfilePopup = SupplierProfilePopupState.Loaded(resolved)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            supplierProfilePopup = SupplierProfilePopupState.Error(
                                err.message ?: "Gagal memuat profil penyedia tanaman.",
                            ),
                        )
                    }
                }
        }
    }

    fun onDismissSupplierProfile() {
        _uiState.update { it.copy(supplierProfilePopup = null) }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getPartnerRecommendations().onSuccess { dto ->
                _uiState.update { current ->
                    dto.toUiState(selectedTab = current.selectedTab)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Gagal memuat daftar mitra.")
                }
            }
        }
    }

    private fun com.example.mobileapp.data.remote.dto.PartnerRecommendationsDto.toUiState(
        selectedTab: PartnerTab = PartnerTab.CONTRACTORS,
    ): PartnerRecommendationsUiState {
        return PartnerRecommendationsUiState(
            selectedTab = selectedTab,
            contractors = contractors.mapIndexed { i, c ->
                ContractorPartnerUi(
                    id = c.id,
                    name = c.name,
                    location = c.location,
                    description = c.description,
                    rating = c.rating,
                    reviewCount = c.reviewCount,
                    imageRes = null,
                    imageUrl = resolveBackendImageUrl(c.imageUrl),
                    isRecommended = i < 10,
                )
            },
            suppliers = suppliers.mapIndexed { i, s ->
                SupplierPartnerUi(
                    id = s.id,
                    name = s.name,
                    stockBadge = s.stockBadge,
                    rating = s.rating,
                    subtitle = s.subtitle,
                    imageRes = null,
                    imageUrl = resolveBackendImageUrl(s.imageUrl),
                    isRecommended = i < 10,
                )
            },
            isLoading = false,
        )
    }

    fun onContactPartner(partnerId: String, onOpenUrl: (String) -> Unit) {
        if (!repository.isLoggedIn) return
        val type = if (_uiState.value.contractors.any { it.id == partnerId }) "contractor" else "nursery"
        viewModelScope.launch {
            repository.contactPartner(type, partnerId).onSuccess { res ->
                res.whatsappUrl?.let(onOpenUrl)
            }
        }
    }
}
