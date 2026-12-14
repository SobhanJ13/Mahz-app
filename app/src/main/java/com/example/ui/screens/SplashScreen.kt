package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedCyan
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun SplashScreen(onSkip: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val brandAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        brandAlpha.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2100, easing = FastOutSlowInEasing))
    }

    val pulse = rememberInfiniteTransition(label = "ledPulse")
    val cyanGlow by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "cyan"
    )
    val amberGlow by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "amber"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF04060A), Color(0xFF090E18), Color(0xFF04060A))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            )
            .testTag("splash_screen")
    ) {
        // Subtle architectural cockpit grid lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 10f
            var x = step
            while (x < size.width) {
                drawLine(
                    color = Color(0xFF152033).copy(alpha = 0.25f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            val centerY = size.height * 0.5f
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, LedCyan.copy(alpha = 0.16f), LedAmber.copy(alpha = 0.16f), Color.Transparent)
                ),
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = 1.5f
            )
        }

        // Ambient radial glows
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.radialGradient(
                        listOf(LedCyan.copy(alpha = 0.24f * cyanGlow), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.CenterEnd)
                .background(
                    Brush.radialGradient(
                        listOf(LedAmber.copy(alpha = 0.24f * amberGlow), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(brandAlpha.value)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color(0xFF101827),
                border = BorderStroke(1.dp, Color(0xFF26334D))
            ) {
                Text(
                    text = "SMART AUTOMOTIVE LED",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 2.5.sp,
                    color = LedCyan,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(LedCyan.copy(alpha = cyanGlow))
                )
                Text(
                    text = "MAHZ",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp,
                    letterSpacing = 7.sp,
                    color = Color(0xFFF1F5F9)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(LedAmber.copy(alpha = amberGlow))
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .width(240.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, LedCyan, LedAmber, Color.Transparent)
                        )
                    )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "برای خاص بودن",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFCBD5E1),
                letterSpacing = 0.5.sp
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(164.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF172033))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value)
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Brush.horizontalGradient(listOf(LedCyan, LedAmber)))
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "برای ورود لمس کنید",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7B8AA3)
            )
        }
    }
}
