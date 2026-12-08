package com.example.mobileapp.ui.screens.partners

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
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
                            onViewProfile = { onViewProfile(contractor.id) },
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
                            onViewProfile = { onViewProfile(supplier.id) },
                            onContact = { onContact(supplier.id) },
                        )
                    }
                }
            }
        }
    }
    StatusBarScrim()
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
