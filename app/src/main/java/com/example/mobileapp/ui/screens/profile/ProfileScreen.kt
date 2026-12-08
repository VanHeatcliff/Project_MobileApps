package com.example.mobileapp.ui.screens.profile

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.RindawnProDialog
import com.example.mobileapp.ui.components.SkeletonBlock
import com.example.mobileapp.ui.components.SkeletonLine
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.components.ZeroTokenUpgradeSnackbar
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnInputBorder
import com.example.mobileapp.ui.theme.RindawnPlantCard
import com.example.mobileapp.ui.theme.RindawnSageLight
import com.example.mobileapp.ui.theme.White

@Composable
fun ProfileRoute(
    onTabSelected: (BottomTab) -> Unit,
    onEditPreferences: () -> Unit,
    onOpenHistory: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }
    ProfileScreen(
        state = state,
        onToggleCareReminders = viewModel::onToggleCareReminders,
        onEditPreferences = onEditPreferences,
        onOpenHistory = onOpenHistory,
        onSignOut = {
            viewModel.signOut(onSignedOut)
        },
        onUpgradeToPro = viewModel::onUpgradeToPro,
        onDowngradeToFree = viewModel::onDowngradeToFree,
        onTabSelected = onTabSelected,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onToggleCareReminders: () -> Unit,
    onEditPreferences: () -> Unit,
    onOpenHistory: () -> Unit,
    onSignOut: () -> Unit,
    onUpgradeToPro: () -> Unit = {},
    onDowngradeToFree: () -> Unit = {},
    onTabSelected: (BottomTab) -> Unit,
) {
    var showProDialog by remember { mutableStateOf(false) }
    var snackbarDismissed by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = RindawnCream,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AppBottomBar(
                    selected = BottomTab.Profile,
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
                ProfileHeader(
                    fullName = state.fullName,
                    email = state.email,
                    avatarUrl = state.avatarUrl,
                    showSkeleton = state.showSkeleton,
                    onUpgradeClick = { showProDialog = true },
                )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Summary Stats Row (skeleton saat memuat pertama kali)
                if (state.showStatsSkeleton) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(3) {
                            SkeletonBlock(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp),
                                shape = RoundedCornerShape(18.dp),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ProfileStatCard(
                            value = state.savedDesignsCount.toString(),
                            label = stringResource(R.string.profile_stat_designs),
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatCard(
                            value = state.myPlantsCount.toString(),
                            label = stringResource(R.string.profile_stat_plants),
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatCard(
                            value = (state.aiTokensLeft ?: 0).toString(),
                            label = stringResource(R.string.profile_stat_tokens),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Garden Preferences Section
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.profile_section_garden),
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                    )

                    Surface(
                        color = White,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, RindawnInputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onEditPreferences),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(RindawnPlantCard, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = RindawnGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_edit_preferences),
                                        color = RindawnInk,
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = stringResource(R.string.profile_edit_preferences_desc),
                                        color = RindawnInkSecondary,
                                        fontFamily = Poppins,
                                        fontSize = 12.sp,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = RindawnInkSecondary,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (state.isLoading && state.profileTags.isEmpty()) {
                                    repeat(4) {
                                        SkeletonLine(width = 76.dp, height = 22.dp)
                                    }
                                } else {
                                    state.profileTags.forEach { tag ->
                                        Surface(
                                            color = RindawnSageLight,
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = tag,
                                                color = RindawnInkSecondary,
                                                fontFamily = Poppins,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Account & App Section
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.profile_section_account),
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                    )

                    Surface(
                        color = White,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, RindawnInputBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            ProfileMenuRow(
                                icon = Icons.Rounded.History,
                                title = stringResource(R.string.profile_saved_history),
                                subtitle = stringResource(R.string.profile_saved_history_desc),
                                onClick = onOpenHistory,
                            )
                            ProfileSwitchRow(
                                icon = Icons.Rounded.NotificationsNone,
                                title = stringResource(R.string.profile_notifications),
                                subtitle = stringResource(R.string.profile_notifications_desc),
                                checked = state.careRemindersEnabled,
                                onCheckedChange = { onToggleCareReminders() },
                            )
                            ProfileMenuRow(
                                icon = Icons.Rounded.HelpOutline,
                                title = stringResource(R.string.profile_help),
                                subtitle = null,
                                onClick = { /* TODO: help & support */ },
                            )
                        }
                    }
                }

                // Sign Out Button
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RindawnGreen.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = White,
                        contentColor = RindawnGreen,
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_sign_out),
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        }

        StatusBarScrim()

        ZeroTokenUpgradeSnackbar(
            visible = state.aiTokensLeft == 0 && !snackbarDismissed,
            onUpgradeClick = { showProDialog = true },
            onDismiss = { snackbarDismissed = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (showProDialog) {
            RindawnProDialog(
                currentTokens = state.aiTokensLeft ?: 0,
                isPro = state.isPro,
                onDismiss = { showProDialog = false },
                onUpgradeConfirmed = onUpgradeToPro,
                onDowngradeConfirmed = onDowngradeToFree,
            )
        }
    }
}

@Composable
private fun ProfileHeader(
    fullName: String,
    email: String,
    avatarUrl: String? = null,
    showSkeleton: Boolean = false,
    onUpgradeClick: () -> Unit = {},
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
                .padding(top = 20.dp, bottom = 28.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.pref_intro_plant),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 20.dp)
                    .size(132.dp)
                    .alpha(0.88f)
                    .clip(CircleShape),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(start = 24.dp, end = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.profile_eyebrow),
                    color = RindawnSageLight,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 0.05.em,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(RindawnCream, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = RindawnGreen,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (showSkeleton) {
                            SkeletonLine(width = 150.dp, height = 22.dp, onDark = true)
                            SkeletonLine(width = 180.dp, height = 12.dp, onDark = true)
                        } else {
                            Text(
                                text = fullName.ifBlank { "Pengguna Rindawn" },
                                color = RindawnHeadline,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                            )
                            Text(
                                text = email,
                                color = RindawnSageLight,
                                fontFamily = Poppins,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }

                // Upgrade Plan Recommendation Card right below profile photo
                Surface(
                    color = RindawnCream.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RindawnHeadline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onUpgradeClick),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(RindawnHeadline, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = RindawnInk,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Upgrade ke Rindawn Pro",
                                color = RindawnHeadline,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                            )
                            Text(
                                text = "+15 Token AI/hari & gambar HD",
                                color = RindawnCream.copy(alpha = 0.9f),
                                fontFamily = Poppins,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        Surface(
                            color = RindawnHeadline,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Upgrade",
                                color = RindawnInk,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = RindawnPlantCard,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                color = RindawnGreen,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            )
            Text(
                text = label,
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(RindawnPlantCard, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontSize = 12.sp,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = RindawnInkSecondary,
        )
    }
}

@Composable
private fun ProfileSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(RindawnPlantCard, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = subtitle,
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontSize = 12.sp,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RindawnCream,
                checkedTrackColor = RindawnGreen,
            ),
        )
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 920, showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    GardenPlannerTheme {
        ProfileScreen(
            state = previewProfileState(),
            onToggleCareReminders = {},
            onEditPreferences = {},
            onOpenHistory = {},
            onSignOut = {},
            onTabSelected = {},
        )
    }
}
