package com.example.privacygalleryscanner.domain

import android.graphics.Rect
import kotlin.math.ceil
import kotlin.math.floor

data class NormalizedMaskRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun orderedClamped(): NormalizedMaskRect {
        val orderedLeft = minOf(left, right).coerceIn(0f, 1f)
        val orderedTop = minOf(top, bottom).coerceIn(0f, 1f)
        val orderedRight = maxOf(left, right).coerceIn(0f, 1f)
        val orderedBottom = maxOf(top, bottom).coerceIn(0f, 1f)
        return NormalizedMaskRect(
            left = orderedLeft,
            top = orderedTop,
            right = orderedRight,
            bottom = orderedBottom,
        )
    }

    fun isUsable(minNormalizedSize: Float = MIN_NORMALIZED_SIZE): Boolean {
        val rect = orderedClamped()
        return rect.right - rect.left >= minNormalizedSize &&
            rect.bottom - rect.top >= minNormalizedSize
    }

    fun toBitmapRect(bitmapWidth: Int, bitmapHeight: Int): Rect? {
        if (bitmapWidth <= 0 || bitmapHeight <= 0) return null

        val rect = orderedClamped()
        val pixelLeft = floor(rect.left * bitmapWidth).toInt().coerceIn(0, bitmapWidth - 1)
        val pixelTop = floor(rect.top * bitmapHeight).toInt().coerceIn(0, bitmapHeight - 1)
        val pixelRight = ceil(rect.right * bitmapWidth).toInt().coerceIn(pixelLeft + 1, bitmapWidth)
        val pixelBottom = ceil(rect.bottom * bitmapHeight).toInt().coerceIn(pixelTop + 1, bitmapHeight)

        if (pixelRight <= pixelLeft || pixelBottom <= pixelTop) return null
        return Rect(pixelLeft, pixelTop, pixelRight, pixelBottom)
    }

    private companion object {
        const val MIN_NORMALIZED_SIZE = 0.005f
    }
}
