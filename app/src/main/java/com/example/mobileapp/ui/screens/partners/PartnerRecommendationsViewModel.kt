package com.example.mobileapp.ui.screens.partners

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import com.example.mobileapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class ContractorPartnerUi(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val rating: String,
    val reviewCount: Int,
    @DrawableRes val imageRes: Int,
)

data class SupplierPartnerUi(
    val id: String,
    val name: String,
    val stockBadge: String,
    val rating: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int,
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
class PartnerRecommendationsViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(PartnerRecommendationsUiState())
    val uiState: StateFlow<PartnerRecommendationsUiState> = _uiState.asStateFlow()
}
