package com.example.mobileapp.ui.screens.preferences

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Deck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCardUnselected
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnCustomSizeBg
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnSageLight

@Composable
fun GardenPreferencesRoute(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onTabSelected: (BottomTab) -> Unit = {},
    viewModel: GardenPreferencesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GardenPreferencesScreen(
        state = state,
        onLocationClick = viewModel::onLocationClick,
        onSizeClick = viewModel::onSizeClick,
        onCustomSizeChange = viewModel::onCustomSizeChange,
        onSunlightClick = viewModel::onSunlightClick,
        onAtmosphereClick = viewModel::onAtmosphereClick,
        onMaintenanceClick = viewModel::onMaintenanceClick,
        onContinue = {
            viewModel.savePreferences(onDone = onContinue)
        },
        onSkip = onSkip,
        onTabSelected = onTabSelected,
    )
}

@Composable
fun GardenPreferencesScreen(
    state: GardenPreferencesUiState,
    onLocationClick: (GardenLocation) -> Unit,
    onSizeClick: (GardenSize) -> Unit,
    onCustomSizeChange: (String) -> Unit,
    onSunlightClick: (SunlightLevel) -> Unit,
    onAtmosphereClick: (GardenAtmosphere) -> Unit,
    onMaintenanceClick: (MaintenanceLevel) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onTabSelected: (BottomTab) -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = RindawnCream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AppBottomBar(
                selected = BottomTab.Designer,
                onSelect = onTabSelected,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EditorialIntroCard()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
            // 01. Garden Location
            PreferenceSection(
                number = stringResource(R.string.pref_sec1_num),
                title = stringResource(R.string.pref_sec1_title),
                subtitle = stringResource(R.string.pref_sec1_subtitle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LocationCard(
                        icon = Icons.Rounded.Home,
                        title = stringResource(R.string.pref_loc_indoor),
                        subtitle = stringResource(R.string.pref_loc_indoor_desc),
                        selected = state.location == GardenLocation.INDOOR,
                        onClick = { onLocationClick(GardenLocation.INDOOR) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    LocationCard(
                        icon = Icons.Rounded.Park,
                        title = stringResource(R.string.pref_loc_outdoor),
                        subtitle = stringResource(R.string.pref_loc_outdoor_desc),
                        selected = state.location == GardenLocation.OUTDOOR,
                        onClick = { onLocationClick(GardenLocation.OUTDOOR) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // 02. Garden Size
            PreferenceSection(
                number = stringResource(R.string.pref_sec2_num),
                title = stringResource(R.string.pref_sec2_title),
                subtitle = stringResource(R.string.pref_sec2_subtitle),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SizeCard(
                            icon = Icons.Rounded.CropSquare,
                            title = stringResource(R.string.pref_size_small),
                            subtitle = stringResource(R.string.pref_size_small_desc),
                            selected = state.size == GardenSize.SMALL,
                            onClick = { onSizeClick(GardenSize.SMALL) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        SizeCard(
                            icon = Icons.Rounded.Dashboard,
                            title = stringResource(R.string.pref_size_medium),
                            subtitle = stringResource(R.string.pref_size_medium_desc),
                            selected = state.size == GardenSize.MEDIUM,
                            onClick = { onSizeClick(GardenSize.MEDIUM) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        SizeCard(
                            icon = Icons.Rounded.ViewQuilt,
                            title = stringResource(R.string.pref_size_large),
                            subtitle = stringResource(R.string.pref_size_large_desc),
                            selected = state.size == GardenSize.LARGE,
                            onClick = { onSizeClick(GardenSize.LARGE) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    val isCustomSelected = state.size == GardenSize.CUSTOM
                    Surface(
                        color = if (isCustomSelected) RindawnGreen else RindawnCustomSizeBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSizeClick(GardenSize.CUSTOM) },
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Straighten,
                                contentDescription = null,
                                tint = if (isCustomSelected) RindawnSageLight else RindawnGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.pref_size_custom),
                                color = if (isCustomSelected) RindawnCream else RindawnInk,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 0.02.em,
                                modifier = Modifier.weight(1f),
                            )
                            if (isCustomSelected) {
                                CheckBadge(size = 20.dp)
                            }
                        }
                    }

                    AnimatedVisibility(visible = isCustomSelected) {
                        OutlinedTextField(
                            value = state.customSizeText,
                            onValueChange = onCustomSizeChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.pref_size_custom_hint),
                                    color = RindawnInkSecondary,
                                    fontFamily = Poppins,
                                    fontSize = 13.sp,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RindawnGreen,
                                unfocusedBorderColor = RindawnSageLight,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // 03. Sunlight
            PreferenceSection(
                number = stringResource(R.string.pref_sec3_num),
                title = stringResource(R.string.pref_sec3_title),
                subtitle = stringResource(R.string.pref_sec3_subtitle),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SunlightCard(
                        icon = Icons.Rounded.WbSunny,
                        title = stringResource(R.string.pref_sun_full),
                        subtitle = stringResource(R.string.pref_sun_full_desc),
                        selected = state.sunlight == SunlightLevel.FULL_SUN,
                        onClick = { onSunlightClick(SunlightLevel.FULL_SUN) },
                    )
                    SunlightCard(
                        icon = Icons.Rounded.WbTwilight,
                        title = stringResource(R.string.pref_sun_partial),
                        subtitle = stringResource(R.string.pref_sun_partial_desc),
                        selected = state.sunlight == SunlightLevel.PARTIAL_SHADE,
                        onClick = { onSunlightClick(SunlightLevel.PARTIAL_SHADE) },
                    )
                    SunlightCard(
                        icon = Icons.Rounded.Cloud,
                        title = stringResource(R.string.pref_sun_shade),
                        subtitle = stringResource(R.string.pref_sun_shade_desc),
                        selected = state.sunlight == SunlightLevel.FULL_SHADE,
                        onClick = { onSunlightClick(SunlightLevel.FULL_SHADE) },
                    )
                }
            }

            // 04. Garden Atmosphere
            PreferenceSection(
                number = stringResource(R.string.pref_sec4_num),
                title = stringResource(R.string.pref_sec4_title),
                subtitle = stringResource(R.string.pref_sec4_subtitle),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AtmosphereCard(
                            imageRes = R.drawable.pref_atmo_tropical,
                            title = stringResource(R.string.pref_atmo_tropical),
                            subtitle = stringResource(R.string.pref_atmo_tropical_desc),
                            selected = state.atmosphere == GardenAtmosphere.TROPICAL,
                            onClick = { onAtmosphereClick(GardenAtmosphere.TROPICAL) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        AtmosphereCard(
                            imageRes = R.drawable.pref_atmo_minimalist,
                            title = stringResource(R.string.pref_atmo_minimalist),
                            subtitle = stringResource(R.string.pref_atmo_minimalist_desc),
                            selected = state.atmosphere == GardenAtmosphere.MINIMALIST,
                            onClick = { onAtmosphereClick(GardenAtmosphere.MINIMALIST) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AtmosphereCard(
                            imageRes = R.drawable.pref_atmo_elegant,
                            title = stringResource(R.string.pref_atmo_elegant),
                            subtitle = stringResource(R.string.pref_atmo_elegant_desc),
                            selected = state.atmosphere == GardenAtmosphere.ELEGANT,
                            onClick = { onAtmosphereClick(GardenAtmosphere.ELEGANT) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        AtmosphereCard(
                            imageRes = R.drawable.pref_atmo_natural,
                            title = stringResource(R.string.pref_atmo_natural),
                            subtitle = stringResource(R.string.pref_atmo_natural_desc),
                            selected = state.atmosphere == GardenAtmosphere.NATURAL,
                            onClick = { onAtmosphereClick(GardenAtmosphere.NATURAL) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }

            // 05. Maintenance Preference
            PreferenceSection(
                number = stringResource(R.string.pref_sec5_num),
                title = stringResource(R.string.pref_sec5_title),
                subtitle = stringResource(R.string.pref_sec5_subtitle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MaintenanceCard(
                        dropCount = 1,
                        title = stringResource(R.string.pref_maint_low),
                        subtitle = stringResource(R.string.pref_maint_low_desc),
                        selected = state.maintenance == MaintenanceLevel.LOW,
                        onClick = { onMaintenanceClick(MaintenanceLevel.LOW) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MaintenanceCard(
                        dropCount = 2,
                        title = stringResource(R.string.pref_maint_medium),
                        subtitle = stringResource(R.string.pref_maint_medium_desc),
                        selected = state.maintenance == MaintenanceLevel.MEDIUM,
                        onClick = { onMaintenanceClick(MaintenanceLevel.MEDIUM) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MaintenanceCard(
                        dropCount = 3,
                        title = stringResource(R.string.pref_maint_high),
                        subtitle = stringResource(R.string.pref_maint_high_desc),
                        selected = state.maintenance == MaintenanceLevel.HIGH,
                        onClick = { onMaintenanceClick(MaintenanceLevel.HIGH) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // Primary Action & Skip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onContinue,
                    enabled = !state.isSaving,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RindawnGreen,
                        contentColor = RindawnCream,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            color = RindawnCream,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Menyimpan...",
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.pref_continue),
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.02.em,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_forward),
                            contentDescription = null,
                            tint = RindawnCream,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                TextButton(onClick = onSkip) {
                    Text(
                        text = stringResource(R.string.pref_skip),
                        color = RindawnInkSecondary,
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
    StatusBarScrim()
    }
}

@Composable
private fun EditorialIntroCard() {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(bottomEnd = 40.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 20.dp, bottom = 32.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.pref_intro_plant),
                contentDescription = stringResource(R.string.pref_intro_plant_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 16.dp)
                    .size(136.dp)
                    .alpha(0.9f)
                    .clip(CircleShape),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp, end = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.pref_eyebrow),
                    color = RindawnSageLight.copy(alpha = 0.9f),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.05.em,
                )
                Text(
                    text = stringResource(R.string.pref_header_title),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    lineHeight = 38.sp,
                )
            }
        }
    }
}

@Composable
private fun PreferenceSection(
    number: String,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = number,
                color = RindawnGreen,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            )
            Column {
                Text(
                    text = title,
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                )
                Text(
                    text = subtitle,
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.01.em,
                )
            }
        }
        content()
    }
}

@Composable
private fun LocationCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCardUnselected,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) RindawnSageLight else RindawnGreen,
                    modifier = Modifier.size(22.dp),
                )
                if (selected) {
                    CheckBadge(size = 20.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = if (selected) RindawnCream else RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.02.em,
                )
                Text(
                    text = subtitle,
                    color = if (selected) RindawnSageLight.copy(alpha = 0.85f) else RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.01.em,
                )
            }
        }
    }
}

@Composable
private fun SizeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCardUnselected,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) RindawnSageLight else RindawnGreen,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                color = if (selected) RindawnCream else RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.02.em,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                color = if (selected) RindawnSageLight.copy(alpha = 0.85f) else RindawnInkSecondary,
                fontFamily = Poppins,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SunlightCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCardUnselected,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) RindawnSageLight else RindawnGreen,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (selected) RindawnCream else RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.02.em,
                )
                Text(
                    text = subtitle,
                    color = if (selected) RindawnSageLight.copy(alpha = 0.85f) else RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.01.em,
                )
            }
            if (selected) {
                CheckBadge(size = 24.dp)
            }
        }
    }
}

@Composable
private fun AtmosphereCard(
    @DrawableRes imageRes: Int,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCardUnselected,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (selected) {
                    CheckBadge(
                        size = 24.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    color = if (selected) RindawnCream else RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.02.em,
                )
                Text(
                    text = subtitle,
                    color = if (selected) RindawnSageLight.copy(alpha = 0.85f) else RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.01.em,
                )
            }
        }
    }
}

@Composable
private fun MaintenanceCard(
    dropCount: Int,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCardUnselected,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(dropCount) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (selected) RindawnSageLight else RindawnGreen,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Text(
                text = title,
                color = if (selected) RindawnCream else RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.02.em,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                color = if (selected) RindawnSageLight.copy(alpha = 0.85f) else RindawnInkSecondary,
                fontFamily = Poppins,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CheckBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(RindawnCream, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = RindawnGreen,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 1280, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 1200, showBackground = true)
@Composable
private fun GardenPreferencesPreview() {
    GardenPlannerTheme {
        GardenPreferencesScreen(
            state = GardenPreferencesUiState(),
            onLocationClick = {},
            onSizeClick = {},
            onCustomSizeChange = {},
            onSunlightClick = {},
            onAtmosphereClick = {},
            onMaintenanceClick = {},
            onContinue = {},
            onSkip = {},
        )
    }
}
