package com.example.mobileapp.ui.screens.plants

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.GeneratingGardenOverlay
import com.example.mobileapp.ui.components.EmptyStateMessage
import com.example.mobileapp.ui.components.PlantCardSkeleton
import com.example.mobileapp.ui.components.PlantDetailPopupDialog
import com.example.mobileapp.ui.components.RindawnRemoteImage
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnAddIconDark
import com.example.mobileapp.ui.theme.RindawnCardBodyLight
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnDarkGreenBorder
import com.example.mobileapp.ui.theme.RindawnDarkGreenPill
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnPillIconLight
import com.example.mobileapp.ui.theme.RindawnPillTextLight

@Composable
fun PlantRecommendationsRoute(
    onTabSelected: (BottomTab) -> Unit,
    onGenerateGarden: () -> Unit,
    viewModel: PlantRecommendationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    PlantRecommendationsScreen(
        state = state,
        onCategorySelect = viewModel::onCategorySelect,
        onPlantClick = viewModel::onPlantCardClick,
        onDismissDetailPopup = viewModel::onDismissDetailPopup,
        onContactSeller = { seller, plantId ->
            viewModel.onContactSeller(seller, plantId) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
        },
        onToggleAddPlant = viewModel::onToggleAddPlant,
        onGenerateGarden = { viewModel.onGenerateWithSelected(onGenerateGarden) },
        onTabSelected = onTabSelected,
    )
}

@Composable
fun PlantRecommendationsScreen(
    state: PlantRecommendationsUiState,
    onCategorySelect: (PlantCategory) -> Unit,
    onPlantClick: (String) -> Unit = {},
    onDismissDetailPopup: () -> Unit = {},
    onContactSeller: (PlantSellerDto, String) -> Unit = { _, _ -> },
    onToggleAddPlant: (String) -> Unit,
    onGenerateGarden: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = RindawnCream,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AppBottomBar(
                    selected = BottomTab.Plants,
                    onSelect = onTabSelected,
                )
            },
        ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PlantsHeroHeader(profileSummary = state.profileSummary)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Filter & Count Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlantCategory.entries.forEach { category ->
                        FilterCountTab(
                            category = category,
                            count = state.countFor(category),
                            selected = state.selectedCategory == category,
                            onClick = { onCategorySelect(category) },
                        )
                    }
                }

                // Plant Recommendation Cards (skeleton saat memuat pertama kali)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    when {
                        state.showSkeleton -> repeat(4) { PlantCardSkeleton() }
                        state.visiblePlants.isEmpty() -> EmptyStateMessage(
                            text = state.errorMessage ?: "Belum ada tanaman untuk kategori ini.",
                        )
                        else -> state.visiblePlants.forEach { plant ->
                            CuratedPlantCard(
                                plant = plant,
                                onCardClick = { onPlantClick(plant.id) },
                                onToggleAdd = { onToggleAddPlant(plant.id) },
                            )
                        }
                    }
                }

                // Prominent Generate My Garden CTA
                Button(
                    onClick = onGenerateGarden,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RindawnGreen,
                        contentColor = RindawnCream,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.plants_generate_cta),
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        letterSpacing = 0.02.em,
                    )
                }
            }
        }
        }
        StatusBarScrim()
        if (state.isGenerating) {
            GeneratingGardenOverlay()
        }

        state.detailPopup?.let { popupState ->
            PlantDetailPopupDialog(
                popupState = popupState,
                onDismiss = onDismissDetailPopup,
                onToggleAdd = onToggleAddPlant,
                onContactSeller = onContactSeller,
            )
        }
    }
}

@Composable
private fun PlantsHeroHeader(
    profileSummary: String,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(bottomEnd = 44.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 16.dp, bottom = 32.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.pref_intro_plant),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp)
                    .size(140.dp)
                    .clip(CircleShape),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.BottomStart)
                    .padding(start = 24.dp, end = 120.dp, top = 72.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.plants_eyebrow),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.05.em,
                )
                Text(
                    text = stringResource(R.string.plants_title),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.015).em,
                )
                Text(
                    text = profileSummary.ifBlank { stringResource(R.string.plants_subtitle) },
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.01.em,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun FilterCountTab(
    category: PlantCategory,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(
                    color = if (selected) RindawnInk else RindawnHeadline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                color = if (selected) RindawnCream else RindawnInkSecondary,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
            )
        }
        Text(
            text = stringResource(category.labelRes),
            color = if (selected) RindawnGreen else RindawnInkSecondary,
            fontFamily = Poppins,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.02.em,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CuratedPlantCard(
    plant: CuratedPlantUi,
    onCardClick: () -> Unit,
    onToggleAdd: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                RindawnRemoteImage(
                    url = plant.imageUrl,
                    contentDescription = plant.name,
                    fallbackRes = plant.imageRes,
                    onDark = true,
                    modifier = Modifier
                        .size(width = 80.dp, height = 96.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${plant.matchPercent}% COCOK",
                        color = RindawnCardBodyLight,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 0.025.em,
                    )
                    Text(
                        text = plant.name,
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                    )
                    Text(
                        text = plant.description,
                        color = RindawnCardBodyLight,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.01.em,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    color = if (plant.isAdded) RindawnHeadline else RindawnCream,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleAdd),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (plant.isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.plants_add_cd, plant.name),
                            tint = RindawnAddIconDark,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlantDarkPill(icon = Icons.Rounded.WbTwilight, text = plant.lightLabel)
                PlantDarkPill(icon = Icons.Rounded.WaterDrop, text = plant.waterLabel)
                PlantDarkPill(icon = Icons.Rounded.Eco, text = plant.careLabel)
            }
        }
    }
}

@Composable
private fun PlantDarkPill(
    icon: ImageVector,
    text: String,
) {
    Surface(
        color = RindawnDarkGreenPill,
        shape = CircleShape,
        border = BorderStroke(0.6.dp, RindawnDarkGreenBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RindawnPillIconLight,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = text,
                color = RindawnPillTextLight,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.04.em,
            )
        }
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 1200, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 1200, showBackground = true)
@Composable
private fun PlantRecommendationsPreview() {
    GardenPlannerTheme {
        PlantRecommendationsScreen(
            state = PlantRecommendationsUiState(plants = previewCuratedPlants()),
            onCategorySelect = {},
            onToggleAddPlant = {},
            onGenerateGarden = {},
            onTabSelected = {},
        )
    }
}
