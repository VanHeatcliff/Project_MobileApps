package com.example.mobileapp.ui.screens.welcome

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnHeadline
import com.example.mobileapp.ui.theme.RindawnLogoText
import com.example.mobileapp.ui.theme.RindawnMutedText
import com.example.mobileapp.ui.theme.RindawnSubtitle

@Composable
fun WelcomeRoute(
    onStartNow: () -> Unit,
) {
    WelcomeScreen(onStartNow = onStartNow)
}

@Composable
fun WelcomeScreen(
    onStartNow: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RindawnGreen),
    ) {
        val screenHeight = maxHeight
        val isCompactWidth = maxWidth < 360.dp
        val isShortHeight = screenHeight < 640.dp
        val headlineSize = if (isCompactWidth) 32.sp else 40.sp
        val headlineLineHeight = if (isCompactWidth) 36.sp else 43.sp
        val heroImageHeight = when {
            isShortHeight -> 220.dp
            screenHeight > 860.dp -> 420.dp
            else -> 330.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = screenHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Hero Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(top = 12.dp),
            ) {
                // Top brand row
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.rindawn_logo),
                        contentDescription = stringResource(R.string.welcome_logo_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                    Text(
                        text = stringResource(R.string.welcome_brand),
                        color = RindawnLogoText,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        letterSpacing = (-0.025).em,
                    )
                }

                Spacer(modifier = Modifier.height(if (isShortHeight) 20.dp else 36.dp))

                // Headline and subtitle
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.welcome_title),
                        color = RindawnHeadline,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Bold,
                        fontSize = headlineSize,
                        lineHeight = headlineLineHeight,
                        letterSpacing = (-0.0105).em,
                    )
                    Text(
                        text = stringResource(R.string.welcome_subtitle),
                        color = RindawnSubtitle,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    )
                }

                Spacer(modifier = Modifier.height(if (isShortHeight) 16.dp else 24.dp))

                // Botanical hero image extending slightly behind the bottom sheet curve
                Image(
                    painter = painterResource(id = R.drawable.welcome_hero),
                    contentDescription = stringResource(R.string.welcome_hero_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroImageHeight)
                        .offset(y = 28.dp)
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)),
                )
            }

            // Bottom Action Sheet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true),
                color = RindawnCream,
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Button(
                            onClick = onStartNow,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RindawnGreen,
                                contentColor = RindawnCream,
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(18.dp),
                                    clip = false,
                                ),
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_start_now),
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
                                modifier = Modifier.size(14.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = stringResource(R.string.welcome_footer),
                            color = RindawnMutedText,
                            fontFamily = Poppins,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.01.em,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        StatusBarScrim()
    }
}

@Preview(name = "Small Phone", widthDp = 320, heightDp = 640, showBackground = true)
@Preview(name = "Standard Phone", widthDp = 390, heightDp = 772, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 1000, showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    GardenPlannerTheme {
        WelcomeScreen(onStartNow = {})
    }
}
