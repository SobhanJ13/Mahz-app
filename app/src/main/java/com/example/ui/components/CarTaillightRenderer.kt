package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.model.CarModel
import kotlin.math.ceil
import kotlin.math.floor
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

private data class LampRegionMask(
    val bitmap: ImageBitmap,
    val normLeft: Float,
    val normTop: Float,
    val normWidth: Float,
    val normHeight: Float
)

private data class CarLampMasks(
    val left: LampRegionMask,
    val right: LampRegionMask
)

/**
 * Renders the studio three-quarter rear car photo and illuminates ONLY the red and
 * black/dark-smoked pixels inside each taillight lens with crisp pure-white LED light,
 * without spilling onto the silver body, bumper, or studio background.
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
    val lampMasks = remember(carModel, carBitmap) {
        buildCarLampMasks(carModel, carBitmap)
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
            drawLampMask(
                mask = lampMasks.left,
                glow = ch0Glow.coerceIn(0f, 1f),
                offsetX = offsetX,
                offsetY = offsetY,
                drawnW = drawnW,
                drawnH = drawnH
            )
        }
        if (ch1Glow > 0.01f) {
            drawLampMask(
                mask = lampMasks.right,
                glow = ch1Glow.coerceIn(0f, 1f),
                offsetX = offsetX,
                offsetY = offsetY,
                drawnW = drawnW,
                drawnH = drawnH
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLampMask(
    mask: LampRegionMask,
    glow: Float,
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

    // Replace dark/red lens pixels cleanly with pure luminous white
    drawImage(
        image = mask.bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = srcSize,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = (0.96f * glow).coerceIn(0f, 1f),
        blendMode = BlendMode.SrcOver
    )

    // Subtle additive inner luminance strictly confined to the masked lens pixels
    drawImage(
        image = mask.bitmap,
        srcOffset = IntOffset.Zero,
        srcSize = srcSize,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(dstW, dstH),
        alpha = (0.35f * glow).coerceIn(0f, 1f),
        blendMode = BlendMode.Plus
    )
}

private fun buildCarLampMasks(
    carModel: CarModel,
    carBitmap: ImageBitmap
): CarLampMasks {
    val rawBitmap = carBitmap.asAndroidBitmap()
    val softwareBitmap = if (rawBitmap.config == Bitmap.Config.HARDWARE) {
        rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        rawBitmap
    }

    val (leftPoly, rightPoly) = lampPolygonsFor(carModel)
    val leftMask = extractRedAndBlackMask(softwareBitmap, leftPoly)
    val rightMask = extractRedAndBlackMask(softwareBitmap, rightPoly)

    if (softwareBitmap !== rawBitmap) {
        softwareBitmap.recycle()
    }
    return CarLampMasks(left = leftMask, right = rightMask)
}

private fun lampPolygonsFor(carModel: CarModel): Pair<List<Offset>, List<Offset>> {
    return when (carModel) {
        CarModel.PEUGEOT_405 -> Pair(
            listOf(
                Offset(0.362f, 0.571f),
                Offset(0.525f, 0.570f),
                Offset(0.542f, 0.678f),
                Offset(0.358f, 0.691f)
            ),
            listOf(
                Offset(0.866f, 0.512f),
                Offset(0.954f, 0.498f),
                Offset(0.959f, 0.598f),
                Offset(0.850f, 0.618f)
            )
        )

        CarModel.PEUGEOT_PARS -> Pair(
            listOf(
                Offset(0.362f, 0.575f),
                Offset(0.540f, 0.572f),
                Offset(0.552f, 0.678f),
                Offset(0.357f, 0.691f)
            ),
            listOf(
                Offset(0.870f, 0.515f),
                Offset(0.957f, 0.498f),
                Offset(0.961f, 0.599f),
                Offset(0.851f, 0.620f)
            )
        )

        CarModel.PEUGEOT_206 -> Pair(
            listOf(
                Offset(0.382f, 0.418f),
                Offset(0.442f, 0.415f),
                Offset(0.520f, 0.444f),
                Offset(0.546f, 0.498f),
                Offset(0.542f, 0.546f),
                Offset(0.455f, 0.542f),
                Offset(0.398f, 0.495f)
            ),
            listOf(
                Offset(0.898f, 0.382f),
                Offset(0.935f, 0.380f),
                Offset(0.937f, 0.498f),
                Offset(0.896f, 0.500f)
            )
        )

        CarModel.PRIDE_131 -> Pair(
            listOf(
                Offset(0.413f, 0.548f),
                Offset(0.552f, 0.542f),
                Offset(0.562f, 0.672f),
                Offset(0.411f, 0.678f)
            ),
            listOf(
                Offset(0.869f, 0.480f),
                Offset(0.942f, 0.470f),
                Offset(0.945f, 0.588f),
                Offset(0.865f, 0.598f)
            )
        )

        CarModel.DENA_PLUS -> Pair(
            listOf(
                Offset(0.415f, 0.429f),
                Offset(0.580f, 0.446f),
                Offset(0.612f, 0.592f),
                Offset(0.488f, 0.582f),
                Offset(0.440f, 0.522f)
            ),
            listOf(
                Offset(0.892f, 0.402f),
                Offset(0.939f, 0.396f),
                Offset(0.942f, 0.526f),
                Offset(0.874f, 0.550f)
            )
        )
    }
}

private fun extractRedAndBlackMask(
    src: Bitmap,
    normPoly: List<Offset>
): LampRegionMask {
    val imgW = src.width
    val imgH = src.height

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
        for (x in 0 until cropW) {
            if (!isPointInPolygon(x + 0.5f, y + 0.5f, polyPx)) continue
            val pixel = srcPixels[rowOffset + x]
            val r = AndroidColor.red(pixel)
            val g = AndroidColor.green(pixel)
            val b = AndroidColor.blue(pixel)

            val maxRgb = maxOf(r, maxOf(g, b))
            val darkAlpha = ((105f - maxRgb) / 22f).coerceIn(0f, 1f)
            val redAlpha = if (r > 70 && r > g * 1.72f && r > b * 1.38f) {
                ((r - maxOf(g * 1.55f, b * 1.25f)) / 26f).coerceIn(0f, 1f)
            } else {
                0f
            }

            val alpha = maxOf(darkAlpha, redAlpha)
            if (alpha > 0.02f) {
                val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
                outPixels[rowOffset + x] = AndroidColor.argb(aInt, 255, 255, 255)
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
        normHeight = cropH.toFloat() / imgH.toFloat()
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
