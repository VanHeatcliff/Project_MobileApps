package com.example.mobileapp.ui.screens.partners

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.EmptyStateMessage
import com.example.mobileapp.ui.components.PartnerCardSkeleton
import com.example.mobileapp.ui.components.RindawnRemoteImage
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnInputBorder
import com.example.mobileapp.ui.theme.RindawnPartnerBodyLight
import com.example.mobileapp.ui.theme.RindawnPartnerContactBg
import com.example.mobileapp.ui.theme.RindawnPartnerInkDark
import com.example.mobileapp.ui.theme.RindawnSageLight
import com.example.mobileapp.ui.theme.White

@Composable
fun PartnerRecommendationsRoute(
    onTabSelected: (BottomTab) -> Unit,
    onSkip: () -> Unit,
    onViewProfile: (String) -> Unit = {},
    onContact: (String) -> Unit = {},
    viewModel: PartnerRecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    PartnerRecommendationsScreen(
        state = state,
        onTabFilterSelect = viewModel::onTabSelect,
        onSkip = onSkip,
        onViewProfile = onViewProfile,
        onViewContractorProfile = { viewModel.onViewContractorProfile() },
        onDismissContractorDevDialog = viewModel::onDismissContractorDevDialog,
        onViewSupplierProfile = { supplierId ->
            viewModel.onViewSupplierProfile(supplierId)
            onViewProfile(supplierId)
        },
        onDismissSupplierProfile = viewModel::onDismissSupplierProfile,
        onContact = { partnerId ->
            viewModel.onContactPartner(partnerId) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
            onContact(partnerId)
        },
        onTabSelected = onTabSelected,
    )
}

@Composable
fun PartnerRecommendationsScreen(
    state: PartnerRecommendationsUiState,
    onTabFilterSelect: (PartnerTab) -> Unit = {},
    onSkip: () -> Unit,
    onViewProfile: (String) -> Unit,
    onViewContractorProfile: (String) -> Unit = onViewProfile,
    onDismissContractorDevDialog: () -> Unit = {},
    onViewSupplierProfile: (String) -> Unit = onViewProfile,
    onDismissSupplierProfile: () -> Unit = {},
    onContact: (String) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = RindawnCream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(
                selected = BottomTab.Partners,
                onSelect = onTabSelected,
            )
        },
    ) { innerPadding ->
        // LazyColumn provides virtual scrolling so loading all partners from the database stays fast & smooth.
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "hero_header") {
                PartnersHeroHeader(
                    totalPartners = state.totalPartners,
                    onSkip = onSkip,
                )
            }

            item(key = "filter_and_heading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Filter Pills matching the reference design
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PartnerFilterPill(
                            label = "${stringResource(R.string.partners_sec1_title)} (${state.contractors.size})",
                            selected = state.selectedTab == PartnerTab.CONTRACTORS,
                            onClick = { onTabFilterSelect(PartnerTab.CONTRACTORS) },
                        )
                        PartnerFilterPill(
                            label = "${stringResource(R.string.partners_sec2_title)} (${state.suppliers.size})",
                            selected = state.selectedTab == PartnerTab.SUPPLIERS,
                            onClick = { onTabFilterSelect(PartnerTab.SUPPLIERS) },
                        )
                    }

                    // Active Section Heading
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(
                                if (state.selectedTab == PartnerTab.CONTRACTORS) {
                                    R.string.partners_sec1_title
                                } else {
                                    R.string.partners_sec2_title
                                },
                            ),
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.01).em,
                        )
                        Text(
                            text = stringResource(
                                if (state.selectedTab == PartnerTab.CONTRACTORS) {
                                    R.string.partners_sec1_subtitle
                                } else {
                                    R.string.partners_sec2_subtitle
                                },
                            ),
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.01.em,
                        )
                    }
                }
            }

            if (state.showSkeleton) {
                items(count = 3, key = { "partner_skeleton_$it" }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        PartnerCardSkeleton()
                    }
                }
            } else if (
                (state.selectedTab == PartnerTab.CONTRACTORS && state.contractors.isEmpty()) ||
                (state.selectedTab == PartnerTab.SUPPLIERS && state.suppliers.isEmpty())
            ) {
                item(key = "partner_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        EmptyStateMessage(text = state.errorMessage ?: "Belum ada mitra yang tersedia.")
                    }
                }
            } else if (state.selectedTab == PartnerTab.CONTRACTORS) {
                items(
                    items = state.contractors,
                    key = { "contractor_${it.id}" },
                ) { contractor ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        ContractorCard(
                            contractor = contractor,
                            onViewProfile = { onViewContractorProfile(contractor.id) },
                            onContact = { onContact(contractor.id) },
                        )
                    }
                }
            } else {
                items(
                    items = state.suppliers,
                    key = { "supplier_${it.id}" },
                ) { supplier ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        SupplierCard(
                            supplier = supplier,
                            onViewProfile = { onViewSupplierProfile(supplier.id) },
                            onContact = { onContact(supplier.id) },
                        )
                    }
                }
            }
        }
    }
    StatusBarScrim()

    if (state.showContractorDevDialog) {
        ContractorUnderDevelopmentDialog(onDismiss = onDismissContractorDevDialog)
    }

    state.supplierProfilePopup?.let { popupState ->
        SupplierProfilePopupDialog(
            popupState = popupState,
            onDismiss = onDismissSupplierProfile,
            onContact = { supplierId ->
                onDismissSupplierProfile()
                onContact(supplierId)
            },
        )
    }
    }
}

@Composable
private fun ContractorUnderDevelopmentDialog(
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = RindawnCream,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(RindawnSageLight, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Construction,
                        contentDescription = null,
                        tint = RindawnGreen,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Text(
                    text = "Dalam Tahap Pengembangan",
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Halaman profil detail kontraktor saat ini masih dalam tahap pengembangan. Kamu tetap bisa menghubungi kontraktor langsung melalui tombol Hubungi.",
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RindawnGreen,
                        contentColor = RindawnCream,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(
                        text = "Mengerti",
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplierProfilePopupDialog(
    popupState: SupplierProfilePopupState,
    onDismiss: () -> Unit,
    onContact: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = RindawnCream,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 420.dp),
        ) {
            when (popupState) {
                SupplierProfilePopupState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            color = RindawnGreen,
                            trackColor = RindawnSageLight,
                            strokeWidth = 3.5.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Memuat profil penyedia tanaman...",
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontSize = 13.sp,
                        )
                    }
                }

                is SupplierProfilePopupState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Gagal Memuat Profil",
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        )
                        Text(
                            text = popupState.message,
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RindawnGreen,
                                contentColor = RindawnCream,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Tutup",
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                is SupplierProfilePopupState.Loaded -> {
                    val s = popupState.summary
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // Cover Image + Close & Badge
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                        ) {
                            RindawnRemoteImage(
                                url = s.imageUrl,
                                contentDescription = s.name,
                                fallbackRes = null,
                                onDark = true,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (!s.labelTampil.isNullOrBlank()) {
                                RecommendedByUsBadge(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp),
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .size(34.dp)
                                    .background(RindawnCream.copy(alpha = 0.92f), CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Tutup",
                                    tint = RindawnInk,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = s.name,
                                color = RindawnInk,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                lineHeight = 25.sp,
                            )

                            // Location & Address
                            val locationLine = listOfNotNull(
                                s.address?.takeIf { it.isNotBlank() },
                                s.city.takeIf { it.isNotBlank() },
                            ).joinToString(", ")
                            if (locationLine.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = RindawnGreen,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp),
                                    )
                                    Text(
                                        text = locationLine,
                                        color = RindawnInkSecondary,
                                        fontFamily = Poppins,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    )
                                }
                            }

                            // Rating & Species Count Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = White,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RindawnInputBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = RindawnGreen,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${s.rating} (${s.reviewCount})",
                                            color = RindawnInk,
                                            fontFamily = Poppins,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }

                                Surface(
                                    color = White,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RindawnInputBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Eco,
                                            contentDescription = null,
                                            tint = RindawnGreen,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${s.speciesCount} spesies",
                                            color = RindawnInk,
                                            fontFamily = Poppins,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }

                            if (!s.description.isNullOrBlank()) {
                                HorizontalDivider(color = RindawnInputBorder)
                                Text(
                                    text = s.description,
                                    color = RindawnInkSecondary,
                                    fontFamily = Poppins,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RindawnInputBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                ) {
                                    Text(
                                        text = "Tutup",
                                        color = RindawnInk,
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }

                                Button(
                                    onClick = { onContact(s.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RindawnGreen,
                                        contentColor = RindawnCream,
                                    ),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(46.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MailOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Hubungi",
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RindawnHeadline else White,
        shape = CircleShape,
        border = if (selected) null else BorderStroke(1.dp, RindawnInputBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) RindawnInk else RindawnInkSecondary,
            fontFamily = Poppins,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun RecommendedByUsBadge(modifier: Modifier = Modifier) {
    Surface(
        color = RindawnHeadline,
        shape = CircleShape,
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = RindawnInk,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = "Recommended by us",
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                lineHeight = 13.sp,
            )
        }
    }
}

@Composable
private fun PartnersHeroHeader(
    totalPartners: Int,
    onSkip: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(bottomEnd = 44.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.partners_eyebrow),
                            color = RindawnSageLight,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.05.em,
                        )
                        Text(
                            text = stringResource(R.string.partners_title),
                            color = RindawnHeadline,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            lineHeight = 34.sp,
                            letterSpacing = (-0.0131).em,
                        )
                        Text(
                            text = stringResource(R.string.partners_subtitle),
                            color = RindawnSageLight,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.01.em,
                        )
                    }

                    Image(
                        painter = painterResource(id = R.drawable.pref_intro_plant),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = RindawnGreen,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, RindawnSageLight.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = RindawnSageLight,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.partners_nearby_count, totalPartners),
                                color = RindawnSageLight,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 0.04.em,
                            )
                        }
                    }

                    TextButton(onClick = onSkip) {
                        Text(
                            text = stringResource(R.string.partners_skip),
                            color = RindawnSageLight,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.03.em,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractorCard(
    contractor: ContractorPartnerUi,
    onViewProfile: () -> Unit,
    onContact: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                RindawnRemoteImage(
                    url = contractor.imageUrl,
                    contentDescription = contractor.name,
                    fallbackRes = contractor.imageRes,
                    onDark = true,
                    modifier = Modifier.fillMaxSize(),
                )

                if (contractor.isRecommended) {
                    RecommendedByUsBadge(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    )
                }

                Surface(
                    color = RindawnCream.copy(alpha = 0.90f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = RindawnGreen,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = contractor.rating,
                            color = RindawnPartnerInkDark,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                        Text(
                            text = "(${contractor.reviewCount})",
                            color = RindawnPartnerInkDark,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = contractor.name,
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    Surface(
                        color = RindawnSageLight,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = contractor.location,
                            color = RindawnPartnerInkDark,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.04.em,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = contractor.description,
                    color = RindawnPartnerBodyLight,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.005.em,
                )
            }

            PartnerActionRow(
                onViewProfile = onViewProfile,
                onContact = onContact,
            )
        }
    }
}

@Composable
private fun SupplierCard(
    supplier: SupplierPartnerUi,
    onViewProfile: () -> Unit,
    onContact: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (supplier.isRecommended) {
                RecommendedByUsBadge()
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RindawnRemoteImage(
                    url = supplier.imageUrl,
                    contentDescription = supplier.name,
                    fallbackRes = supplier.imageRes,
                    onDark = true,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = RindawnSageLight,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = supplier.stockBadge,
                                color = RindawnPartnerInkDark,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 0.04.em,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = RindawnHeadline,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = supplier.rating,
                                color = RindawnPartnerBodyLight,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }

                    Text(
                        text = supplier.name,
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                    )
                    Text(
                        text = supplier.subtitle,
                        color = RindawnPartnerBodyLight,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.01.em,
                    )
                }
            }

            PartnerActionRow(
                onViewProfile = onViewProfile,
                onContact = onContact,
            )
        }
    }
}

@Composable
private fun PartnerActionRow(
    onViewProfile: () -> Unit,
    onContact: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onViewProfile,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RindawnCream,
                contentColor = RindawnPartnerInkDark,
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.partners_view_profile),
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.02.em,
            )
        }

        Button(
            onClick = onContact,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RindawnPartnerContactBg,
                contentColor = RindawnPartnerBodyLight,
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Rounded.MailOutline,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.partners_contact),
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.02.em,
            )
        }
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 1200, showBackground = true)
@Composable
private fun PartnerRecommendationsPreview() {
    GardenPlannerTheme {
        PartnerRecommendationsScreen(
            state = PartnerRecommendationsUiState(
                contractors = previewContractors(),
                suppliers = previewSuppliers(),
            ),
            onSkip = {},
            onViewProfile = {},
            onContact = {},
            onTabSelected = {},
        )
    }
}
