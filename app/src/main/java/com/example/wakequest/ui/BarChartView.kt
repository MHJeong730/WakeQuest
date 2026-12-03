package com.example.wakequest.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.example.wakequest.R
import kotlin.math.min

/** 값 7개 정도를 막대로 그리는 단순한 차트. 값이 0인 날은 회색 짧은 막대. */
class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: List<Int> = emptyList()
    private var labels: List<String> = emptyList()
    private var formatValue: (Int) -> String = { it.toString() }

    private val density = resources.displayMetrics.density
    private val rect = RectF()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.wakequest_orange)
    }
    private val emptyBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chip_inactive_bg)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_secondary)
        textSize = sp(12f)
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_primary)
        textSize = sp(11f)
        textAlign = Paint.Align.CENTER
    }

    fun setData(values: List<Int>, labels: List<String>, formatValue: (Int) -> String) {
        this.values = values
        this.labels = labels
        this.formatValue = formatValue
        contentDescription = labels.zip(values).joinToString { (label, value) -> "$label ${formatValue(value)}" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val labelArea = labelPaint.textSize + 8 * density
        val valueArea = valuePaint.textSize + 8 * density
        val chartTop = paddingTop + valueArea
        val chartBottom = height - paddingBottom - labelArea
        val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)
        val slot = (width - paddingLeft - paddingRight).toFloat() / values.size
        val barWidth = slot * 0.5f
        val radius = min(barWidth / 2f, 6 * density)
        val minBar = 4 * density
        val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1

        values.forEachIndexed { index, value ->
            val centerX = paddingLeft + slot * (index + 0.5f)
            val barHeight = if (value > 0) (chartHeight * value / max).coerceAtLeast(minBar) else minBar
            rect.set(centerX - barWidth / 2f, chartBottom - barHeight, centerX + barWidth / 2f, chartBottom)
            canvas.drawRoundRect(rect, radius, radius, if (value > 0) barPaint else emptyBarPaint)
            if (value > 0) {
                canvas.drawText(formatValue(value), centerX, chartBottom - barHeight - 4 * density, valuePaint)
            }
            labels.getOrNull(index)?.let {
                canvas.drawText(it, centerX, height - paddingBottom - 4 * density, labelPaint)
            }
        }
    }

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
}
