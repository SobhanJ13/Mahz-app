package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCockpitTokens

@Composable
fun CockpitCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentGlow: Color? = null,
    borderWidth: Dp = 1.dp,
    borderColor: Color? = null,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalCockpitTokens.current
    val resolvedBorder = borderColor ?: MaterialTheme.colorScheme.outline.copy(
        alpha = if (tokens.isDark) 0.72f else 0.9f
    )
    val bgBrush = remember(tokens.isDark, tokens.cardGlassTop, tokens.cardGlassBottom, accentGlow) {
        if (accentGlow != null) {
            Brush.verticalGradient(
                listOf(
                    accentGlow.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                    tokens.cardGlassBottom
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(tokens.cardGlassTop, tokens.cardGlassBottom)
            )
        }
    }
    val borderBrush = remember(tokens.rimHighlight, accentGlow, resolvedBorder) {
        Brush.verticalGradient(
            listOf(
                if (accentGlow != null) accentGlow.copy(alpha = 0.65f) else tokens.rimHighlight,
                resolvedBorder
            )
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = borderWidth,
            brush = borderBrush
        ),
        tonalElevation = if (tokens.isDark) 2.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun CockpitSectionTitle(
    title: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun PulsingDot(
    color: Color,
    animate: Boolean = true,
    size: Dp = 8.dp
) {
    Box(
        modifier = Modifier.size(size * 1.8f),
        contentAlignment = Alignment.Center
    ) {
        if (animate) {
            val transition = rememberInfiniteTransition(label = "pulsingDot")
            val pulseScale by transition.animateFloat(
                initialValue = 1f,
                targetValue = 1.7f,
                animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                label = "scale"
            )
            val pulseAlpha by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                label = "alpha"
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(color.copy(alpha = pulseAlpha))
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}
