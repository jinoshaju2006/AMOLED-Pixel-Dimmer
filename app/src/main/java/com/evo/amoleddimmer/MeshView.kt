package com.evo.amoleddimmer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class MeshView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.FILL
        isAntiAlias = false
    }
    private var coverage = 50
    private var pattern = 0
    private var cellDp = 6
    private var blockDp = 4
    private var hSpaceDp = 0
    private var vSpaceDp = 0
    private var shiftX = 0f
    private var shiftY = 0f
    private var dimAlpha = 0
    private val clearPaint = Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }\n    private val density get() = resources.displayMetrics.density

    fun configure(prefs: android.content.SharedPreferences) {
        coverage = prefs.getInt(DimmerPrefs.COVERAGE, 50).coerceIn(1, 95)
        pattern = prefs.getInt(DimmerPrefs.PATTERN, 0).coerceIn(0, 4)
        cellDp = prefs.getInt(DimmerPrefs.CELL, if (pattern == 2) 3 else 6).coerceIn(2, 40)
        blockDp = prefs.getInt(DimmerPrefs.BLOCK, 0).coerceIn(0, 40)
        hSpaceDp = prefs.getInt(DimmerPrefs.HSPACE, 0).coerceIn(0, 40)
        vSpaceDp = prefs.getInt(DimmerPrefs.VSPACE, 0).coerceIn(0, 40)
        dimAlpha = if (prefs.getInt(DimmerPrefs.MODE, 0) == 1) prefs.getInt(DimmerPrefs.COMBINED_ALPHA, 18).coerceIn(0, 80) else 0
        invalidate()
    }

    fun shift(dx: Float, dy: Float) {
        shiftX = (shiftX + dx) % max(1f, cellDp * density)
        shiftY = (shiftY + dy) % max(1f, cellDp * density)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        val cell = max(2f, cellDp * density)
        val gapX = hSpaceDp * density
        val gapY = vSpaceDp * density
        val stepX = cell + gapX
        val stepY = cell + gapY
        val ratio = coverage / 100f
        val targetW = stepX * sqrt(ratio)
        val targetH = stepY * sqrt(ratio)
        val customW = if (blockDp > 0) max(stepX * ratio, min(stepX, blockDp * density)) else targetW
        val customH = if (blockDp > 0) min(stepY, (stepX * stepY * ratio / max(0.5f, customW))) else targetH

        var y = -stepY + shiftY
        var row = -1
        while (y < height + stepY) {
            var x = -stepX + shiftX
            var col = -1
            while (x < width + stepX) {
                when (pattern) {
                    1 -> { // Alternating checker cells; cell-area math keeps the requested coverage.
                        if (coverage <= 50) {
                            val sideRatio = sqrt((ratio * 2f).coerceAtMost(1f))
                            if (((row + col) and 1) == 0) {
                                canvas.drawRect(x, y, x + stepX * sideRatio, y + stepY * sideRatio, paint)
                            }
                        } else {
                            canvas.drawRect(x, y, x + targetW, y + targetH, paint)
                        }
                    }
                    3 -> { // Diagonal triangular mesh. Triangle area is exactly the requested fraction per tile.
                        val path = android.graphics.Path()
                        if (ratio <= 0.5f) {
                            val legX = stepX * sqrt(2f * ratio)
                            val legY = stepY * sqrt(2f * ratio)
                            if (((row + col) and 1) == 0) {
                                path.moveTo(x, y); path.lineTo(x + legX, y); path.lineTo(x, y + legY)
                            } else {
                                path.moveTo(x + stepX, y + stepY); path.lineTo(x + stepX - legX, y + stepY); path.lineTo(x + stepX, y + stepY - legY)
                            }
                            path.close()
                            canvas.drawPath(path, paint)
                        } else {
                            canvas.drawRect(x, y, x + stepX, y + stepY, paint)
                            val clearPaint = Paint().apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }
                            val legX = stepX * sqrt(2f * (1f-ratio))
                            val legY = stepY * sqrt(2f * (1f-ratio))
                            if (((row + col) and 1) == 0) {
                                path.moveTo(x, y); path.lineTo(x + legX, y); path.lineTo(x, y + legY)
                            } else {
                                path.moveTo(x + stepX, y + stepY); path.lineTo(x + stepX - legX, y + stepY); path.lineTo(x + stepX, y + stepY - legY)
                            }
                            path.close()
                            canvas.drawPath(path, clearPaint)
                        }
                    }
                    4 -> canvas.drawRect(x, y, x + customW, y + customH, paint)
                    else -> canvas.drawRect(x, y, x + targetW, y + targetH, paint)
                }
                x += stepX
                col++
            }
            y += stepY
            row++
        }
        if (dimAlpha > 0) {
            paint.alpha = (dimAlpha * 255 / 100).coerceIn(0, 204)
            // The combined mode's optional uniform layer is deliberately drawn separately.
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.alpha = 255
        }
    }
}
