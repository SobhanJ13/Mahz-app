package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.model.CarModel
import kotlin.math.roundToInt

@get:DrawableRes
val CarModel.drawableRes: Int
    get() = when (this) {
        CarModel.PEUGEOT_405 -> R.drawable.img_car_peugeot_405_rear
        CarModel.PEUGEOT_PARS -> R.drawable.img_car_peugeot_pars_rear
        CarModel.PEUGEOT_206 -> R.drawable.img_car_peugeot_206_rear
        CarModel.PRIDE_131 -> R.drawable.img_car_pride_131_rear
        CarModel.DENA_PLUS -> R.drawable.img_car_dena_plus_rear
    }

/**
 * Renders a photorealistic Iranian car rear photo and composites multi-layer
 * additive automotive taillight illumination (asphalt floor reflection, bumper/fender
 * paint spill, optical night-camera bloom, shaped lens glow, and hot filament/LED core)
 * directly on the same Canvas so light integrates naturally into the dark lenses.
 */
@Composable
fun RealisticCarRearCanvas(
    carModel: CarModel,
    ch0Glow: Float,
    ch1Glow: Float,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val carBitmap = remember(carModel) {
        ImageBitmap.imageResource(res = resources, id = carModel.drawableRes)
    }

    Canvas(modifier = modifier) {
        val imgW = carBitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = carBitmap.height.toFloat().coerceAtLeast(1f)
        val scale = maxOf(size.width / imgW, size.height / imgH)
        val drawnW = imgW * scale
        val drawnH = imgH * scale
        val offsetX = (size.width - drawnW) / 2f
        val offsetY = (size.height - drawnH) / 2f

        drawImage(
            image = carBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(carBitmap.width, carBitmap.height),
            dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
            dstSize = IntSize(drawnW.roundToInt(), drawnH.roundToInt())
        )

        val frame = ImageFrame(offsetX, offsetY, drawnW, drawnH)

        // Draw subtle top/bottom dark vignette for HUD pill contrast
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x9904060A),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1.0f to Color(0x8804060A)
                )
            )
        )

        if (ch0Glow > 0.01f) {
            drawCarSideLights(
                carModel = carModel,
                isLeft = true,
                glow = ch0Glow.coerceIn(0f, 1f),
                frame = frame
            )
        }
        if (ch1Glow > 0.01f) {
            drawCarSideLights(
                carModel = carModel,
                isLeft = false,
                glow = ch1Glow.coerceIn(0f, 1f),
                frame = frame
            )
        }

        // Subtle center high-mount brake / trunk accent when both sides are energized together
        val bothGlow = minOf(ch0Glow, ch1Glow).coerceIn(0f, 1f)
        if (bothGlow > 0.12f) {
            drawCenterBrakeAccent(carModel, bothGlow, frame)
        }
    }
}

private data class ImageFrame(
    val offsetX: Float,
    val offsetY: Float,
    val width: Float,
    val height: Float
) {
    fun pt(nx: Float, ny: Float): Offset =
        Offset(offsetX + nx * width, offsetY + ny * height)

    fun dx(nw: Float): Float = nw * width
    fun dy(nh: Float): Float = nh * height
}

// Natural automotive taillight palette
private val AutoRubyRed = Color(0xFFFF1828)
private val AutoDeepRed = Color(0xFFE00B1C)
private val AutoHotRedOrange = Color(0xFFFF6840)
private val AutoAmberTurn = Color(0xFFFF9518)
private val AutoWarmFilament = Color(0xFFFFE5BC)
private val AutoLedCore = Color(0xFFFFB28A)

private fun DrawScope.drawCarSideLights(
    carModel: CarModel,
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame
) {
    val mirrorAxis = when (carModel) {
        CarModel.PEUGEOT_405 -> 0.496f
        CarModel.PEUGEOT_PARS -> 0.4965f
        CarModel.PEUGEOT_206 -> 0.500f
        CarModel.PRIDE_131 -> 0.500f
        CarModel.DENA_PLUS -> 0.501f
    }

    fun sx(leftNx: Float): Float = if (isLeft) leftNx else (2f * mirrorAxis - leftNx)

    // 1. Wet asphalt reflection below rear corner of the car
    val groundCenter = frame.pt(sx(0.32f), 0.875f)
    val groundRx = frame.dx(0.18f)
    val groundRy = frame.dy(0.085f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                AutoRubyRed.copy(alpha = 0.30f * glow),
                AutoAmberTurn.copy(alpha = 0.10f * glow),
                Color.Transparent
            ),
            center = groundCenter,
            radius = groundRx
        ),
        topLeft = Offset(groundCenter.x - groundRx, groundCenter.y - groundRy),
        size = Size(groundRx * 2f, groundRy * 2f),
        blendMode = BlendMode.Screen
    )

    when (carModel) {
        CarModel.PEUGEOT_405 -> draw405Lamp(isLeft, glow, frame, ::sx)
        CarModel.PEUGEOT_PARS -> drawParsLamp(isLeft, glow, frame, ::sx)
        CarModel.PEUGEOT_206 -> draw206Lamp(isLeft, glow, frame, ::sx)
        CarModel.PRIDE_131 -> drawPride131Lamp(isLeft, glow, frame, ::sx)
        CarModel.DENA_PLUS -> drawDenaPlusLamp(isLeft, glow, frame, ::sx)
    }
}

private fun DrawScope.drawOpticalSpillAndHalo(
    center: Offset,
    haloRx: Float,
    haloRy: Float,
    glow: Float,
    primaryColor: Color = AutoRubyRed,
    secondaryColor: Color = AutoAmberTurn
) {
    // Bumper & fender metallic paint bounce
    val spillCenter = Offset(center.x, center.y + haloRy * 0.45f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.28f * glow),
                secondaryColor.copy(alpha = 0.10f * glow),
                Color.Transparent
            ),
            center = spillCenter,
            radius = haloRx * 0.95f
        ),
        topLeft = Offset(spillCenter.x - haloRx * 0.95f, spillCenter.y - haloRy * 0.85f),
        size = Size(haloRx * 1.9f, haloRy * 1.7f),
        blendMode = BlendMode.Screen
    )

    // Night-camera lens bloom halo
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryColor.copy(alpha = 0.65f * glow),
                primaryColor.copy(alpha = 0.24f * glow),
                Color.Transparent
            ),
            center = center,
            radius = haloRx * 1.2f
        ),
        topLeft = Offset(center.x - haloRx * 1.2f, center.y - haloRy * 1.3f),
        size = Size(haloRx * 2.4f, haloRy * 2.6f),
        blendMode = BlendMode.Screen
    )
}

private fun DrawScope.drawPolygonLamp(
    points: List<Offset>,
    color: Color,
    alpha: Float,
    blendMode: BlendMode
) {
    val path = Path().apply {
        points.forEachIndexed { idx, p ->
            if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha), blendMode = blendMode)
}

private inline fun DrawScope.draw405Lamp(
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame,
    sx: (Float) -> Float
) {
    val center = frame.pt(sx(0.336f), 0.504f)
    drawOpticalSpillAndHalo(
        center = center,
        haloRx = frame.dx(0.105f),
        haloRy = frame.dy(0.115f),
        glow = glow
    )

    // Upper-outer amber indicator chamber
    val amberPts = listOf(
        frame.pt(sx(0.290f), 0.467f),
        frame.pt(sx(0.349f), 0.467f),
        frame.pt(sx(0.349f), 0.498f),
        frame.pt(sx(0.285f), 0.498f)
    )
    drawPolygonLamp(amberPts, AutoAmberTurn, 0.86f * glow, BlendMode.Screen)

    val amberCoreCenter = frame.pt(sx(0.317f), 0.483f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(AutoWarmFilament.copy(alpha = 0.85f * glow), Color.Transparent),
            center = amberCoreCenter,
            radius = frame.dx(0.028f)
        ),
        topLeft = Offset(amberCoreCenter.x - frame.dx(0.028f), amberCoreCenter.y - frame.dy(0.014f)),
        size = Size(frame.dx(0.056f), frame.dy(0.028f)),
        blendMode = BlendMode.Plus
    )

    // Lower & inner L-shaped crimson brake/tail housing
    val redPts = listOf(
        frame.pt(sx(0.350f), 0.467f),
        frame.pt(sx(0.380f), 0.467f),
        frame.pt(sx(0.391f), 0.541f),
        frame.pt(sx(0.283f), 0.541f),
        frame.pt(sx(0.285f), 0.499f),
        frame.pt(sx(0.350f), 0.499f)
    )
    drawPolygonLamp(redPts, AutoRubyRed, 0.90f * glow, BlendMode.Screen)

    // Hot filament hotspots inside red reflector bays
    val innerHot = frame.pt(sx(0.366f), 0.506f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(AutoWarmFilament.copy(alpha = 0.72f * glow), AutoHotRedOrange.copy(alpha = 0.45f * glow), Color.Transparent),
            center = innerHot,
            radius = frame.dx(0.026f)
        ),
        topLeft = Offset(innerHot.x - frame.dx(0.026f), innerHot.y - frame.dy(0.028f)),
        size = Size(frame.dx(0.052f), frame.dy(0.056f)),
        blendMode = BlendMode.Plus
    )
    val outerLowHot = frame.pt(sx(0.317f), 0.519f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(AutoHotRedOrange.copy(alpha = 0.70f * glow), Color.Transparent),
            center = outerLowHot,
            radius = frame.dx(0.030f)
        ),
        topLeft = Offset(outerLowHot.x - frame.dx(0.030f), outerLowHot.y - frame.dy(0.017f)),
        size = Size(frame.dx(0.060f), frame.dy(0.034f)),
        blendMode = BlendMode.Plus
    )
}

private inline fun DrawScope.drawParsLamp(
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame,
    sx: (Float) -> Float
) {
    val center = frame.pt(sx(0.329f), 0.484f)
    drawOpticalSpillAndHalo(
        center = center,
        haloRx = frame.dx(0.110f),
        haloRy = frame.dy(0.115f),
        glow = glow
    )

    // Upper smoked-red/amber strip
    val upperPts = listOf(
        frame.pt(sx(0.289f), 0.445f),
        frame.pt(sx(0.370f), 0.445f),
        frame.pt(sx(0.374f), 0.469f),
        frame.pt(sx(0.284f), 0.469f)
    )
    drawPolygonLamp(upperPts, AutoAmberTurn, 0.72f * glow, BlendMode.Screen)

    // Middle clear/amber signal & reverse reflector strip
    val midPts = listOf(
        frame.pt(sx(0.283f), 0.470f),
        frame.pt(sx(0.375f), 0.470f),
        frame.pt(sx(0.377f), 0.487f),
        frame.pt(sx(0.281f), 0.487f)
    )
    drawPolygonLamp(midPts, Color(0xFFFFC978), 0.58f * glow, BlendMode.Screen)

    // Lower signature Pars ruby-red brake/tail bar
    val lowerPts = listOf(
        frame.pt(sx(0.280f), 0.488f),
        frame.pt(sx(0.378f), 0.488f),
        frame.pt(sx(0.380f), 0.521f),
        frame.pt(sx(0.278f), 0.521f)
    )
    drawPolygonLamp(lowerPts, AutoRubyRed, 0.94f * glow, BlendMode.Screen)

    // Horizontal luminous LED/filament core lines inside the lower red bar
    val barStart = frame.pt(sx(0.288f), 0.504f)
    val barEnd = frame.pt(sx(0.370f), 0.504f)
    drawLine(
        color = AutoHotRedOrange.copy(alpha = 0.80f * glow),
        start = barStart,
        end = barEnd,
        strokeWidth = frame.dy(0.014f),
        cap = StrokeCap.Round,
        blendMode = BlendMode.Plus
    )
    drawLine(
        color = AutoWarmFilament.copy(alpha = 0.65f * glow),
        start = frame.pt(sx(0.295f), 0.478f),
        end = frame.pt(sx(0.362f), 0.478f),
        strokeWidth = frame.dy(0.007f),
        cap = StrokeCap.Round,
        blendMode = BlendMode.Plus
    )
}

private inline fun DrawScope.draw206Lamp(
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame,
    sx: (Float) -> Float
) {
    val center = frame.pt(sx(0.333f), 0.474f)
    drawOpticalSpillAndHalo(
        center = center,
        haloRx = frame.dx(0.095f),
        haloRy = frame.dy(0.125f),
        glow = glow
    )

    // Full teardrop housing soft red illumination
    val outerRx = frame.dx(0.032f)
    val outerRy = frame.dy(0.044f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                AutoRubyRed.copy(alpha = 0.92f * glow),
                AutoDeepRed.copy(alpha = 0.60f * glow),
                Color.Transparent
            ),
            center = center,
            radius = outerRy * 1.15f
        ),
        topLeft = Offset(center.x - outerRx, center.y - outerRy),
        size = Size(outerRx * 2f, outerRy * 2f),
        blendMode = BlendMode.Screen
    )

    // Upper iconic 206 round ruby brake/tail jewel
    val topJewel = frame.pt(sx(0.329f), 0.453f)
    val topR = frame.dx(0.017f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AutoWarmFilament.copy(alpha = 0.85f * glow),
                AutoHotRedOrange.copy(alpha = 0.65f * glow),
                AutoRubyRed.copy(alpha = 0.25f * glow),
                Color.Transparent
            ),
            center = topJewel,
            radius = topR * 1.4f
        ),
        radius = topR * 1.4f,
        center = topJewel,
        blendMode = BlendMode.Plus
    )

    // Lower amber/clear jewel bulb
    val lowJewel = frame.pt(sx(0.336f), 0.493f)
    val lowR = frame.dx(0.016f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                AutoWarmFilament.copy(alpha = 0.78f * glow),
                AutoAmberTurn.copy(alpha = 0.65f * glow),
                Color.Transparent
            ),
            center = lowJewel,
            radius = lowR * 1.35f
        ),
        radius = lowR * 1.35f,
        center = lowJewel,
        blendMode = BlendMode.Plus
    )
}

private inline fun DrawScope.drawPride131Lamp(
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame,
    sx: (Float) -> Float
) {
    val center = frame.pt(sx(0.339f), 0.522f)
    drawOpticalSpillAndHalo(
        center = center,
        haloRx = frame.dx(0.105f),
        haloRy = frame.dy(0.130f),
        glow = glow
    )

    // Upper tall red block (x=0.300..0.379, y=0.478..0.527)
    val redLeft = minOf(sx(0.300f), sx(0.379f))
    val redRight = maxOf(sx(0.300f), sx(0.379f))
    val redTopLeft = frame.pt(redLeft, 0.478f)
    val redSize = Size(frame.dx(redRight - redLeft), frame.dy(0.049f))
    drawRoundRect(
        color = AutoRubyRed.copy(alpha = 0.90f * glow),
        topLeft = redTopLeft,
        size = redSize,
        cornerRadius = CornerRadius(frame.dx(0.012f), frame.dx(0.012f)),
        blendMode = BlendMode.Screen
    )

    // Hot filament center inside upper red block
    val redCore = frame.pt(sx(0.340f), 0.502f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                AutoWarmFilament.copy(alpha = 0.78f * glow),
                AutoHotRedOrange.copy(alpha = 0.52f * glow),
                Color.Transparent
            ),
            center = redCore,
            radius = frame.dx(0.032f)
        ),
        topLeft = Offset(redCore.x - frame.dx(0.032f), redCore.y - frame.dy(0.020f)),
        size = Size(frame.dx(0.064f), frame.dy(0.040f)),
        blendMode = BlendMode.Plus
    )

    // Lower outer amber turn block
    val ambA = sx(0.300f)
    val ambB = sx(0.342f)
    val ambTopLeft = frame.pt(minOf(ambA, ambB), 0.529f)
    val ambSize = Size(frame.dx(kotlin.math.abs(ambB - ambA)), frame.dy(0.037f))
    drawRoundRect(
        color = AutoAmberTurn.copy(alpha = 0.88f * glow),
        topLeft = ambTopLeft,
        size = ambSize,
        cornerRadius = CornerRadius(frame.dx(0.008f), frame.dx(0.008f)),
        blendMode = BlendMode.Screen
    )
    val ambCore = frame.pt(sx(0.321f), 0.547f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(AutoWarmFilament.copy(alpha = 0.72f * glow), Color.Transparent),
            center = ambCore,
            radius = frame.dx(0.020f)
        ),
        radius = frame.dx(0.020f),
        center = ambCore,
        blendMode = BlendMode.Plus
    )

    // Lower inner ruby reflector block
    val lowA = sx(0.343f)
    val lowB = sx(0.379f)
    drawRoundRect(
        color = AutoRubyRed.copy(alpha = 0.75f * glow),
        topLeft = frame.pt(minOf(lowA, lowB), 0.529f),
        size = Size(frame.dx(kotlin.math.abs(lowB - lowA)), frame.dy(0.037f)),
        cornerRadius = CornerRadius(frame.dx(0.006f), frame.dx(0.006f)),
        blendMode = BlendMode.Screen
    )
}

private inline fun DrawScope.drawDenaPlusLamp(
    isLeft: Boolean,
    glow: Float,
    frame: ImageFrame,
    sx: (Float) -> Float
) {
    val center = frame.pt(sx(0.336f), 0.466f)
    drawOpticalSpillAndHalo(
        center = center,
        haloRx = frame.dx(0.115f),
        haloRy = frame.dy(0.130f),
        glow = glow
    )

    // Smoked housing crimson fill
    val housingPts = listOf(
        frame.pt(sx(0.292f), 0.415f),
        frame.pt(sx(0.365f), 0.419f),
        frame.pt(sx(0.386f), 0.514f),
        frame.pt(sx(0.312f), 0.518f),
        frame.pt(sx(0.287f), 0.458f)
    )
    drawPolygonLamp(housingPts, AutoDeepRed, 0.78f * glow, BlendMode.Screen)

    // Upper swept neon LED light-guide blade
    val topBlade = Path().apply {
        val p0 = frame.pt(sx(0.297f), 0.425f)
        val p1 = frame.pt(sx(0.357f), 0.428f)
        val p2 = frame.pt(sx(0.374f), 0.448f)
        moveTo(p0.x, p0.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
    }
    drawPath(
        path = topBlade,
        color = AutoRubyRed.copy(alpha = 0.92f * glow),
        style = Stroke(width = frame.dy(0.015f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )
    drawPath(
        path = topBlade,
        color = AutoLedCore.copy(alpha = 0.85f * glow),
        style = Stroke(width = frame.dy(0.006f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )

    // Middle amber/LED accent bar
    val midStart = frame.pt(sx(0.303f), 0.456f)
    val midEnd = frame.pt(sx(0.371f), 0.463f)
    drawLine(
        color = AutoAmberTurn.copy(alpha = 0.75f * glow),
        start = midStart,
        end = midEnd,
        strokeWidth = frame.dy(0.010f),
        cap = StrokeCap.Round,
        blendMode = BlendMode.Screen
    )

    // Lower signature Dena Plus swept LED blade
    val bottomBlade = Path().apply {
        val p0 = frame.pt(sx(0.297f), 0.478f)
        val p1 = frame.pt(sx(0.324f), 0.502f)
        val p2 = frame.pt(sx(0.381f), 0.505f)
        moveTo(p0.x, p0.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
    }
    drawPath(
        path = bottomBlade,
        color = AutoRubyRed.copy(alpha = 0.96f * glow),
        style = Stroke(width = frame.dy(0.018f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )
    drawPath(
        path = bottomBlade,
        color = AutoWarmFilament.copy(alpha = 0.82f * glow),
        style = Stroke(width = frame.dy(0.006f), cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = BlendMode.Plus
    )
}

private fun DrawScope.drawCenterBrakeAccent(
    carModel: CarModel,
    bothGlow: Float,
    frame: ImageFrame
) {
    // Realistic subtle center high-mount third brake light & license plate glow when both lamps fire
    when (carModel) {
        CarModel.PEUGEOT_206 -> {
            val c = frame.pt(0.500f, 0.239f)
            val rx = frame.dx(0.036f)
            val ry = frame.dy(0.008f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(AutoRubyRed.copy(alpha = 0.75f * bothGlow), Color.Transparent),
                    center = c,
                    radius = rx * 1.4f
                ),
                topLeft = Offset(c.x - rx * 1.4f, c.y - ry * 2.2f),
                size = Size(rx * 2.8f, ry * 4.4f),
                blendMode = BlendMode.Plus
            )
            // Rear bumper center fog lamp accent on 206
            val fog = frame.pt(0.500f, 0.715f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(AutoRubyRed.copy(alpha = 0.65f * bothGlow), Color.Transparent),
                    center = fog,
                    radius = frame.dx(0.025f)
                ),
                topLeft = Offset(fog.x - frame.dx(0.025f), fog.y - frame.dy(0.014f)),
                size = Size(frame.dx(0.050f), frame.dy(0.028f)),
                blendMode = BlendMode.Plus
            )
        }
        CarModel.PEUGEOT_405, CarModel.PEUGEOT_PARS, CarModel.PRIDE_131 -> {
            // Subtle rear window shelf 3rd brake light glow
            val cy = if (carModel == CarModel.PEUGEOT_405) 0.348f else if (carModel == CarModel.PEUGEOT_PARS) 0.326f else 0.348f
            val c = frame.pt(0.498f, cy)
            val rx = frame.dx(0.024f)
            val ry = frame.dy(0.012f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(AutoRubyRed.copy(alpha = 0.55f * bothGlow), Color.Transparent),
                    center = c,
                    radius = rx * 1.3f
                ),
                topLeft = Offset(c.x - rx * 1.3f, c.y - ry * 1.3f),
                size = Size(rx * 2.6f, ry * 2.6f),
                blendMode = BlendMode.Plus
            )
        }
        CarModel.DENA_PLUS -> Unit
    }
}
