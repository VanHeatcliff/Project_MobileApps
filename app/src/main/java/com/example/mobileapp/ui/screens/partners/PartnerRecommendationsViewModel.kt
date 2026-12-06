package com.example.mobileapp.ui.screens.partners

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.util.resolveBackendImageUrl
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContractorPartnerUi(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val rating: String,
    val reviewCount: Int,
    @DrawableRes val imageRes: Int,
    val imageUrl: String? = null,
)

data class SupplierPartnerUi(
    val id: String,
    val name: String,
    val stockBadge: String,
    val rating: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int,
    val imageUrl: String? = null,
)

data class PartnerRecommendationsUiState(
    val contractors: List<ContractorPartnerUi> = defaultContractors(),
    val suppliers: List<SupplierPartnerUi> = defaultSuppliers(),
    val isLoading: Boolean = false,
) {
    val totalPartners: Int get() = contractors.size + suppliers.size
}

private fun defaultContractors(): List<ContractorPartnerUi> = listOf(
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

private fun defaultSuppliers(): List<SupplierPartnerUi> = listOf(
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
        if (!repository.isLoggedIn) return PartnerRecommendationsUiState()
        val cached = repository.partnerRecommendations.value
        return if (cached != null) {
            cached.toUiState()
        } else {
            PartnerRecommendationsUiState(
                contractors = emptyList(),
                suppliers = emptyList(),
                isLoading = true,
            )
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (_uiState.value.contractors.isEmpty() && _uiState.value.suppliers.isEmpty()) {
                _uiState.update { it.copy(isLoading = true) }
            }
            repository.getPartnerRecommendations().onSuccess { dto ->
                _uiState.value = dto.toUiState()
            }.onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun com.example.mobileapp.data.remote.dto.PartnerRecommendationsDto.toUiState(): PartnerRecommendationsUiState {
        val contractorFallbacks = listOf(R.drawable.partner_verdant, R.drawable.partner_cedar)
        val supplierFallbacks = listOf(R.drawable.partner_moss_meadow, R.drawable.partner_willamette)
        return PartnerRecommendationsUiState(
            contractors = contractors.mapIndexed { i, c ->
                ContractorPartnerUi(
                    id = c.id,
                    name = c.name,
                    location = c.location,
                    description = c.description,
                    rating = c.rating,
                    reviewCount = c.reviewCount,
                    imageRes = contractorFallbacks[i % contractorFallbacks.size],
                    imageUrl = resolveBackendImageUrl(c.imageUrl),
                )
            },
            suppliers = suppliers.mapIndexed { i, s ->
                SupplierPartnerUi(
                    id = s.id,
                    name = s.name,
                    stockBadge = s.stockBadge,
                    rating = s.rating,
                    subtitle = s.subtitle,
                    imageRes = supplierFallbacks[i % supplierFallbacks.size],
                    imageUrl = resolveBackendImageUrl(s.imageUrl),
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
