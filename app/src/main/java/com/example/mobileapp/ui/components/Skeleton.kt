package com.example.mobileapp.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnPlantCard

/* ------------------------------------------------------------------------- */
/*  Shimmer primitives                                                       */
/* ------------------------------------------------------------------------- */

private val LightBase = Color(0xFFE3E8DA)
private val LightHighlight = Color(0xFFF4F6EE)
private val DarkBase = Color(0xFF6A9070)
private val DarkHighlight = Color(0xFF86A98B)

/**
 * Animated shimmer fill. Use [onDark] = true when the skeleton sits on a
 * Rindawn green surface so the tone stays subtle.
 */
fun Modifier.shimmer(onDark: Boolean = false): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress = transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerProgress",
    )
    val base = if (onDark) DarkBase else LightBase
    val highlight = if (onDark) DarkHighlight else LightHighlight
    this.drawBehind {
        val width = size.width.coerceAtLeast(1f)
        val start = width * progress.value
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(start - width * 0.6f, 0f),
                end = Offset(start, size.height),
            ),
        )
    }
}

/** A single rounded placeholder block with shimmer. */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    onDark: Boolean = false,
) {
    Box(modifier = modifier.clip(shape).shimmer(onDark))
}

/** Text-line placeholder. */
@Composable
fun SkeletonLine(
    width: Dp? = null,
    height: Dp = 12.dp,
    onDark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val base = if (width != null) modifier.width(width) else modifier.fillMaxWidth()
    SkeletonBlock(modifier = base.height(height), shape = RoundedCornerShape(99.dp), onDark = onDark)
}

/* ------------------------------------------------------------------------- */
/*  Status bar protection                                                     */
/* ------------------------------------------------------------------------- */

/**
 * Solid strip drawn behind the transparent status bar so scrolled content
 * never collides with the clock / battery icons. Place it as the LAST child
 * of the screen's root Box so it stays on top.
 */
@Composable
fun StatusBarScrim(
    modifier: Modifier = Modifier,
    color: Color = RindawnGreen,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(color),
    )
}

/* ------------------------------------------------------------------------- */
/*  Remote image with skeleton loading                                        */
/* ------------------------------------------------------------------------- */

/**
 * Loads [url] with a shimmer skeleton while downloading. When the URL is
 * missing/failed it shows [fallbackRes] (only used by previews / sample data)
 * or a neutral leaf placeholder — never a stale dummy photo for real data.
 */
@Composable
fun RindawnRemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @DrawableRes fallbackRes: Int? = null,
    onDark: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (url.isNullOrBlank()) {
        ImageFallback(fallbackRes, contentDescription, modifier, onDark, contentScale)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        loading = { Box(Modifier.fillMaxSize().shimmer(onDark)) },
        error = { ImageFallback(null, contentDescription, Modifier.fillMaxSize(), onDark, contentScale) },
    )
}

@Composable
private fun ImageFallback(
    @DrawableRes fallbackRes: Int?,
    contentDescription: String?,
    modifier: Modifier,
    onDark: Boolean,
    contentScale: ContentScale,
) {
    if (fallbackRes != null) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(if (onDark) DarkBase else RindawnPlantCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = contentDescription,
                tint = if (onDark) DarkHighlight else RindawnGreen.copy(alpha = 0.45f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/* ------------------------------------------------------------------------- */
/*  Screen-specific skeleton presets                                          */
/* ------------------------------------------------------------------------- */

/** Mirrors the green plant recommendation card (Tanaman tab). */
@Composable
fun PlantCardSkeleton(modifier: Modifier = Modifier) {
    Surface(color = RindawnGreen, shape = RoundedCornerShape(24.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SkeletonBlock(Modifier.size(width = 80.dp, height = 96.dp), RoundedCornerShape(18.dp), onDark = true)
                Column(
                    modifier = Modifier.weight(1f).padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonLine(width = 64.dp, height = 10.dp, onDark = true)
                    SkeletonLine(width = 140.dp, height = 18.dp, onDark = true)
                    SkeletonLine(height = 10.dp, onDark = true)
                    SkeletonLine(width = 110.dp, height = 10.dp, onDark = true)
                }
                SkeletonBlock(Modifier.size(44.dp), RoundedCornerShape(14.dp), onDark = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { SkeletonLine(width = 72.dp, height = 20.dp, onDark = true) }
            }
        }
    }
}

/** Mirrors the large partner card with photo + 2 buttons (Mitra tab). */
@Composable
fun PartnerCardSkeleton(modifier: Modifier = Modifier) {
    Surface(color = RindawnGreen, shape = RoundedCornerShape(24.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                RoundedCornerShape(18.dp),
                onDark = true,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonLine(width = 160.dp, height = 18.dp, onDark = true)
                SkeletonLine(width = 70.dp, height = 18.dp, onDark = true)
            }
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SkeletonLine(height = 10.dp, onDark = true)
                SkeletonLine(width = 180.dp, height = 10.dp, onDark = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBlock(Modifier.weight(1f).height(44.dp), RoundedCornerShape(14.dp), onDark = true)
                SkeletonBlock(Modifier.weight(1f).height(44.dp), RoundedCornerShape(14.dp), onDark = true)
            }
        }
    }
}

/** Mirrors a generated garden card in Riwayat. */
@Composable
fun HistoryGardenSkeleton(modifier: Modifier = Modifier) = PartnerCardSkeleton(modifier)

/** Mirrors an AI conversation row in Riwayat. */
@Composable
fun ConversationSkeleton(modifier: Modifier = Modifier) {
    Surface(color = RindawnGreen, shape = RoundedCornerShape(20.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonLine(width = 170.dp, height = 16.dp, onDark = true)
                SkeletonLine(height = 10.dp, onDark = true)
                SkeletonLine(width = 60.dp, height = 10.dp, onDark = true)
            }
            SkeletonLine(width = 72.dp, height = 30.dp, onDark = true)
        }
    }
}

/** Mirrors the light "Included Plants" row on Garden Results. */
@Composable
fun IncludedPlantSkeleton(modifier: Modifier = Modifier) {
    Surface(color = RindawnPlantCard, shape = RoundedCornerShape(20.dp), modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SkeletonBlock(Modifier.size(64.dp), RoundedCornerShape(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonLine(width = 130.dp, height = 16.dp)
                SkeletonLine(height = 10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonLine(width = 64.dp, height = 10.dp)
                    SkeletonLine(width = 52.dp, height = 10.dp)
                }
            }
        }
    }
}

/** Generic list row skeleton (avatar + 2 lines), e.g. seller list in dialogs. */
@Composable
fun ListRowSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBlock(Modifier.size(44.dp), CircleShape)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(width = 150.dp, height = 14.dp)
            SkeletonLine(height = 10.dp)
        }
    }
}

/** Friendly empty / error message shown when loading finished without data. */
@Composable
fun EmptyStateMessage(text: String, modifier: Modifier = Modifier) {
    Surface(color = RindawnPlantCard, shape = RoundedCornerShape(20.dp), modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Eco,
                contentDescription = null,
                tint = RindawnGreen,
                modifier = Modifier.size(28.dp),
            )
            androidx.compose.material3.Text(
                text = text,
                color = com.example.mobileapp.ui.theme.RindawnInkSecondary,
                fontFamily = com.example.mobileapp.ui.theme.Poppins,
                fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/** Paragraph skeleton (n lines, last one shorter). */
@Composable
fun ParagraphSkeleton(lines: Int = 3, onDark: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(lines) { i ->
            if (i == lines - 1) SkeletonLine(width = 140.dp, height = 10.dp, onDark = onDark)
            else SkeletonLine(height = 10.dp, onDark = onDark)
        }
    }
}
