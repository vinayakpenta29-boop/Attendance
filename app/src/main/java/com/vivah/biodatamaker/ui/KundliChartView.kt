package com.vivah.biodatamaker.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.vivah.biodatamaker.model.AppLanguage
import com.vivah.biodatamaker.model.KundliData

/**
 * Draws the traditional North Indian curved-petal Lagna Kundli (लग्न कुंडली)
 * with red Rashi numbers and blue Planet symbols + degree superscripts.
 */
class KundliChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var kundliData: KundliData? = null
        set(value) {
            field = value
            invalidate()
        }

    var language: AppLanguage = AppLanguage.MARATHI
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val data = kundliData ?: return
        drawKundli(canvas, RectF(4f, 4f, width - 4f, height - 4f), data, language)
    }

    companion object {
        private val DEVANAGARI_DIGITS = arrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

        fun formatNumber(num: Int, lang: AppLanguage): String {
            val s = num.toString()
            if (lang == AppLanguage.ENGLISH) return s
            return buildString {
                for (ch in s) {
                    if (ch in '0'..'9') append(DEVANAGARI_DIGITS[ch - '0']) else append(ch)
                }
            }
        }

        fun drawKundli(
            canvas: Canvas,
            bounds: RectF,
            data: KundliData,
            lang: AppLanguage
        ) {
            val l = bounds.left
            val t = bounds.top
            val r = bounds.right
            val b = bounds.bottom
            val w = bounds.width()
            val h = bounds.height()
            val cx = l + w * 0.5f
            val cy = t + h * 0.5f

            val qx1 = l + w * 0.25f
            val qx3 = l + w * 0.75f
            val qy1 = t + h * 0.25f
            val qy3 = t + h * 0.75f

            // Fill crisp white chart card
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(bounds, w * 0.04f, w * 0.04f, bgPaint)

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.008f).coerceAtLeast(1.2f)
            }

            // Outer rounded border
            canvas.drawRoundRect(bounds, w * 0.04f, w * 0.04f, linePaint)

            // Main diagonals
            canvas.drawLine(l, t, r, b, linePaint)
            canvas.drawLine(r, t, l, b, linePaint)

            // Curved Lotus-Petal Inner Diamond (matches reference image 2)
            val curveBulgeX = w * 0.055f
            val curveBulgeY = h * 0.055f

            val petalPath = Path().apply {
                // Top-Center to Left-Center
                moveTo(cx, t)
                quadTo(qx1 + curveBulgeX, qy1 + curveBulgeY, l, cy)
                // Left-Center to Bottom-Center
                quadTo(qx1 + curveBulgeX, qy3 - curveBulgeY, cx, b)
                // Bottom-Center to Right-Center
                quadTo(qx3 - curveBulgeX, qy3 - curveBulgeY, r, cy)
                // Right-Center to Top-Center
                quadTo(qx3 - curveBulgeX, qy1 + curveBulgeY, cx, t)
                close()
            }
            canvas.drawPath(petalPath, linePaint)

            val rashiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DC2626")
                textSize = h * 0.068f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val planetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D4ED8")
                textSize = h * 0.072f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val degPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E40AF")
                textSize = h * 0.042f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.LEFT
            }

            // Anchor coordinates for Rashi numbers (houses 1..12)
            val rashiCoords = arrayOf(
                cx to (t + h * 0.43f),         // House 1 (Top Center Diamond)
                (l + w * 0.25f) to (t + h * 0.22f), // House 2 (Top Left Triangle)
                (l + w * 0.08f) to (t + h * 0.27f), // House 3 (Upper Left Side)
                (l + w * 0.42f) to (cy + h * 0.02f),// House 4 (Left Center Diamond)
                (l + w * 0.08f) to (b - h * 0.22f), // House 5 (Lower Left Side)
                (l + w * 0.25f) to (b - h * 0.16f), // House 6 (Bottom Left Triangle)
                cx to (b - h * 0.37f),         // House 7 (Bottom Center Diamond)
                (r - w * 0.25f) to (b - h * 0.16f), // House 8 (Bottom Right Triangle)
                (r - w * 0.08f) to (b - h * 0.22f), // House 9 (Lower Right Side)
                (r - w * 0.42f) to (cy + h * 0.02f),// House 10 (Right Center Diamond)
                (r - w * 0.08f) to (t + h * 0.27f), // House 11 (Upper Right Side)
                (r - w * 0.25f) to (t + h * 0.22f)  // House 12 (Top Right Triangle)
            )

            // Anchor coordinates for Planets inside each house
            val planetCoords = arrayOf(
                cx to (t + h * 0.26f),              // House 1
                (l + w * 0.25f) to (t + h * 0.12f), // House 2
                (l + w * 0.12f) to (t + h * 0.44f), // House 3
                (l + w * 0.25f) to (cy + h * 0.02f),// House 4
                (l + w * 0.12f) to (b - h * 0.36f), // House 5
                (l + w * 0.25f) to (b - h * 0.07f), // House 6
                cx to (b - h * 0.20f),              // House 7
                (r - w * 0.25f) to (b - h * 0.07f), // House 8
                (r - w * 0.12f) to (b - h * 0.36f), // House 9
                (r - w * 0.25f) to (cy + h * 0.02f),// House 10
                (r - w * 0.12f) to (t + h * 0.44f), // House 11
                (r - w * 0.25f) to (t + h * 0.12f)  // House 12
            )

            for (house in 1..12) {
                val rashiNum = ((data.lagnaRashi - 1 + (house - 1)) % 12) + 1
                val (rx, ry) = rashiCoords[house - 1]
                canvas.drawText(formatNumber(rashiNum, lang), rx, ry, rashiPaint)

                val planets = data.housePlanets[house].orEmpty()
                if (planets.isNotEmpty()) {
                    val (px, py) = planetCoords[house - 1]
                    val spacing = w * 0.085f
                    val startX = px - ((planets.size - 1) * spacing) / 2f
                    planets.forEachIndexed { idx, p ->
                        val itemX = startX + idx * spacing
                        val symbol = if (lang == AppLanguage.MARATHI) p.shortMr else p.shortEn
                        val degStr = formatNumber(p.degreeInSign, lang)
                        canvas.drawText(symbol, itemX, py, planetPaint)
                        val symHalfW = planetPaint.measureText(symbol) * 0.52f
                        canvas.drawText(degStr, itemX + symHalfW, py - h * 0.032f, degPaint)
                    }
                }
            }
        }
    }
}
