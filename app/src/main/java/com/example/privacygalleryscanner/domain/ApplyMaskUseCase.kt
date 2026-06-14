package com.example.privacygalleryscanner.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import com.example.privacygalleryscanner.core.AppDispatchers
import java.io.IOException
import kotlinx.coroutines.withContext

class ApplyMaskUseCase(
    context: Context,
    private val dispatchers: AppDispatchers,
) {
    private val appContext = context.applicationContext

    suspend operator fun invoke(
        sourceUri: Uri,
        maskRects: List<NormalizedMaskRect>,
        maskStyle: MaskStyle,
    ): Bitmap = withContext(dispatchers.default) {
        val bitmap = decodeMutableBitmap(sourceUri)
        val bitmapRects = maskRects.mapNotNull { rect ->
            rect.takeIf { it.isUsable() }?.toBitmapRect(bitmap.width, bitmap.height)
        }

        require(bitmapRects.isNotEmpty()) {
            "마스킹할 영역을 먼저 선택해 주세요."
        }

        when (maskStyle) {
            MaskStyle.BLUR -> bitmapRects.forEach { rect -> blurRect(bitmap, rect) }
            MaskStyle.BLACK_BOX -> drawBlackBoxes(bitmap, bitmapRects)
        }

        bitmap
    }

    private fun decodeMutableBitmap(uri: Uri): Bitmap {
        val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(
                ImageDecoder.createSource(appContext.contentResolver, uri),
            ) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            appContext.contentResolver.openInputStream(uri).use { inputStream ->
                if (inputStream == null) throw IOException("Unable to open image stream.")
                BitmapFactory.decodeStream(inputStream)
            }
        }

        return if (decoded.isMutable && decoded.config == Bitmap.Config.ARGB_8888) {
            decoded
        } else {
            decoded.copy(Bitmap.Config.ARGB_8888, true)
        }
    }

    private fun drawBlackBoxes(bitmap: Bitmap, rects: List<Rect>) {
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.BLACK
        }

        rects.forEach { rect ->
            canvas.drawRect(rect, paint)
        }
    }

    private fun blurRect(bitmap: Bitmap, rect: Rect) {
        val width = rect.width()
        val height = rect.height()
        if (width <= 1 || height <= 1) return

        val radius = minOf(DEFAULT_BLUR_RADIUS, maxOf(width, height) / 8).coerceAtLeast(MIN_BLUR_RADIUS)
        val source = IntArray(width * height)
        val temp = IntArray(width * height)
        val blurred = IntArray(width * height)

        bitmap.getPixels(source, 0, width, rect.left, rect.top, width, height)
        blurHorizontal(source, temp, width, height, radius)
        blurVertical(temp, blurred, width, height, radius)
        bitmap.setPixels(blurred, 0, width, rect.left, rect.top, width, height)
    }

    private fun blurHorizontal(
        source: IntArray,
        target: IntArray,
        width: Int,
        height: Int,
        radius: Int,
    ) {
        val windowSize = radius * 2 + 1
        for (y in 0 until height) {
            var alphaSum = 0
            var redSum = 0
            var greenSum = 0
            var blueSum = 0

            for (offset in -radius..radius) {
                val pixel = source[y * width + offset.coerceIn(0, width - 1)]
                alphaSum += Color.alpha(pixel)
                redSum += Color.red(pixel)
                greenSum += Color.green(pixel)
                blueSum += Color.blue(pixel)
            }

            for (x in 0 until width) {
                target[y * width + x] = Color.argb(
                    alphaSum / windowSize,
                    redSum / windowSize,
                    greenSum / windowSize,
                    blueSum / windowSize,
                )

                if (x == width - 1) continue

                val removePixel = source[y * width + (x - radius).coerceIn(0, width - 1)]
                val addPixel = source[y * width + (x + radius + 1).coerceIn(0, width - 1)]
                alphaSum += Color.alpha(addPixel) - Color.alpha(removePixel)
                redSum += Color.red(addPixel) - Color.red(removePixel)
                greenSum += Color.green(addPixel) - Color.green(removePixel)
                blueSum += Color.blue(addPixel) - Color.blue(removePixel)
            }
        }
    }

    private fun blurVertical(
        source: IntArray,
        target: IntArray,
        width: Int,
        height: Int,
        radius: Int,
    ) {
        val windowSize = radius * 2 + 1
        for (x in 0 until width) {
            var alphaSum = 0
            var redSum = 0
            var greenSum = 0
            var blueSum = 0

            for (offset in -radius..radius) {
                val pixel = source[offset.coerceIn(0, height - 1) * width + x]
                alphaSum += Color.alpha(pixel)
                redSum += Color.red(pixel)
                greenSum += Color.green(pixel)
                blueSum += Color.blue(pixel)
            }

            for (y in 0 until height) {
                target[y * width + x] = Color.argb(
                    alphaSum / windowSize,
                    redSum / windowSize,
                    greenSum / windowSize,
                    blueSum / windowSize,
                )

                if (y == height - 1) continue

                val removePixel = source[(y - radius).coerceIn(0, height - 1) * width + x]
                val addPixel = source[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                alphaSum += Color.alpha(addPixel) - Color.alpha(removePixel)
                redSum += Color.red(addPixel) - Color.red(removePixel)
                greenSum += Color.green(addPixel) - Color.green(removePixel)
                blueSum += Color.blue(addPixel) - Color.blue(removePixel)
            }
        }
    }

    private companion object {
        const val DEFAULT_BLUR_RADIUS = 24
        const val MIN_BLUR_RADIUS = 4
    }
}
