package com.example.mobileapp.ui.screens.partners

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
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
) {
    val totalPartners: Int get() = contractors.size + suppliers.size
}

private fun defaultContractors(): List<ContractorPartnerUi> = listOf(
    ContractorPartnerUi(
        id = "verdant",
        name = "Verdant Landscapes Studio",
        location = "Portland, OR",
        description = "Native planting, natural stone pathways, and quiet courtyard sanctuaries.",
        rating = "4.9",
        reviewCount = 48,
        imageRes = R.drawable.partner_verdant,
    ),
    ContractorPartnerUi(
        id = "cedar_stone",
        name = "Cedar & Stone Design",
        location = "Seattle, WA",
        description = "Rain gardens, sustainable timber decks, and drainage-smart slopes.",
        rating = "4.8",
        reviewCount = 34,
        imageRes = R.drawable.partner_cedar,
    ),
)

private fun defaultSuppliers(): List<SupplierPartnerUi> = listOf(
    SupplierPartnerUi(
        id = "moss_meadow",
        name = "Moss & Meadow Nursery",
        stockBadge = "140+ species in stock",
        rating = "4.9",
        subtitle = "Eugene, OR • Woodland ferns, moss, & shade perennials",
        imageRes = R.drawable.partner_moss_meadow,
    ),
    SupplierPartnerUi(
        id = "willamette_flora",
        name = "Willamette Native Flora",
        stockBadge = "85+ native plants",
        rating = "4.7",
        subtitle = "Salem, OR • Pollinator-friendly & drought-tolerant flora",
        imageRes = R.drawable.partner_willamette,
    ),
)

@HiltViewModel
class PartnerRecommendationsViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartnerRecommendationsUiState())
    val uiState: StateFlow<PartnerRecommendationsUiState> = _uiState.asStateFlow()

    init {
        if (repository.isLoggedIn) {
            refresh()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            repository.getPartnerRecommendations().onSuccess { dto ->
                val contractorFallbacks = listOf(R.drawable.partner_verdant, R.drawable.partner_cedar)
                val supplierFallbacks = listOf(R.drawable.partner_moss_meadow, R.drawable.partner_willamette)
                _uiState.update {
                    PartnerRecommendationsUiState(
                        contractors = dto.contractors.mapIndexed { i, c ->
                            ContractorPartnerUi(
                                id = c.id,
                                name = c.name,
                                location = c.location,
                                description = c.description,
                                rating = c.rating,
                                reviewCount = c.reviewCount,
                                imageRes = contractorFallbacks[i % contractorFallbacks.size],
                                imageUrl = c.imageUrl,
                            )
                        },
                        suppliers = dto.suppliers.mapIndexed { i, s ->
                            SupplierPartnerUi(
                                id = s.id,
                                name = s.name,
                                stockBadge = s.stockBadge,
                                rating = s.rating,
                                subtitle = s.subtitle,
                                imageRes = supplierFallbacks[i % supplierFallbacks.size],
                                imageUrl = s.imageUrl,
                            )
                        },
                    )
                }
            }
        }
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
