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
    private val density get() = resources.displayMetrics.density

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
        val cell = max(2f, cellDp * density)
        val gapX = hSpaceDp * density
        val gapY = vSpaceDp * density
        val stepX = cell + gapX
        val stepY = cell + gapY
        val ratio = coverage / 100f
        val nominal = if (blockDp > 0) blockDp * density else cell * sqrt(ratio)
        val side = min(cell, nominal).coerceAtLeast(0.5f)

        var y = -stepY + shiftY
        var row = -1
        while (y < height + stepY) {
            var x = -stepX + shiftX
            var col = -1
            while (x < width + stepX) {
                when (pattern) {
                    1 -> { // checkerboard: selected cells are solid; the selected fraction tracks requested coverage.
                        val selected = ((row + col) and 1) == 0
                        if (selected && coverage <= 50) {
                            val checkerSide = min(cell, cell * sqrt((ratio * 2f).coerceAtMost(1f)))
                            canvas.drawRect(x, y, x + checkerSide, y + checkerSide, paint)
                        } else if (coverage > 50) {
                            val checkerSide = cell * sqrt(ratio)
                            canvas.drawRect(x, y, x + checkerSide, y + checkerSide, paint)
                        }
                    }
                    3 -> { // diagonal hatch, with stripe width set by coverage.
                        val stripeWidth = stepX * ratio
                        val period = max(stepX, stepY) * 2f
                        val phase = ((x + y) % period + period) % period
                        if (phase < stripeWidth * 2f) {
                            canvas.drawRect(x, y, x + cell, y + cell, paint)
                        }
                    }
                    4 -> { // custom: cell size, block size and spacing are independently adjustable.
                        val customSide = if (blockDp > 0) min(cell, blockDp * density) else side
                        canvas.drawRect(x, y, x + customSide, y + customSide, paint)
                    }
                    else -> canvas.drawRect(x, y, x + side, y + side, paint)
                }
                x += stepX
                col++
            }
            y += stepY
            row++
        }
        if (dimAlpha > 0) {
            paint.alpha = (dimAlpha * 255 / 100).coerceIn(0, 204)
            canvas.drawColor(Color.BLACK, android.graphics.PorterDuff.Mode.SRC_OVER)
            // The combined mode's optional uniform layer is deliberately drawn separately.
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.alpha = 255
        }
    }
}
