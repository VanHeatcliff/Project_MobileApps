package com.example.mobileapp.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.SubcomposeAsyncImage
import com.example.mobileapp.R
import com.example.mobileapp.data.repository.ConversationHistoryItem
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.RindawnLoadingBanner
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
fun HistoryRoute(
    onTabSelected: (BottomTab) -> Unit,
    onOpenDesignDetail: () -> Unit,
    onResumeConversation: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        onFilterSelect = viewModel::onFilterSelect,
        onViewDesign = { item -> viewModel.onViewDesign(item, onOpenDesignDetail) },
        onResumeConversation = { conv -> viewModel.onResumeConversation(conv, onResumeConversation) },
        onTabSelected = onTabSelected,
    )
}

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onFilterSelect: (HistoryFilter) -> Unit,
    onViewDesign: (GeneratedGardenHistoryUi) -> Unit,
    onResumeConversation: (ConversationHistoryItem) -> Unit,
    onTabSelected: (BottomTab) -> Unit,
) {
    Scaffold(
        containerColor = RindawnCream,
        bottomBar = {
            AppBottomBar(
                selected = BottomTab.History,
                onSelect = onTabSelected,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Archive Header Card
                HistoryArchiveHeaderCard()

                RindawnLoadingBanner(
                    visible = state.isLoading,
                    message = "Memuat riwayat taman...",
                )

                // Filter Pills Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HistoryFilterPill(
                        label = stringResource(R.string.history_filter_all, state.totalCount),
                        selected = state.selectedFilter == HistoryFilter.ALL,
                        onClick = { onFilterSelect(HistoryFilter.ALL) },
                    )
                    HistoryFilterPill(
                        label = stringResource(R.string.history_filter_gardens, state.gardens.size),
                        selected = state.selectedFilter == HistoryFilter.GARDENS,
                        onClick = { onFilterSelect(HistoryFilter.GARDENS) },
                    )
                    HistoryFilterPill(
                        label = stringResource(R.string.history_filter_chats, state.conversations.size),
                        selected = state.selectedFilter == HistoryFilter.CHATS,
                        onClick = { onFilterSelect(HistoryFilter.CHATS) },
                    )
                }

                // 01 Generated Gardens
                if (state.showGardens) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HistorySectionTitle(
                            number = stringResource(R.string.history_sec1_num),
                            title = stringResource(R.string.history_sec1_title),
                        )
                        state.gardens.forEach { item ->
                            GeneratedGardenHistoryCard(
                                item = item,
                                onViewDesign = { onViewDesign(item) },
                            )
                        }
                    }
                }

                // 02 AI Conversations
                if (state.showChats) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HistorySectionTitle(
                            number = stringResource(R.string.history_sec2_num),
                            title = stringResource(R.string.history_sec2_title),
                        )
                        state.conversations.forEach { conv ->
                            AiConversationHistoryCard(
                                item = conv,
                                onResume = { onResumeConversation(conv) },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HistoryArchiveHeaderCard() {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = null,
                tint = RindawnHeadline,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(72.dp)
                    .alpha(0.14f),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.history_eyebrow),
                    color = RindawnSageLight,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 0.05.em,
                )
                Text(
                    text = stringResource(R.string.history_title),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                )
                Text(
                    text = stringResource(R.string.history_subtitle),
                    color = RindawnSageLight,
                    fontFamily = Poppins,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(end = 36.dp),
                )
            }
        }
    }
}

@Composable
private fun HistoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RindawnPlantCard else White,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) RindawnGreen.copy(alpha = 0.35f) else RindawnInputBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) RindawnGreen else RindawnInkSecondary,
            fontFamily = Poppins,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun HistorySectionTitle(
    number: String,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = number,
            color = RindawnGreen,
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Text(
            text = title,
            color = RindawnInk,
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun GeneratedGardenHistoryCard(
    item: GeneratedGardenHistoryUi,
    onViewDesign: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onViewDesign),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                if (!item.heroImageUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = item.heroImageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(RindawnGreen),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = RindawnHeadline,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        },
                        error = {
                            Image(
                                painter = painterResource(id = item.fallbackImageRes),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        },
                    )
                } else {
                    Image(
                        painter = painterResource(id = item.fallbackImageRes),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Top-right date pill
                Surface(
                    color = RindawnCream.copy(alpha = 0.94f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = item.dateLabel,
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = item.title,
                color = RindawnHeadline,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HistoryGardenTag(text = item.primaryTag)
                    HistoryGardenTag(text = item.secondaryTag)
                }

                Text(
                    text = stringResource(R.string.history_view_design),
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun HistoryGardenTag(text: String) {
    Surface(
        color = RindawnCream,
        shape = CircleShape,
    ) {
        Text(
            text = text,
            color = RindawnInk,
            fontFamily = Poppins,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AiConversationHistoryCard(
    item: ConversationHistoryItem,
    onResume: () -> Unit,
) {
    Surface(
        color = RindawnGreen,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = RindawnHeadline,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.title,
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "\"${item.botanistReply}\"",
                    color = RindawnSageLight,
                    fontFamily = Poppins,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.timestampLabel,
                    color = RindawnSageLight.copy(alpha = 0.78f),
                    fontFamily = Poppins,
                    fontSize = 11.sp,
                )
            }

            Button(
                onClick = onResume,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RindawnCream,
                    contentColor = RindawnInk,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.history_resume),
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 1180, showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    GardenPlannerTheme {
        HistoryScreen(
            state = HistoryUiState(),
            onFilterSelect = {},
            onViewDesign = {},
            onResumeConversation = {},
            onTabSelected = {},
        )
    }
}
