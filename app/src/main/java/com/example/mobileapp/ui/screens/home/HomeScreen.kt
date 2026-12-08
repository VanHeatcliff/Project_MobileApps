package com.example.mobileapp.ui.screens.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.GeneratingGardenOverlay
import com.example.mobileapp.ui.components.RindawnProDialog
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.components.ZeroTokenUpgradeSnackbar
import java.io.ByteArrayOutputStream
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnBotanistBubble
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnInputBorder
import com.example.mobileapp.ui.theme.RindawnSageLight
import com.example.mobileapp.ui.theme.White

@Composable
fun HomeRoute(
    onTabSelected: (BottomTab) -> Unit,
    onSettingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onDesignGenerated: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onPhotoSelected(encodeUriToJpegBase64(context, uri))
        }
    }

    HomeScreen(
        state = state,
        onDescriptionChange = viewModel::onDescriptionChange,
        onMoodClick = { mood ->
            viewModel.onMoodClick(mood, context.getString(mood.starterPromptRes))
        },
        onPhotoClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onClearPhoto = { viewModel.onPhotoSelected(null) },
        onGenerateClick = {
            viewModel.onGenerateClick(onGenerated = onDesignGenerated)
        },
        onClearResumedConversation = viewModel::onClearResumedConversation,
        onUpgradeToPro = viewModel::onUpgradeToPro,
        onDowngradeToFree = viewModel::onDowngradeToFree,
        onTabSelected = onTabSelected,
    )
}

private fun encodeUriToJpegBase64(context: Context, uri: Uri): String? = runCatching {
    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
    val maxDim = 1024
    val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height).coerceAtLeast(1))
    val scaled = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            original,
            (original.width * scale).toInt().coerceAtLeast(1),
            (original.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    } else {
        original
    }
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onDescriptionChange: (String) -> Unit,
    onMoodClick: (GardenMood) -> Unit,
    onPhotoClick: () -> Unit,
    onGenerateClick: () -> Unit,
    onClearPhoto: () -> Unit = {},
    onClearResumedConversation: () -> Unit = {},
    onUpgradeToPro: () -> Unit = {},
    onDowngradeToFree: () -> Unit = {},
    onTabSelected: (BottomTab) -> Unit = {},
) {
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var showProDialog by remember { mutableStateOf(false) }
    var snackbarDismissed by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RindawnCream)
            .windowInsetsPadding(WindowInsets.ime),
    ) {
        val isCompactWidth = maxWidth < 360.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Scrollable upper content so the composer stays pinned above the keyboard
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DesignerHeader(
                    quotaRemaining = state.quotaRemaining,
                    isCompactWidth = isCompactWidth,
                    onTokenPillClick = { showProDialog = true },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    BotanistGreetingCard()

                    // Resumed AI Conversation History (when user taps "Lanjutkan" in History)
                    state.resumedConversation?.let { conv ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Melanjutkan: ${conv.title}",
                                    color = RindawnGreen,
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                                Text(
                                    text = "Chat baru",
                                    color = RindawnInkSecondary,
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    modifier = Modifier.clickable(onClick = onClearResumedConversation),
                                )
                            }

                            // Previous user prompt bubble
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = RindawnGreen,
                                    shape = RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = 20.dp,
                                        bottomEnd = 6.dp,
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .widthIn(max = 290.dp),
                                ) {
                                    Text(
                                        text = conv.userPrompt,
                                        color = RindawnCream,
                                        fontFamily = Poppins,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }

                            // Previous botanist response bubble
                            Surface(
                                color = RindawnBotanistBubble,
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = 6.dp,
                                    bottomEnd = 20.dp,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.designer_botanist_name),
                                        color = RindawnGreen,
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        text = conv.botanistReply,
                                        color = RindawnInk,
                                        fontFamily = Poppins,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                    )
                                }
                            }
                        }
                    }

                    // Mood Chips Section
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.designer_mood_title),
                                color = RindawnInkSecondary,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                letterSpacing = 0.03.em,
                            )
                            Text(
                                text = stringResource(R.string.designer_mood_hint),
                                color = RindawnInkSecondary,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                letterSpacing = 0.04.em,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GardenMood.entries.forEach { mood ->
                                MoodChip(
                                    mood = mood,
                                    selected = state.selectedMood == mood,
                                    onClick = { onMoodClick(mood) },
                                )
                            }
                        }
                    }
                }
            }

            // Pinned Bottom Narrative Composer: automatically rises above the keyboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.hasAttachedPhoto) {
                    Text(
                        text = "Foto taman terlampir • Ketuk untuk menghapus",
                        color = RindawnGreen,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable(onClick = onClearPhoto),
                    )
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        fontFamily = Poppins,
                        fontSize = 12.sp,
                    )
                }
                NarrativeComposer(
                    value = state.description,
                    canSend = state.canGenerate,
                    onValueChange = onDescriptionChange,
                    onPhotoClick = onPhotoClick,
                    onSendClick = onGenerateClick,
                )
            }

            if (!isImeVisible) {
                AppBottomBar(
                    selected = BottomTab.Designer,
                    onSelect = onTabSelected,
                )
            }
        }

        StatusBarScrim()

        ZeroTokenUpgradeSnackbar(
            visible = state.quotaRemaining == 0 && !snackbarDismissed && !state.isGenerating,
            onUpgradeClick = { showProDialog = true },
            onDismiss = { snackbarDismissed = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (state.isGenerating) {
            GeneratingGardenOverlay()
        }

        if (showProDialog) {
            RindawnProDialog(
                currentTokens = state.quotaRemaining,
                isPro = state.isPro,
                onDismiss = { showProDialog = false },
                onUpgradeConfirmed = onUpgradeToPro,
                onDowngradeConfirmed = onDowngradeToFree,
            )
        }
    }
}

@Composable
private fun DesignerHeader(
    quotaRemaining: Int,
    isCompactWidth: Boolean,
    onTokenPillClick: () -> Unit = {},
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
                    .align(Alignment.BottomEnd)
                    .offset(x = 28.dp, y = 12.dp)
                    .size(if (isCompactWidth) 144.dp else 180.dp)
                    .alpha(0.95f)
                    .clip(CircleShape),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp, end = if (isCompactWidth) 96.dp else 132.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    color = RindawnGreen,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, RindawnSageLight.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTokenPillClick),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = RindawnCream,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = stringResource(R.string.designer_tokens_left, quotaRemaining),
                            color = RindawnCream,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.04.em,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.designer_headline),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompactWidth) 26.sp else 30.sp,
                    lineHeight = if (isCompactWidth) 30.sp else 34.sp,
                    letterSpacing = (-0.014).em,
                )
            }
        }
    }
}

@Composable
private fun BotanistGreetingCard() {
    Surface(
        color = RindawnBotanistBubble,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(RindawnSageLight, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Eco,
                    contentDescription = null,
                    tint = RindawnInkSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.designer_botanist_name),
                    color = RindawnGreen,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.03.em,
                )
                Text(
                    text = stringResource(R.string.designer_botanist_greeting),
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.005.em,
                )
            }
        }
    }
}

@Composable
private fun MoodChip(
    mood: GardenMood,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RindawnGreen else RindawnCream,
        shape = CircleShape,
        border = if (selected) null else BorderStroke(1.dp, RindawnInputBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = mood.icon(),
                contentDescription = null,
                tint = if (selected) RindawnCream else RindawnGreen,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(mood.labelRes),
                color = if (selected) RindawnCream else RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.03.em,
            )
        }
    }
}

@Composable
private fun NarrativeComposer(
    value: String,
    canSend: Boolean,
    onValueChange: (String) -> Unit,
    onPhotoClick: () -> Unit,
    onSendClick: () -> Unit,
) {
    Surface(
        color = White,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, RindawnInputBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                color = RindawnCream,
                shape = CircleShape,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPhotoClick),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(R.string.designer_upload_photo_cd),
                        tint = RindawnGreen,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp, max = 120.dp)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.designer_input_placeholder),
                        color = RindawnInkSecondary,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    cursorBrush = SolidColor(RindawnGreen),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Surface(
                color = if (canSend) RindawnGreen else RindawnSageLight,
                shape = CircleShape,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canSend, onClick = onSendClick),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.designer_send_note_cd),
                        tint = RindawnCream,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun GardenMood.icon(): ImageVector = when (this) {
    GardenMood.Minimalist -> Icons.Rounded.FilterVintage
    GardenMood.Tropical -> Icons.Rounded.Forest
    GardenMood.Japanese -> Icons.Rounded.Park
    GardenMood.Cottage -> Icons.Rounded.LocalFlorist
    GardenMood.Modern -> Icons.Rounded.GridView
}

@Preview(name = "Small Phone", widthDp = 320, heightDp = 640, showBackground = true)
@Preview(name = "Standard Phone", widthDp = 398, heightDp = 780, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 960, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    GardenPlannerTheme {
        HomeScreen(
            state = HomeUiState(),
            onDescriptionChange = {},
            onMoodClick = {},
            onPhotoClick = {},
            onGenerateClick = {},
        )
    }
}
