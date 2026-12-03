package com.glassesai.display

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

/**
 * Phone-screen mock of the glasses display: black (transparent on real glasses),
 * green monospaced text, sized so exactly [cols] characters fit on a line.
 */
class HudView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var cols = 30
    var rows = 4
    private var lines: List<String> = emptyList()
    private var footer = ""

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(80, 255, 120)
        typeface = Typeface.MONOSPACE
    }
    private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(40, 140, 70)
        typeface = Typeface.MONOSPACE
    }
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 60, 40)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    fun setPage(newLines: List<String>, pageIndex: Int, pageCount: Int) {
        lines = newLines
        footer = if (pageCount > 1) "${pageIndex + 1}/$pageCount" else ""
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val charW = w * 0.9f / cols
        val lineH = charW / 0.6f * 1.25f
        val h = (lineH * (rows + 1) + 48).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        canvas.drawRect(1.5f, 1.5f, width - 1.5f, height - 1.5f, framePaint)
        val pad = width * 0.05f
        // Monospace glyphs are ~0.6 of the text size wide.
        val size = (width - 2 * pad) / cols / 0.6f
        textPaint.textSize = size
        footerPaint.textSize = size * 0.6f
        val lineH = size * 1.25f
        var y = pad + size
        for (line in lines.take(rows)) {
            canvas.drawText(line, pad, y, textPaint)
            y += lineH
        }
        if (footer.isNotEmpty()) {
            val fw = footerPaint.measureText(footer)
            canvas.drawText(footer, width - pad - fw, height - pad * 0.6f, footerPaint)
        }
    }
}
