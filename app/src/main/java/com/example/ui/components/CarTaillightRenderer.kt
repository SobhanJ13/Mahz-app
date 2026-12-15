package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.model.CarModel
import com.example.model.TurnSignalColor
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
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

private enum class SignalLensType {
    SMOKED_DARK,
    CLEAR_REFLECTOR,
    AMBER_LENS
}

private data class LampHotspot(
    val normCenter: Offset,
    val radiusX: Float,
    val radiusY: Float
)

private data class TurnSignalChamberSpec(
    val polygon: List<Offset>,
    val hotspots: List<LampHotspot>,
    val lensType: SignalLensType
)

private data class LampRegionMask(
    val bitmap: ImageBitmap,
    val normLeft: Float,
    val normTop: Float,
    val normWidth: Float,
    val normHeight: Float,
    val hotspots: List<LampHotspot>
)

private data class CarLampMasks(
    val left: LampRegionMask,
    val right: LampRegionMask
)

/**
 * Renders the studio three-quarter rear car photo and illuminates ONLY each car's
 * turn signal ("راهنما") chamber in luminous yellow or crisp white LED light,
 * keeping red brake/stop and reverse chambers completely unlit.
 */
@Composable
fun RealisticCarRearCanvas(
    carModel: CarModel,
    ch0Glow: Float,
    ch1Glow: Float,
    signalColor: TurnSignalColor = TurnSignalColor.YELLOW,
    modifier: Modifier = Modifier
) {
    val resources = LocalContext.current.resources
    val carBitmap = remember(carModel) {
        ImageBitmap.imageResource(res = resources, id = carModel.drawableRes)
    }
    val lampMasks = remember(carModel, carBitmap, signalColor) {
        buildCarTurnSignalMasks(carModel, carBitmap, signalColor)
    }

    Canvas(modifier = modifier) {
        val imgW = carBitmap.width.toFloat().coerceAtLeast(1f)
        val imgH = carBitmap.height.toFloat().coerceAtLeast(1f)
        val scale = minOf(size.width / imgW, size.height / imgH)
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

        // Subtle top vignette only so HUD badges stay readable without darkening the bright studio floor
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x40000000),
                    0.18f to Color.Transparent,
                    1.0f to Color.Transparent
                )
            )
        )

        if (ch0Glow > 0.01f) {
            drawTurnSignalLight(
                mask = lampMasks.left,
                glow = ch0Glow.coerceIn(0f, 1f),
                signalColor = signalColor,
                offsetX = offsetX,
                offsetY = offsetY,
                drawnW = drawnW,
                drawnH = drawnH
            )
        }
        if (ch1Glow > 0.01f) {
            drawTurnSignalLight(
                mask = lampMasks.right,
                glow = ch1Glow.coerceIn(0f, 1f),
                signalColor = signalColor,
                offsetX = offsetX,
                offsetY = offsetY,
                drawnW = drawnW,
                drawnH = drawnH
            )
        }
    }
}

private fun DrawScope.drawTurnSignalLight(
    mask: LampRegionMask,
    glow: Float,
    signalColor: TurnSignalColor,
    offsetX: Float,
    offsetY: Float,
    drawnW: Float,
    drawnH: Float
) {
    val dstX = (offsetX + mask.normLeft * drawnW).roundToInt()
    val dstY = (offsetY + mask.normTop * drawnH).roundToInt()
    val dstW = (mask.normWidth * drawnW).roundToInt().coerceAtLeast(1)
    val dstH = (mask.normHeight * drawnH).roundToInt().coerceAtLeast(1)
    val srcSize = IntSize(mask.bitmap.width, mask.bitmap.height)

    // 1. Optical Screen lift: brightens the smoked/amber/clear turn signal chamber while preserving 3D ribs
    drawImage(
        image = mask.bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = srcSize,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = (0.90f * glow).coerceIn(0f, 1f),
        blendMode = BlendMode.Screen
    )

    // 2. Sculpted bulb-core SrcOver pass (rich yellow or crisp white inside the turn signal bay)
    drawImage(
        image = mask.bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = srcSize,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = (0.86f * glow).coerceIn(0f, 1f),
        blendMode = BlendMode.SrcOver
    )

    // 3. Additive inner brilliance strictly inside the turn signal chamber pixels
    drawImage(
        image = mask.bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = srcSize,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = (0.48f * glow).coerceIn(0f, 1f),
        blendMode = BlendMode.Plus
    )

    // 4. Localized optical filament glow & gentle halation right at the turn signal bulb center(s)
    val haloColors = when (signalColor) {
        TurnSignalColor.YELLOW -> listOf(
            Color(0xFFFFF4B8).copy(alpha = 0.78f * glow),
            Color(0xFFFFCC1A).copy(alpha = 0.42f * glow),
            Color(0xFFFF9E00).copy(alpha = 0.14f * glow),
            Color.Transparent
        )
        TurnSignalColor.WHITE -> listOf(
            Color(0xFFFFFFFF).copy(alpha = 0.78f * glow),
            Color(0xFFF0F7FF).copy(alpha = 0.38f * glow),
            Color(0xFFD6EAFF).copy(alpha = 0.12f * glow),
            Color.Transparent
        )
    }

    mask.hotspots.forEach { spot ->
        val cx = offsetX + spot.normCenter.x * drawnW
        val cy = offsetY + spot.normCenter.y * drawnH
        val rx = spot.radiusX * drawnW
        val ry = spot.radiusY * drawnH
        val maxR = max(rx, ry)
        drawOval(
            brush = Brush.radialGradient(
                colors = haloColors,
                center = Offset(cx, cy),
                radius = maxR
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            blendMode = BlendMode.Screen
        )
    }
}

private fun buildCarTurnSignalMasks(
    carModel: CarModel,
    carBitmap: ImageBitmap,
    signalColor: TurnSignalColor
): CarLampMasks {
    val rawBitmap = carBitmap.asAndroidBitmap()
    val softwareBitmap = if (rawBitmap.config == Bitmap.Config.HARDWARE) {
        rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        rawBitmap
    }

    val (leftSpec, rightSpec) = turnSignalChamberSpecsFor(carModel)
    val leftMask = extractNaturalTurnSignalMask(softwareBitmap, leftSpec, signalColor)
    val rightMask = extractNaturalTurnSignalMask(softwareBitmap, rightSpec, signalColor)

    if (softwareBitmap !== rawBitmap) {
        softwareBitmap.recycle()
    }
    return CarLampMasks(left = leftMask, right = rightMask)
}

private fun turnSignalChamberSpecsFor(carModel: CarModel): Pair<TurnSignalChamberSpec, TurnSignalChamberSpec> {
    return when (carModel) {
        // Peugeot 405 GLX: outer half of lower smoked bay ONLY (excludes red brake L-section & inner reverse bay)
        CarModel.PEUGEOT_405 -> Pair(
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.363f, 0.637f),
                    Offset(0.427f, 0.636f),
                    Offset(0.427f, 0.682f),
                    Offset(0.365f, 0.684f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.395f, 0.660f), 0.034f, 0.024f)
                ),
                lensType = SignalLensType.SMOKED_DARK
            ),
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.922f, 0.562f),
                    Offset(0.954f, 0.556f),
                    Offset(0.953f, 0.597f),
                    Offset(0.921f, 0.604f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.938f, 0.580f), 0.020f, 0.021f)
                ),
                lensType = SignalLensType.SMOKED_DARK
            )
        )

        // Peugeot Pars: outer half of upper smoked strip ONLY (excludes red brake bar & inner reverse half)
        CarModel.PEUGEOT_PARS -> Pair(
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.368f, 0.584f),
                    Offset(0.450f, 0.582f),
                    Offset(0.450f, 0.625f),
                    Offset(0.362f, 0.627f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.408f, 0.605f), 0.042f, 0.022f)
                ),
                lensType = SignalLensType.SMOKED_DARK
            ),
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.908f, 0.509f),
                    Offset(0.955f, 0.500f),
                    Offset(0.957f, 0.537f),
                    Offset(0.908f, 0.543f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.932f, 0.522f), 0.025f, 0.020f)
                ),
                lensType = SignalLensType.SMOKED_DARK
            )
        )

        // Peugeot 206: upper circular clear turn-signal reflector ONLY (excludes red brake teardrop & lower reverse crescent)
        CarModel.PEUGEOT_206 -> Pair(
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.436f, 0.438f),
                    Offset(0.454f, 0.433f),
                    Offset(0.468f, 0.444f),
                    Offset(0.469f, 0.464f),
                    Offset(0.456f, 0.477f),
                    Offset(0.438f, 0.475f),
                    Offset(0.431f, 0.456f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.450f, 0.455f), 0.022f, 0.024f)
                ),
                lensType = SignalLensType.CLEAR_REFLECTOR
            ),
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.912f, 0.418f),
                    Offset(0.925f, 0.414f),
                    Offset(0.932f, 0.428f),
                    Offset(0.930f, 0.448f),
                    Offset(0.918f, 0.452f),
                    Offset(0.910f, 0.436f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.921f, 0.433f), 0.014f, 0.020f)
                ),
                lensType = SignalLensType.CLEAR_REFLECTOR
            )
        )

        // Pride 131: lower-outer amber turn-signal chamber ONLY (excludes upper red brake & inner white reverse)
        CarModel.PRIDE_131 -> Pair(
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.418f, 0.630f),
                    Offset(0.505f, 0.628f),
                    Offset(0.505f, 0.671f),
                    Offset(0.422f, 0.673f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.462f, 0.651f), 0.044f, 0.023f)
                ),
                lensType = SignalLensType.AMBER_LENS
            ),
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.903f, 0.543f),
                    Offset(0.942f, 0.538f),
                    Offset(0.940f, 0.581f),
                    Offset(0.903f, 0.586f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.922f, 0.562f), 0.022f, 0.023f)
                ),
                lensType = SignalLensType.AMBER_LENS
            )
        )

        // Dena Plus: outer half of middle-upper clear/prism turn-signal bar ONLY (excludes lower C/L brake & inner reverse)
        CarModel.DENA_PLUS -> Pair(
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.486f, 0.456f),
                    Offset(0.533f, 0.458f),
                    Offset(0.533f, 0.494f),
                    Offset(0.488f, 0.491f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.510f, 0.475f), 0.026f, 0.019f)
                ),
                lensType = SignalLensType.CLEAR_REFLECTOR
            ),
            TurnSignalChamberSpec(
                polygon = listOf(
                    Offset(0.908f, 0.440f),
                    Offset(0.934f, 0.435f),
                    Offset(0.935f, 0.464f),
                    Offset(0.908f, 0.469f)
                ),
                hotspots = listOf(
                    LampHotspot(Offset(0.921f, 0.452f), 0.016f, 0.017f)
                ),
                lensType = SignalLensType.CLEAR_REFLECTOR
            )
        )
    }
}

private fun extractNaturalTurnSignalMask(
    src: Bitmap,
    spec: TurnSignalChamberSpec,
    signalColor: TurnSignalColor
): LampRegionMask {
    val imgW = src.width
    val imgH = src.height
    val normPoly = spec.polygon

    val minX = floor(normPoly.minOf { it.x } * imgW).toInt().coerceIn(0, imgW - 1)
    val maxX = ceil(normPoly.maxOf { it.x } * imgW).toInt().coerceIn(minX + 1, imgW)
    val minY = floor(normPoly.minOf { it.y } * imgH).toInt().coerceIn(0, imgH - 1)
    val maxY = ceil(normPoly.maxOf { it.y } * imgH).toInt().coerceIn(minY + 1, imgH)

    val cropW = (maxX - minX).coerceAtLeast(1)
    val cropH = (maxY - minY).coerceAtLeast(1)
    val srcPixels = IntArray(cropW * cropH)
    src.getPixels(srcPixels, 0, cropW, minX, minY, cropW, cropH)

    val polyPx = normPoly.map { Offset(it.x * imgW - minX, it.y * imgH - minY) }
    val outPixels = IntArray(cropW * cropH)

    for (y in 0 until cropH) {
        val rowOffset = y * cropW
        val ny = (minY + y + 0.5f) / imgH.toFloat()
        for (x in 0 until cropW) {
            if (!isPointInPolygon(x + 0.5f, y + 0.5f, polyPx)) continue
            val nx = (minX + x + 0.5f) / imgW.toFloat()

            val pixel = srcPixels[rowOffset + x]
            val r = AndroidColor.red(pixel)
            val g = AndroidColor.green(pixel)
            val b = AndroidColor.blue(pixel)
            val maxRgb = maxOf(r, maxOf(g, b))
            val minRgb = minOf(r, minOf(g, b))

            val lensMask = when (spec.lensType) {
                SignalLensType.SMOKED_DARK -> {
                    // Smoked turn-signal chamber: exclude red brake bleed & bright silver car paint
                    val isRed = r > g * 1.42f && r > b * 1.42f && r > 65
                    if (isRed || minRgb > 135) {
                        0f
                    } else {
                        ((128f - minRgb) / 36f).coerceIn(0f, 1f)
                    }
                }

                SignalLensType.CLEAR_REFLECTOR -> {
                    // Clear/prism turn-signal chamber: exclude red surround & dark black housing borders
                    val isRed = r > g * 1.45f && r > b * 1.35f && r > 70
                    if (isRed || maxRgb < 34) {
                        0f
                    } else {
                        ((maxRgb - 34f) / 34f).coerceIn(0f, 1f)
                    }
                }

                SignalLensType.AMBER_LENS -> {
                    // Amber/orange turn-signal chamber: exclude red upper brake & white inner reverse
                    val isAmber = r > 90 && g > 44 && r > b * 1.38f && r < g * 2.25f
                    if (isAmber) {
                        ((r - b * 1.25f) / 38f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }

            if (lensMask <= 0.02f) continue

            // Natural radial bulb falloff so filament center glows intensely while chamber edges taper smoothly
            var bulbWeight = 0f
            for (spot in spec.hotspots) {
                val dx = (nx - spot.normCenter.x) / spot.radiusX.coerceAtLeast(0.005f)
                val dy = (ny - spot.normCenter.y) / spot.radiusY.coerceAtLeast(0.005f)
                val distSq = dx * dx + dy * dy
                val w = exp((-distSq * 1.25f).toDouble()).toFloat()
                if (w > bulbWeight) bulbWeight = w
            }
            val spatialShade = (0.42f + 0.58f * bulbWeight).coerceIn(0.42f, 1f)

            // Preserve underlying lens prism ribs and reflector facets
            val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val ribDetail = (0.76f + 0.24f * (luma * 2.1f).coerceIn(0f, 1f))

            val finalAlpha = (lensMask * spatialShade * ribDetail).coerceIn(0f, 1f)
            val aInt = (finalAlpha * 255f).roundToInt().coerceIn(0, 255)

            outPixels[rowOffset + x] = when (signalColor) {
                TurnSignalColor.YELLOW -> {
                    // Bright golden-white bulb core tapering into saturated automotive amber-yellow
                    val greenTint = (196 + (52f * bulbWeight).roundToInt()).coerceIn(190, 250)
                    val blueTint = (18 + (152f * bulbWeight * bulbWeight).roundToInt()).coerceIn(15, 185)
                    AndroidColor.argb(aInt, 255, greenTint, blueTint)
                }

                TurnSignalColor.WHITE -> {
                    // Crisp pure white LED core tapering into soft pearl-white rim
                    val greenTint = (249 + (6f * bulbWeight).roundToInt()).coerceIn(245, 255)
                    val blueTint = (242 + (13f * bulbWeight).roundToInt()).coerceIn(238, 255)
                    AndroidColor.argb(aInt, 255, greenTint, blueTint)
                }
            }
        }
    }

    val maskBitmap = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
    maskBitmap.setPixels(outPixels, 0, cropW, 0, 0, cropW, cropH)

    return LampRegionMask(
        bitmap = maskBitmap.asImageBitmap(),
        normLeft = minX.toFloat() / imgW.toFloat(),
        normTop = minY.toFloat() / imgH.toFloat(),
        normWidth = cropW.toFloat() / imgW.toFloat(),
        normHeight = cropH.toFloat() / imgH.toFloat(),
        hotspots = spec.hotspots
    )
}

private fun isPointInPolygon(px: Float, py: Float, polygon: List<Offset>): Boolean {
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersects = ((yi > py) != (yj > py)) &&
            (px < (xj - xi) * (py - yi) / ((yj - yi).let { if (it == 0f) 1e-6f else it }) + xi)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}
