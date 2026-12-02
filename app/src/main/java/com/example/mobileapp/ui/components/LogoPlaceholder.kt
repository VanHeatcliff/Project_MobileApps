package com.example.mobileapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.ui.theme.InkDark
import com.example.mobileapp.ui.theme.InkMedium
import com.example.mobileapp.ui.theme.White

/**
 * Wireframe-style logo placeholder (box with a cross). Replace with the real logo asset when available.
 */
@Composable
fun LogoPlaceholder(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(White)
            .border(1.dp, InkMedium, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.dp.toPx()
            drawLine(InkMedium, Offset.Zero, Offset(this.size.width, this.size.height), stroke)
            drawLine(InkMedium, Offset(this.size.width, 0f), Offset(0f, this.size.height), stroke)
        }
        Text(
            text = stringResource(R.string.sign_in_logo_placeholder),
            style = MaterialTheme.typography.labelSmall,
            color = InkDark,
            modifier = Modifier
                .background(White)
                .border(1.dp, InkMedium)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}
