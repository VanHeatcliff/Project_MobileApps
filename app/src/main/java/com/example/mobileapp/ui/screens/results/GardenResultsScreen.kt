package com.example.mobileapp.ui.screens.results

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.ui.components.AppBottomBar
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.components.EmptyStateMessage
import com.example.mobileapp.ui.components.IncludedPlantSkeleton
import com.example.mobileapp.ui.components.ListRowSkeleton
import com.example.mobileapp.ui.components.ParagraphSkeleton
import com.example.mobileapp.ui.components.PlantDetailPopupDialog
import com.example.mobileapp.ui.components.RindawnRemoteImage
import com.example.mobileapp.ui.components.SkeletonBlock
import com.example.mobileapp.ui.components.SkeletonLine
import com.example.mobileapp.ui.components.StatusBarScrim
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GardenResultsRoute(
    onTabSelected: (BottomTab) -> Unit,
    onRegenerate: () -> Unit,
    onViewPlantDetails: () -> Unit,
    viewModel: GardenResultsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }

    GardenResultsScreen(
        state = state,
        isDownloading = isDownloading,
        onDownloadImage = {
            if (!isDownloading) {
                isDownloading = true
                scope.launch {
                    val saved = saveGardenImageToGallery(
                        context = context,
                        imageUrl = state.heroImageUrl,
                        title = state.title,
                    )
                    isDownloading = false
                    Toast.makeText(
                        context,
                        if (saved) "Gambar berhasil disimpan ke Galeri" else "Gagal menyimpan gambar",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        },
        onToggleSave = viewModel::onToggleSave,
        onSelectHistoryDesign = viewModel::onSelectHistoryDesign,
        onOpenPlantDetail = viewModel::onOpenPlantDetail,
        onDismissPlantDetail = viewModel::onDismissPlantDetail,
        onToggleAddPlant = viewModel::onToggleAddPlant,
        onContactSellerFromDetail = { seller, plantId ->
            viewModel.onContactSellerFromDetail(seller, plantId) { url ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
        },
        onCheckPartners = viewModel::onCheckPartners,
        onDismissSellers = viewModel::onDismissSellers,
        onOpenSeller = { seller ->
            if (!seller.productUrl.isNullOrBlank()) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(seller.productUrl))) }
            } else {
                viewModel.onContactSeller(seller.id) { url ->
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }
            }
        },
        onRegenerate = onRegenerate,
        onViewPlantDetails = onViewPlantDetails,
        onTabSelected = onTabSelected,
    )
}

private suspend fun saveGardenImageToGallery(
    context: Context,
    imageUrl: String?,
    title: String,
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap: Bitmap = if (!imageUrl.isNullOrBlank()) {
            URL(imageUrl).openStream().use { BitmapFactory.decodeStream(it) }
                ?: return@runCatching false
        } else {
            BitmapFactory.decodeResource(context.resources, R.drawable.design_result_hero)
                ?: return@runCatching false
        }
        val safeName = title.replace(Regex("[^A-Za-z0-9]+"), "_").take(30).ifBlank { "Rindawn_Garden" }
        val filename = "${safeName}_${System.currentTimeMillis()}.jpg"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Rindawn")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@runCatching false
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        } ?: return@runCatching false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}

@Composable
fun GardenResultsScreen(
    state: GardenResultsUiState,
    isDownloading: Boolean = false,
    onDownloadImage: () -> Unit = {},
    onToggleSave: () -> Unit,
    onSelectHistoryDesign: (String) -> Unit = {},
    onOpenPlantDetail: (RecommendedPlantUi) -> Unit = {},
    onDismissPlantDetail: () -> Unit = {},
    onToggleAddPlant: (String) -> Unit = {},
    onContactSellerFromDetail: (PlantSellerDto, String) -> Unit = { _, _ -> },
    onCheckPartners: (RecommendedPlantUi) -> Unit = {},
    onDismissSellers: () -> Unit = {},
    onOpenSeller: (PlantSellerDto) -> Unit = {},
    onRegenerate: () -> Unit,
    onViewPlantDetails: () -> Unit,
    onTabSelected: (BottomTab) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = RindawnCream,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Green Hero Card matching the new Garden Design Results layout
            Surface(
                color = RindawnGreen,
                shape = RoundedCornerShape(bottomEnd = 44.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Title & Subtitle at the top (skeleton saat data asli belum masuk)
                        if (state.showSkeleton) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SkeletonLine(width = 240.dp, height = 26.dp, onDark = true)
                                ParagraphSkeleton(lines = 2, onDark = true)
                            }
                        } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = state.title.replace("\n", " ").ifBlank { "Belum ada desain taman" },
                                color = RindawnHeadline,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                letterSpacing = (-0.012).em,
                            )
                            Text(
                                text = state.subtitle.ifBlank {
                                    "Ceritakan taman impianmu di tab Desainer untuk membuat desain pertama."
                                },
                                color = RindawnSageLight,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                            )
                        }

                        // Rounded Garden AI Photo Card with top-left AI Curated Design pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        ) {
                            if (state.showSkeleton) {
                                SkeletonBlock(Modifier.fillMaxSize(), RoundedCornerShape(24.dp), onDark = true)
                            } else {
                                RindawnRemoteImage(
                                    url = state.heroImageUrl,
                                    contentDescription = state.title,
                                    onDark = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Surface(
                                color = RindawnCream.copy(alpha = 0.92f),
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = RindawnGreen,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.results_badge),
                                        color = RindawnInk,
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                        }

                        // Full-width translucent Download Image button
                        OutlinedButton(
                            onClick = onDownloadImage,
                            enabled = !isDownloading,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, RindawnSageLight.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = RindawnCream,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            if (isDownloading) {
                                CircularProgressIndicator(
                                    color = RindawnCream,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Menyimpan gambar...",
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unduh Gambar",
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                            }
                        }

                        // Regenerate Design (left) + Save to My Garden (right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = onRegenerate,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = RindawnCream,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.results_regenerate),
                                    color = RindawnCream,
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Button(
                                onClick = onToggleSave,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RindawnCream,
                                    contentColor = RindawnGreen,
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.height(46.dp),
                            ) {
                                Icon(
                                    imageVector = if (state.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(if (state.isSaved) R.string.results_saved else R.string.results_save),
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Botanical Palette / Included Plants
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.results_palette_eyebrow),
                            color = RindawnGreen,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.04.em,
                        )
                        Text(
                            text = stringResource(R.string.results_palette_title),
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.01).em,
                        )
                    }

                    Surface(
                        color = RindawnSageLight,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onViewPlantDetails),
                    ) {
                        Text(
                            text = stringResource(R.string.results_species_count, state.plants.size),
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 0.04.em,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        state.showSkeleton -> repeat(3) { IncludedPlantSkeleton() }
                        state.plants.isEmpty() -> EmptyStateMessage("Belum ada tanaman pada desain ini.")
                        else -> state.plants.forEach { plant ->
                            IncludedPlantCard(
                                plant = plant,
                                onCheckPartners = { onCheckPartners(plant) },
                                onSeeDetails = { onOpenPlantDetail(plant) },
                            )
                        }
                    }
                }

                if (state.savedHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "RIWAYAT TERSIMPAN",
                            color = RindawnGreen,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 0.04.em,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            state.savedHistory.forEach { item ->
                                val isCurrent = item.designId == state.designId
                                Surface(
                                    color = if (isCurrent) RindawnGreen else RindawnPlantCard,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectHistoryDesign(item.designId) },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RindawnRemoteImage(
                                            url = item.heroImageUrl,
                                            contentDescription = item.title,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(76.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                        Text(
                                            text = item.title.replace("\n", " "),
                                            color = if (isCurrent) RindawnHeadline else RindawnInk,
                                            fontFamily = Poppins,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = item.styleTag,
                                            color = if (isCurrent) RindawnSageLight else RindawnInkSecondary,
                                            fontFamily = Poppins,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
    StatusBarScrim()
    }

    state.plantDetailPopup?.let { popupState ->
        PlantDetailPopupDialog(
            popupState = popupState,
            onDismiss = onDismissPlantDetail,
            onToggleAdd = onToggleAddPlant,
            onContactSeller = onContactSellerFromDetail,
        )
    }

    state.plantSellersModal?.let { sellersModal ->
        PlantSellersDialog(
            modal = sellersModal,
            onDismiss = onDismissSellers,
            onOpenSeller = onOpenSeller,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IncludedPlantCard(
    plant: RecommendedPlantUi,
    onCheckPartners: () -> Unit = {},
    onSeeDetails: () -> Unit = {},
) {
    Surface(
        color = RindawnPlantCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSeeDetails),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RindawnRemoteImage(
                    url = plant.imageUrl,
                    contentDescription = plant.name,
                    fallbackRes = plant.imageRes,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(RindawnGreen, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = plant.number,
                                color = RindawnCream,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                            )
                        }
                        Text(
                            text = plant.name,
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = plant.description,
                        color = RindawnInkSecondary,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        letterSpacing = 0.01.em,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Kondisi cahaya & air di baris sendiri (FlowRow) agar tidak pernah terpotong per huruf
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlantMetaItem(icon = Icons.Rounded.WbTwilight, label = plant.lightLabel)
                PlantMetaItem(icon = Icons.Rounded.WaterDrop, label = plant.waterLabel)
            }

            // Baris aksi rapi: Lihat detail (kiri) & Cek Mitra (kanan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Lihat detail \u2192",
                    color = RindawnGreen,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeDetails)
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                )

                Surface(
                    color = RindawnGreen,
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onCheckPartners),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = RindawnCream,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Cek Mitra",
                            color = RindawnCream,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantDetailDialog(
    detail: PlantDetailModalUi,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = RindawnCream,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Detail Tanaman",
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = RindawnInkSecondary,
                        )
                    }
                }

                // Full plant image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp)),
                ) {
                    if (detail.isLoading && detail.imageUrl.isNullOrBlank()) {
                        SkeletonBlock(Modifier.fillMaxSize(), RoundedCornerShape(18.dp))
                    } else {
                        RindawnRemoteImage(
                            url = detail.imageUrl,
                            contentDescription = detail.name,
                            fallbackRes = detail.imageRes,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                if (detail.isLoading) {
                    ParagraphSkeleton(lines = 3)
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = detail.name,
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                    val subNames = listOfNotNull(
                        detail.localName?.takeIf { it.isNotBlank() && !it.equals(detail.name, ignoreCase = true) },
                        detail.scientificName?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")
                    if (subNames.isNotBlank()) {
                        Text(
                            text = subNames,
                            color = RindawnGreen,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }
                }

                Text(
                    text = detail.description,
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )

                detail.priceRangeText?.let { price ->
                    Surface(
                        color = RindawnPlantCard,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "Estimasi harga: $price",
                            color = RindawnGreen,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                // Cara Perawatan
                Surface(
                    color = White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RindawnInputBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Cara Perawatan",
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        CareInfoRow(
                            icon = Icons.Rounded.WbTwilight,
                            label = "Pencahayaan",
                            value = detail.lightLabel,
                        )
                        CareInfoRow(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Penyiraman",
                            value = detail.waterLabel,
                        )
                        CareInfoRow(
                            icon = Icons.Rounded.Eco,
                            label = "Tingkat Perawatan",
                            value = detail.careLabel,
                        )
                    }
                }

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
                        text = "Tutup",
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CareInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(RindawnPlantCard, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(15.dp),
            )
        }
        Column {
            Text(
                text = label,
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontSize = 11.sp,
            )
            Text(
                text = value,
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun PlantSellersDialog(
    modal: PlantSellersModalUi,
    onDismiss: () -> Unit,
    onOpenSeller: (PlantSellerDto) -> Unit,
) {
    val rupiah = remember { NumberFormat.getNumberInstance(Locale("id", "ID")) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = RindawnCream,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ketersediaan Mitra",
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        )
                        Text(
                            text = modal.plantName,
                            color = RindawnGreen,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = RindawnInkSecondary,
                        )
                    }
                }

                when {
                    modal.isLoading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            repeat(3) { ListRowSkeleton() }
                        }
                    }

                    modal.errorMessage != null -> {
                        Text(
                            text = modal.errorMessage,
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontSize = 13.sp,
                        )
                    }

                    modal.sellers.isEmpty() -> {
                        Surface(
                            color = RindawnPlantCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Belum ada mitra yang mencantumkan stok untuk tanaman ini di database.",
                                color = RindawnInkSecondary,
                                fontFamily = Poppins,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            modal.sellers.forEach { seller ->
                                Surface(
                                    color = White,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, RindawnInputBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = seller.name,
                                                color = RindawnInk,
                                                fontFamily = Poppins,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = RindawnGreen,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = seller.rating,
                                                    color = RindawnInk,
                                                    fontFamily = Poppins,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                )
                                            }
                                        }

                                        if (!seller.badge.isNullOrBlank() || seller.statusMitra == "paid") {
                                            Surface(
                                                color = RindawnHeadline,
                                                shape = CircleShape,
                                            ) {
                                                Text(
                                                    text = seller.badge?.takeIf { it.isNotBlank() } ?: "Recommended by us",
                                                    color = RindawnInk,
                                                    fontFamily = Poppins,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }

                                        if (!seller.address.isNullOrBlank()) {
                                            Text(
                                                text = seller.address,
                                                color = RindawnInkSecondary,
                                                fontFamily = Poppins,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Rp ${rupiah.format(seller.priceIdr)} / ${seller.unit}",
                                                    color = RindawnGreen,
                                                    fontFamily = Poppins,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                )
                                                Text(
                                                    text = if (seller.stock > 0) "Stok tersedia: ${seller.stock}" else "Pre-order",
                                                    color = RindawnInkSecondary,
                                                    fontFamily = Poppins,
                                                    fontSize = 11.sp,
                                                )
                                            }

                                            Button(
                                                onClick = { onOpenSeller(seller) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RindawnGreen,
                                                    contentColor = RindawnCream,
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                modifier = Modifier.height(34.dp),
                                            ) {
                                                Text(
                                                    text = if (!seller.productUrl.isNullOrBlank()) "Lihat Toko" else "Hubungi",
                                                    fontFamily = Poppins,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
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
        }
    }
}

@Composable
private fun PlantMetaItem(
    icon: ImageVector,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RindawnGreen,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            color = RindawnGreen,
            fontFamily = Poppins,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.04.em,
        )
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 1180, showBackground = true)
@Composable
private fun GardenResultsPreview() {
    GardenPlannerTheme {
        GardenResultsScreen(
            state = previewGardenResultsState(),
            onToggleSave = {},
            onRegenerate = {},
            onViewPlantDetails = {},
            onTabSelected = {},
        )
    }
}
