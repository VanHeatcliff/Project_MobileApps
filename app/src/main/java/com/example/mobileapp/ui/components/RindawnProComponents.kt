package com.example.mobileapp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mobileapp.R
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
import kotlinx.coroutines.delay

private enum class SubscriptionPlan { FREE, PRO }

private enum class ProDialogStep { SELECT_PLAN, CHECKOUT, PROCESSING, SUCCESS }

private enum class DemoPaymentMethod(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    QRIS("QRIS Instan", "GoPay, OVO, DANA, ShopeePay, Mobile Banking", Icons.Rounded.QrCode2),
    GOPAY("GoPay / E-Wallet", "Konfirmasi otomatis tanpa pindah aplikasi", Icons.Rounded.AccountBalanceWallet),
    BCA_VA("BCA Virtual Account", "VA: 8801 2026 0482 1930 • Verifikasi instan", Icons.Rounded.AccountBalance),
}

/**
 * Top-of-screen snackbar banner shown whenever the user's AI tokens reach 0,
 * offering an immediate shortcut to open the Rindawn Pro upgrade pop-up.
 */
@Composable
fun ZeroTokenUpgradeSnackbar(
    visible: Boolean,
    onUpgradeClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Surface(
            color = RindawnInk,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(RindawnGreen, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = RindawnHeadline,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Token AI kamu sudah habis (0)",
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                    Text(
                        text = "Upgrade ke Rindawn Pro untuk 15 token/hari.",
                        color = RindawnSageLight,
                        fontFamily = Poppins,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    )
                }

                Surface(
                    color = RindawnHeadline,
                    shape = CircleShape,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onUpgradeClick),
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

                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup",
                    tint = RindawnSageLight,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onDismiss),
                )
            }
        }
    }
}

/**
 * Rindawn Pro upgrade pop-up dengan alur simulasi checkout realistis untuk demo
 * (Pilih Paket -> Checkout QRIS/GoPay/VA -> Verifikasi Pembayaran -> Struk Lunas).
 */
@Composable
fun RindawnProDialog(
    currentTokens: Int,
    isPro: Boolean = false,
    onDismiss: () -> Unit,
    onUpgradeConfirmed: () -> Unit = {},
    onDowngradeConfirmed: () -> Unit = {},
) {
    var selectedPlan by remember { mutableStateOf(SubscriptionPlan.PRO) }
    var step by remember { mutableStateOf(ProDialogStep.SELECT_PLAN) }
    var selectedMethod by remember { mutableStateOf(DemoPaymentMethod.QRIS) }
    val transactionId = remember { "RDN-PRO-${(100000..999999).random()}" }

    // Saat masuk tahap PROCESSING, simulasi verifikasi payment gateway lalu panggil API simulasi_upgrade
    LaunchedEffect(step) {
        if (step == ProDialogStep.PROCESSING) {
            onUpgradeConfirmed()
            delay(1700L)
            step = ProDialogStep.SUCCESS
        }
    }

    Dialog(
        onDismissRequest = { if (step != ProDialogStep.PROCESSING) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = RindawnCream,
            shape = RoundedCornerShape(32.dp),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 440.dp),
        ) {
            AnimatedContent(
                targetState = step,
                label = "pro_checkout_step",
            ) { currentStep ->
                when (currentStep) {
                    ProDialogStep.SELECT_PLAN -> SelectPlanContent(
                        currentTokens = currentTokens,
                        isPro = isPro,
                        selectedPlan = selectedPlan,
                        onSelectPlan = { selectedPlan = it },
                        onDismiss = onDismiss,
                        onContinueToCheckout = { step = ProDialogStep.CHECKOUT },
                        onDowngrade = {
                            onDowngradeConfirmed()
                            onDismiss()
                        },
                    )

                    ProDialogStep.CHECKOUT -> DemoCheckoutContent(
                        selectedMethod = selectedMethod,
                        onSelectMethod = { selectedMethod = it },
                        onBack = { step = ProDialogStep.SELECT_PLAN },
                        onPayNow = { step = ProDialogStep.PROCESSING },
                    )

                    ProDialogStep.PROCESSING -> ProcessingPaymentContent(
                        method = selectedMethod,
                    )

                    ProDialogStep.SUCCESS -> PaymentSuccessContent(
                        transactionId = transactionId,
                        method = selectedMethod,
                        onDone = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectPlanContent(
    currentTokens: Int,
    isPro: Boolean,
    selectedPlan: SubscriptionPlan,
    onSelectPlan: (SubscriptionPlan) -> Unit,
    onDismiss: () -> Unit,
    onContinueToCheckout: () -> Unit,
    onDowngrade: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = RindawnInk,
                )
            }
            Text(
                text = "Rindawn Pro",
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Green Hero Card
        Surface(
            color = RindawnGreen,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = RindawnSageLight,
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = RindawnInk,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isPro) "PRO Aktif • $currentTokens Token AI" else "Saat ini: $currentTokens Token AI",
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        )
                    }
                }

                Text(
                    text = "Tumbuh Tanpa Batas",
                    color = RindawnHeadline,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Dapatkan 15 token generate & 30 prompt AI setiap hari untuk membuat visualisasi taman impianmu.",
                        color = RindawnCream.copy(alpha = 0.92f),
                        fontFamily = Poppins,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.pref_intro_plant),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, RindawnCream.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pilih Paketmu",
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            Text(
                text = "Bulanan",
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            )
        }

        PlanOptionCard(
            title = "Paket Gratis",
            badge = if (!isPro) "Paket Saat Ini" else "Standar",
            tokenHighlight = "3 Token AI / hari",
            priceAmount = null,
            pricePeriod = null,
            description = "6 prompt & 3 generate gambar taman per hari",
            selected = selectedPlan == SubscriptionPlan.FREE,
            onClick = { onSelectPlan(SubscriptionPlan.FREE) },
        )

        PlanOptionCard(
            title = "Paket Pro",
            badge = if (isPro) "Aktif" else "Paling Hemat",
            tokenHighlight = "15 Token AI / hari",
            priceAmount = "Rp 149.999",
            pricePeriod = "/ bulan",
            description = "30 prompt & 15 generate gambar taman HD per hari",
            selected = selectedPlan == SubscriptionPlan.PRO,
            onClick = { onSelectPlan(SubscriptionPlan.PRO) },
        )

        Button(
            onClick = {
                when {
                    selectedPlan == SubscriptionPlan.PRO && !isPro -> onContinueToCheckout()
                    selectedPlan == SubscriptionPlan.FREE && isPro -> onDowngrade()
                    else -> onDismiss()
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RindawnGreen,
                contentColor = RindawnCream,
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = when {
                    selectedPlan == SubscriptionPlan.PRO && !isPro -> "Lanjut ke Pembayaran — Rp 149.999"
                    selectedPlan == SubscriptionPlan.PRO && isPro -> "Paket Pro Sudah Aktif"
                    selectedPlan == SubscriptionPlan.FREE && isPro -> "Kembali ke Paket Gratis (Demo)"
                    else -> "Tetap di Paket Gratis"
                },
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Mungkin nanti",
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun DemoCheckoutContent(
    selectedMethod: DemoPaymentMethod,
    onSelectMethod: (DemoPaymentMethod) -> Unit,
    onBack: () -> Unit,
    onPayNow: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = RindawnInk,
                )
            }
            Text(
                text = "Checkout Pro",
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Order Summary Card
        Surface(
            color = White,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RindawnInputBorder),
            modifier = Modifier.fillMaxWidth(),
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
                    Text(
                        text = "Rindawn Pro (1 Bulan)",
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "Rp 149.999",
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Biaya layanan",
                        color = RindawnInkSecondary,
                        fontFamily = Poppins,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "Rp 0",
                        color = RindawnGreen,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                }
                HorizontalDivider(color = RindawnInputBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Total Bayar",
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "Rp 149.999",
                        color = RindawnGreen,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }

        Text(
            text = "Metode Pembayaran",
            color = RindawnInk,
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DemoPaymentMethod.entries.forEach { method ->
                val isSelected = method == selectedMethod
                Surface(
                    color = if (isSelected) RindawnPlantCard else White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) RindawnGreen else RindawnInputBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectMethod(method) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(if (isSelected) RindawnGreen else RindawnPlantCard, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = method.icon,
                                contentDescription = null,
                                tint = if (isSelected) RindawnCream else RindawnGreen,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = method.label,
                                color = RindawnInk,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = method.subtitle,
                                color = RindawnInkSecondary,
                                fontFamily = Poppins,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(RindawnGreen, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = RindawnCream,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual QRIS preview card when QRIS is selected
        if (selectedMethod == DemoPaymentMethod.QRIS) {
            Surface(
                color = White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RindawnInputBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SimulatedQrCode(modifier = Modifier.size(74.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "QRIS Rindawn Official",
                            color = RindawnInk,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "NMID: ID202604821930 • Klik tombol di bawah untuk menyelesaikan pembayaran.",
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        }

        // Demo notice pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Simulasi Demo • Tidak memotong saldo asli",
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontSize = 11.sp,
            )
        }

        Button(
            onClick = onPayNow,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RindawnGreen,
                contentColor = RindawnCream,
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Bayar Sekarang — Rp 149.999",
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun ProcessingPaymentContent(method: DemoPaymentMethod) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator(
            color = RindawnGreen,
            trackColor = RindawnPlantCard,
            strokeWidth = 4.dp,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = "Memverifikasi Pembayaran...",
            color = RindawnInk,
            fontFamily = Poppins,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Menghubungkan ke ${method.label} dan mengaktifkan paket Rindawn Pro untuk akunmu.",
            color = RindawnInkSecondary,
            fontFamily = Poppins,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PaymentSuccessContent(
    transactionId: String,
    method: DemoPaymentMethod,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .background(RindawnPlantCard, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(42.dp),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Pembayaran Berhasil!",
                color = RindawnInk,
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            Text(
                text = "Selamat! Rindawn Pro kini aktif di akunmu.",
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }

        // Digital Receipt Card
        Surface(
            color = White,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RindawnInputBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReceiptRow("No. Transaksi", transactionId)
                ReceiptRow("Paket", "Rindawn Pro (Bulanan)")
                ReceiptRow("Metode", method.label)
                ReceiptRow("Kuota Baru", "15 Generate & 30 Prompt / hari", highlight = true)
                HorizontalDivider(color = RindawnInputBorder)
                ReceiptRow("Total Dibayar", "Rp 149.999 • LUNAS", highlight = true)
            }
        }

        Button(
            onClick = onDone,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RindawnGreen,
                contentColor = RindawnCream,
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                text = "Mulai Desain dengan Pro",
                fontFamily = Poppins,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = RindawnInkSecondary,
            fontFamily = Poppins,
            fontSize = 12.sp,
        )
        Text(
            text = value,
            color = if (highlight) RindawnGreen else RindawnInk,
            fontFamily = Poppins,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 12.sp,
        )
    }
}

/** Pola QR dekoratif bergaya QRIS untuk kebutuhan simulasi demo checkout. */
@Composable
private fun SimulatedQrCode(modifier: Modifier = Modifier) {
    val pattern = remember {
        listOf(
            "1111101011111",
            "1000100110001",
            "1010101010101",
            "1000101110001",
            "1111101011111",
            "0000001000000",
            "1011010110101",
            "0100110011010",
            "1111101101011",
            "1000100110100",
            "1010101011011",
            "1000101100101",
            "1111101011010",
        )
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(White)
            .border(1.dp, RindawnInputBorder, RoundedCornerShape(10.dp))
            .padding(6.dp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val grid = pattern.size
            val cell = size.width / grid
            pattern.forEachIndexed { row, line ->
                line.forEachIndexed { col, ch ->
                    if (ch == '1') {
                        drawRect(
                            color = RindawnInk,
                            topLeft = Offset(col * cell, row * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    badge: String,
    tokenHighlight: String,
    priceAmount: String?,
    pricePeriod: String?,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RindawnPlantCard else White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) RindawnGreen else RindawnInputBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        color = RindawnInk,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Surface(
                        color = RindawnSageLight,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = badge,
                            color = RindawnInkSecondary,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(RindawnGreen, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = RindawnCream,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .border(1.5.dp, RindawnInkSecondary.copy(alpha = 0.5f), CircleShape),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tokenHighlight,
                    color = RindawnGreen,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                if (priceAmount != null && pricePeriod != null) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = RindawnInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)) {
                                append(priceAmount)
                            }
                            withStyle(SpanStyle(color = RindawnInkSecondary, fontWeight = FontWeight.Normal, fontSize = 11.sp)) {
                                append(pricePeriod)
                            }
                        },
                        fontFamily = Poppins,
                    )
                }
            }

            Text(
                text = description,
                color = RindawnInkSecondary,
                fontFamily = Poppins,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RindawnProDialogPreview() {
    GardenPlannerTheme {
        RindawnProDialog(currentTokens = 2, onDismiss = {})
    }
}
