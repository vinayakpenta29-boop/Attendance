package com.vivah.biodatamaker.ui

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import com.vivah.biodatamaker.model.BiodataState
import com.vivah.biodatamaker.pdf.A4BiodataRenderer

/**
 * Live interactive preview locked strictly to ISO A4 Portrait ratio (210 : 297).
 */
class BiodataPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var state: BiodataState? = null
        set(value) {
            field = value
            invalidate()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * (A4BiodataRenderer.A4_HEIGHT_PT.toFloat() / A4BiodataRenderer.A4_WIDTH_PT.toFloat())).toInt()
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val currentState = state ?: return
        val scaleX = width.toFloat() / A4BiodataRenderer.A4_WIDTH_PT.toFloat()
        val scaleY = height.toFloat() / A4BiodataRenderer.A4_HEIGHT_PT.toFloat()
        canvas.save()
        canvas.scale(scaleX, scaleY)
        A4BiodataRenderer.drawA4Page(context, canvas, currentState)
        canvas.restore()
    }
}
