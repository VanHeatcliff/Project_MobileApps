package com.example.mobileapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mobileapp.data.remote.dto.PlantDetailDto
import com.example.mobileapp.data.remote.dto.PlantSellerDto
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary
import com.example.mobileapp.ui.theme.RindawnInputBorder
import com.example.mobileapp.ui.theme.RindawnPlantCard
import com.example.mobileapp.ui.theme.RindawnSageLight
import com.example.mobileapp.ui.theme.White
import java.text.NumberFormat
import java.util.Locale

sealed interface PlantDetailPopupState {
    data object Loading : PlantDetailPopupState
    data class Loaded(val detail: PlantDetailDto) : PlantDetailPopupState
    data class Error(val message: String) : PlantDetailPopupState
}

/**
 * Pop-up Detail Tanaman (prioritas Bahasa Indonesia):
 * foto penuh `/foto/`, nama lokal & ilmiah, kondisi cahaya/air/perawatan,
 * panduan cara rawat, dimensi, media tanam, ketahanan, peringatan keamanan,
 * estimasi harga Rp, serta daftar penjual dari `daftar_penjual(plant_id)`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlantDetailPopupDialog(
    popupState: PlantDetailPopupState,
    onDismiss: () -> Unit,
    onToggleAdd: (String) -> Unit,
    onContactSeller: (seller: PlantSellerDto, plantId: String) -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 440.dp),
        ) {
            when (popupState) {
                PlantDetailPopupState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 44.dp),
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
                            text = "Memuat detail tanaman...",
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontSize = 13.sp,
                        )
                    }
                }

                is PlantDetailPopupState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Gagal Memuat Detail",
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
                            Text("Tutup", fontFamily = Poppins, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                is PlantDetailPopupState.Loaded -> {
                    val p = popupState.detail
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        // Foto Penuh (/foto/) + Badge Kategori + Tombol Tutup
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                        ) {
                            RindawnRemoteImage(
                                url = p.imageUrl,
                                contentDescription = p.name,
                                fallbackRes = null,
                                onDark = true,
                                modifier = Modifier.fillMaxSize(),
                            )

                            Surface(
                                color = RindawnCream.copy(alpha = 0.92f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = p.categoryLabel,
                                    color = RindawnGreen,
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Nama Lokal + Nama Ilmiah + Estimasi Harga
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = p.name,
                                    color = RindawnInk,
                                    fontFamily = Poppins,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp,
                                )
                                if (!p.scientificName.isNullOrBlank()) {
                                    Text(
                                        text = p.scientificName,
                                        color = RindawnInkSecondary,
                                        fontFamily = Poppins,
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 12.sp,
                                    )
                                }
                                val priceText = formatPriceRange(p.priceMinIdr, p.priceMaxIdr)
                                if (priceText != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Estimasi harga: $priceText",
                                        color = RindawnGreen,
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }

                            // 3 Kondisi Utama (Cahaya, Air, Perawatan)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ConditionChip(Icons.Rounded.WbSunny, p.lightLabel, Modifier.weight(1f))
                                ConditionChip(Icons.Rounded.WaterDrop, p.waterLabel, Modifier.weight(1f))
                                ConditionChip(Icons.Rounded.Eco, p.careLabel, Modifier.weight(1f))
                            }

                            // Deskripsi Singkat
                            if (p.description.isNotBlank()) {
                                Text(
                                    text = p.description,
                                    color = RindawnInk,
                                    fontFamily = Poppins,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                )
                            }

                            // Peringatan Keamanan / Ramah Anak & Hewan
                            SafetyBanner(isSafe = p.isSafe, warnings = p.safetyWarnings)

                            // Panduan Cara Merawat
                            if (!p.careGuide.isNullOrBlank()) {
                                SectionBlock(title = "Cara Perawatan") {
                                    Text(
                                        text = p.careGuide,
                                        color = RindawnInkSecondary,
                                        fontFamily = Poppins,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                    )
                                }
                            }

                            // Dimensi & Karakteristik
                            val specs = buildList {
                                p.matureHeightCm?.let { add("Tinggi dewasa" to "$it cm") }
                                p.canopyWidthCm?.let { add("Lebar tajuk" to "$it cm") }
                                p.spacingCm?.let { add("Jarak tanam" to "$it cm") }
                                p.climateLabel?.let { add("Iklim cocok" to it) }
                                p.growthSpeedLabel?.let { add("Pertumbuhan" to it) }
                            }
                            if (specs.isNotEmpty()) {
                                SectionBlock(title = "Spesifikasi Tanaman") {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        specs.forEach { (k, v) ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(k, color = RindawnInkSecondary, fontFamily = Poppins, fontSize = 12.sp)
                                                Text(v, color = RindawnInk, fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Media Tanam & Ketahanan
                            val extraTags = (p.plantingMedia + p.resilience).distinct()
                            if (extraTags.isNotEmpty()) {
                                SectionBlock(title = "Media Tanam & Ketahanan") {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        extraTags.forEach { tag ->
                                            Surface(color = RindawnSageLight, shape = CircleShape) {
                                                Text(
                                                    text = tag,
                                                    color = RindawnInk,
                                                    fontFamily = Poppins,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Daftar Penjual Tanaman Ini (daftar_penjual)
                            if (p.sellers.isNotEmpty()) {
                                HorizontalDivider(color = RindawnInputBorder)
                                SectionBlock(title = "Tersedia di Penyedia Tanaman (${p.sellers.size})") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        p.sellers.take(4).forEach { seller ->
                                            PlantSellerRow(
                                                seller = seller,
                                                onContact = { onContactSeller(seller, p.id) },
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Action Buttons: Tutup & Tambah ke Taman
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RindawnInputBorder),
                                    modifier = Modifier
                                        .weight(0.9f)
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
                                    onClick = { onToggleAdd(p.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (p.isAdded) RindawnPlantCard else RindawnGreen,
                                        contentColor = if (p.isAdded) RindawnGreen else RindawnCream,
                                    ),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(46.dp),
                                ) {
                                    Icon(
                                        imageVector = if (p.isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (p.isAdded) "Sudah di Taman" else "Tambah ke Taman",
                                        fontFamily = Poppins,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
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
private fun ConditionChip(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, RindawnInputBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = RindawnGreen, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SafetyBanner(isSafe: Boolean, warnings: List<String>) {
    val bgColor = if (isSafe) RindawnPlantCard else Color(0xFFFFF3E0)
    val contentColor = if (isSafe) RindawnGreen else Color(0xFFB45309)
    val icon = if (isSafe) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber
    val text = if (isSafe) {
        "Aman untuk anak-anak & hewan peliharaan"
    } else {
        warnings.joinToString(" • ")
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                color = contentColor,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun SectionBlock(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = RindawnInk,
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        content()
    }
}

@Composable
private fun PlantSellerRow(
    seller: PlantSellerDto,
    onContact: () -> Unit,
) {
    Surface(
        color = White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, RindawnInputBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = seller.name,
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = formatRupiah(seller.priceIdr) + "/${seller.unit}",
                        color = RindawnGreen,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                    Text("•", color = RindawnInkSecondary, fontSize = 11.sp)
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = RindawnGreen, modifier = Modifier.size(12.dp))
                    Text(
                        text = seller.rating,
                        color = RindawnInkSecondary,
                        fontFamily = Poppins,
                        fontSize = 11.sp,
                    )
                    Text("• Stok ${seller.stock}", color = RindawnInkSecondary, fontFamily = Poppins, fontSize = 11.sp)
                }
            }

            Button(
                onClick = onContact,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RindawnGreen,
                    contentColor = RindawnCream,
                ),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Rounded.MailOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Beli", fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            }
        }
    }
}

private fun formatRupiah(amount: Int): String {
    val nf = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp ${nf.format(amount)}"
}

private fun formatPriceRange(min: Int?, max: Int?): String? = when {
    min != null && max != null -> "${formatRupiah(min)} – ${formatRupiah(max)}"
    min != null -> "Mulai ${formatRupiah(min)}"
    else -> null
}
