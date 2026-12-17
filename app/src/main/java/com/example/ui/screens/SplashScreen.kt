package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val FinaleBgCenter = Color(0xFF1C1E2D)
private val FinaleBgEdge = Color(0xFF090A0F)
private val FinaleOrbCyan = Color(0xFF00E5FF)
private val FinaleOrbCrimson = Color(0xFFD80036)
private val FinaleNeonCyan = Color(0xFF00F2FE)
private val FinaleNeonBlue = Color(0xFF4FACFE)
private val FinaleLogoShadowCyan = Color(0xFF00C3FF)
private val FinaleSloganWhite = Color(0xFFE0E6ED)

private val FinaleEaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val FinaleDividerEase = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

@Composable
fun SplashScreen(onSkip: () -> Unit) {
    val screenAlpha = remember { Animatable(0f) }
    val logoProgress = remember { Animatable(0f) }
    val dividerProgress = remember { Animatable(0f) }
    val sloganProgress = remember { Animatable(0f) }
    val loadingProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            screenAlpha.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
        }
        launch {
            logoProgress.animateTo(1f, tween(durationMillis = 950, easing = FinaleEaseOutExpo))
        }
        launch {
            delay(350L)
            dividerProgress.animateTo(1f, tween(durationMillis = 900, easing = FinaleDividerEase))
        }
        launch {
            delay(650L)
            sloganProgress.animateTo(1f, tween(durationMillis = 900, easing = FinaleEaseOutExpo))
        }
        launch {
            loadingProgress.animateTo(1f, tween(durationMillis = 2600, easing = FastOutSlowInEasing))
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "finaleInfinite")
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbScale"
    )
    val orbAlpha by infiniteTransition.animateFloat(
        initialValue = 0.60f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbAlpha"
    )
    val metallicShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "metallicShift"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .alpha(screenAlpha.value)
            .drawBehind {
                drawRect(color = FinaleBgEdge)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to FinaleBgCenter.copy(alpha = 0.96f),
                            1.0f to FinaleBgEdge.copy(alpha = 0.98f)
                        ),
                        center = center,
                        radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                    )
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            )
            .testTag("splash_screen")
    ) {
        val isWide = maxWidth >= 600.dp
        val logoFontSize = if (isWide) 84.sp else 64.sp
        val logoLetterSpacing = if (isWide) 12.sp else 9.sp
        val maxDividerWidth = (maxWidth - 64.dp).coerceAtMost(280.dp)

        // Pulsing dual-tone radial glow orb behind the brand centerpiece
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseOrbRadius = 190.dp.toPx() * orbScale
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to FinaleOrbCyan.copy(alpha = 0.28f * orbAlpha),
                        0.45f to FinaleOrbCrimson.copy(alpha = 0.20f * orbAlpha),
                        0.76f to FinaleOrbCrimson.copy(alpha = 0.05f * orbAlpha),
                        1.00f to Color.Transparent
                    ),
                    center = center,
                    radius = baseOrbRadius
                ),
                radius = baseOrbRadius,
                center = center
            )
        }

        // Centered brand showcase matching the HTML Grand Finale slide
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val logoText = stringResource(R.string.brand_name_mahz)
                val shiftFactor = (metallicShift * 2f) - 0.5f

                Text(
                    text = logoText,
                    modifier = Modifier
                        .padding(start = logoLetterSpacing.value.dp)
                        .graphicsLayer {
                            val p = logoProgress.value
                            alpha = p
                            translationY = (1f - p) * 30.dp.toPx()
                            val scale = 0.85f + (0.15f * p)
                            scaleX = scale
                            scaleY = scale
                        }
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        FinaleLogoShadowCyan.copy(alpha = 0.20f * logoProgress.value),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.maxDimension * 0.72f
                                ),
                                radius = size.maxDimension * 0.72f,
                                center = center
                            )
                        },
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = logoFontSize,
                        letterSpacing = logoLetterSpacing,
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFFFFFFFF),
                                (0.35f + shiftFactor * 0.10f).coerceIn(0.15f, 0.50f) to Color(0xFFB8C6DB),
                                (0.60f + shiftFactor * 0.10f).coerceIn(0.50f, 0.82f) to Color(0xFFF5F7FA),
                                1.00f to Color(0xFF899DC4)
                            ),
                            start = Offset.Zero,
                            end = Offset(600f, 320f)
                        ),
                        shadow = Shadow(
                            color = FinaleLogoShadowCyan.copy(alpha = 0.35f),
                            offset = Offset(0f, 10f),
                            blurRadius = 40f
                        )
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Animated neon cyan divider with soft glow halo
            Box(
                modifier = Modifier
                    .width(maxDividerWidth)
                    .height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width * dividerProgress.value
                    if (w > 1f) {
                        val left = (size.width - w) / 2f
                        val centerY = size.height / 2f

                        // Outer neon glow
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    FinaleNeonCyan.copy(alpha = 0.32f),
                                    FinaleNeonBlue.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                startX = left,
                                endX = left + w
                            ),
                            topLeft = Offset(left, centerY - 6.dp.toPx()),
                            size = Size(w, 12.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        // Crisp neon core beam (3.dp)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    FinaleNeonCyan,
                                    FinaleNeonBlue,
                                    Color.Transparent
                                ),
                                startX = left,
                                endX = left + w
                            ),
                            topLeft = Offset(left, centerY - 1.5.dp.toPx()),
                            size = Size(w, 3.dp.toPx()),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Brand slogan: برای خاص بودن
            Text(
                text = stringResource(R.string.brand_slogan),
                modifier = Modifier.graphicsLayer {
                    val p = sloganProgress.value
                    alpha = p
                    translationY = (1f - p) * 20.dp.toPx()
                },
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = if (isWide) 28.sp else 24.sp,
                    color = FinaleSloganWhite,
                    shadow = Shadow(
                        color = Color.White.copy(alpha = 0.30f),
                        offset = Offset.Zero,
                        blurRadius = 24f
                    )
                )
            )
        }

        // Subtle loading bar & skip hint at the bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .drawBehind {
                        drawRect(Color.White.copy(alpha = 0.08f))
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(loadingProgress.value)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .drawBehind {
                            drawRect(
                                Brush.horizontalGradient(
                                    listOf(FinaleNeonCyan, FinaleNeonBlue)
                                )
                            )
                        }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.splash_tap_to_enter),
                style = MaterialTheme.typography.labelSmall,
                color = FinaleSloganWhite.copy(alpha = 0.45f * sloganProgress.value)
            )
        }
    }
}
