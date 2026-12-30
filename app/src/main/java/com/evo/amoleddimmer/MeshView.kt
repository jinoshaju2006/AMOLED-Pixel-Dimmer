package com.evo.amoleddimmer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class MeshView(context: Context) : View(context) {
    private val paint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL; isAntiAlias = false }
    private val clearPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private var coverage = 50
    private var pattern = 0
    private var orientation = 0
    private var cellDp = 6
    private var blockDp = 0
    private var hSpaceDp = 0
    private var vSpaceDp = 0
    private var shiftX = 0f
    private var shiftY = 0f
    private var dimAlpha = 0
    private val density get() = resources.displayMetrics.density

    fun configure(prefs: android.content.SharedPreferences) {
        coverage = prefs.getInt(DimmerPrefs.COVERAGE, 50).coerceIn(1, 95)
        pattern = prefs.getInt(DimmerPrefs.PATTERN, 0).coerceIn(0, 4)
        orientation = prefs.getInt(DimmerPrefs.ORIENTATION, 0).coerceIn(0, 3)
        cellDp = prefs.getInt(DimmerPrefs.CELL, 6).coerceIn(2, 40)
        blockDp = prefs.getInt(DimmerPrefs.BLOCK, 0).coerceIn(0, 40)
        hSpaceDp = prefs.getInt(DimmerPrefs.HSPACE, 0).coerceIn(0, 40)
        vSpaceDp = prefs.getInt(DimmerPrefs.VSPACE, 0).coerceIn(0, 40)
        dimAlpha = if (prefs.getInt(DimmerPrefs.MODE, 0) == 1) prefs.getInt(DimmerPrefs.COMBINED_ALPHA, 18).coerceIn(0, 80) else 0
        invalidate()
    }

    fun shift(dx: Float, dy: Float) {
        val periodX = max(1f, (cellDp + hSpaceDp) * density)
        val periodY = max(1f, (cellDp + vSpaceDp) * density)
        shiftX = (shiftX + dx) % periodX
        shiftY = (shiftY + dy) % periodY
        invalidate()
    }

    private fun triangle(path: Path, x: Float, y: Float, w: Float, h: Float, corner: Int, legX: Float, legY: Float) {
        when (corner) {
            0 -> { path.moveTo(x,y); path.lineTo(x+legX,y); path.lineTo(x,y+legY) }
            1 -> { path.moveTo(x+w,y); path.lineTo(x+w-legX,y); path.lineTo(x+w,y+legY) }
            2 -> { path.moveTo(x+w,y+h); path.lineTo(x+w-legX,y+h); path.lineTo(x+w,y+h-legY) }
            else -> { path.moveTo(x,y+h); path.lineTo(x+legX,y+h); path.lineTo(x,y+h-legY) }
        }
        path.close()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val baseCell = max(2f, cellDp * density)
        val cell = if (pattern == 2) max(2f, baseCell * 0.5f) else baseCell
        val stepX = cell + hSpaceDp * density
        val stepY = cell + vSpaceDp * density
        val ratio = coverage / 100f
        val targetW = stepX * sqrt(ratio)
        val targetH = stepY * sqrt(ratio)
        val customW = if (blockDp > 0) max(stepX * ratio, min(stepX, blockDp * density)) else targetW
        val customH = if (blockDp > 0) min(stepY, stepX * stepY * ratio / max(0.5f, customW)) else targetH

        var y = -stepY + shiftY
        var row = -1
        while (y < height + stepY) {
            var x = -stepX + shiftX
            var col = -1
            while (x < width + stepX) {
                when (pattern) {
                    1 -> {
                        if (coverage <= 50) {
                            val side = sqrt(ratio * 2f)
                            if (((row + col) and 1) == 0) {
                                canvas.drawRect(x, y, x + stepX * side, y + stepY * side, paint)
                            }
                        } else {
                            canvas.drawRect(x,y,x+stepX,y+stepY,paint)
                            if (((row + col) and 1) == 0) {
                                val hole = sqrt(2f * (1f-ratio))
                                canvas.drawRect(x,y,x+stepX*hole,y+stepY*hole,clearPaint)
                            }
                        }
                    }
                    3 -> {
                        val corner = (orientation + row + col + 8) % 4
                        val path = Path()
                        if (ratio <= 0.5f) {
                            val legX = stepX * sqrt(2f * ratio)
                            val legY = stepY * sqrt(2f * ratio)
                            triangle(path,x,y,stepX,stepY,corner,legX,legY)
                            canvas.drawPath(path,paint)
                        } else {
                            canvas.drawRect(x,y,x+stepX,y+stepY,paint)
                            val legX = stepX * sqrt(2f * (1f-ratio))
                            val legY = stepY * sqrt(2f * (1f-ratio))
                            triangle(path,x,y,stepX,stepY,corner,legX,legY)
                            canvas.drawPath(path,clearPaint)
                        }
                    }
                    4 -> canvas.drawRect(x,y,x+customW,y+customH,paint)
                    else -> canvas.drawRect(x,y,x+customW,y+customH,paint)
                }
                x += stepX
                col++
            }
            y += stepY
            row++
        }
        if (dimAlpha > 0) {
            paint.alpha = (dimAlpha * 255 / 100).coerceIn(0,204)
            canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint)
            paint.alpha = 255
        }
    }
}
