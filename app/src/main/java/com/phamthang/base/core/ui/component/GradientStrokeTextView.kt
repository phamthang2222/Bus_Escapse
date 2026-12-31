package com.phamthang.base.core.ui.component

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.withStyledAttributes
import androidx.core.graphics.withTranslation
import com.phamthang.base.R

/**
 * Chữ có viền nằm ngoài nét, bóng đổ liền xuống dưới và có thể tô chuyển màu, giống chữ trên Figma.
 * Trong XML dùng strokeColor, strokeWidth, textShadowColor, textShadowDy; các kiểu có sẵn ở Text.Game.
 */
class GradientStrokeTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var strokeColor = Color.TRANSPARENT
    private var strokeWidth = 0f
    private var textShadowColor = Color.TRANSPARENT
    private var textShadowDy = 0f
    private var gradientColors: IntArray? = null
    private var isVerticalGradient = false

    init {
        context.withStyledAttributes(attrs, R.styleable.StrokeTextView, defStyleAttr) {
            strokeColor = getColor(R.styleable.StrokeTextView_strokeColor, strokeColor)
            strokeWidth = getDimension(R.styleable.StrokeTextView_strokeWidth, strokeWidth)
            textShadowColor = getColor(R.styleable.StrokeTextView_textShadowColor, textShadowColor)
            textShadowDy = getDimension(R.styleable.StrokeTextView_textShadowDy, textShadowDy)
        }
    }

    override fun onDraw(canvas: Canvas) {
        paint.shader = null
        if (textShadowDy != 0f) drawOutline(canvas, textShadowColor, textShadowDy)
        if (strokeWidth > 0f) drawOutline(canvas, strokeColor, 0f)
        paint.style = Paint.Style.FILL
        paint.shader = createGradient()
        super.onDraw(canvas)
    }

    /** Vẽ chữ cùng viền bằng một màu, lệch xuống [dy]. */
    private fun drawOutline(canvas: Canvas, color: Int, dy: Float) {
        val textLayout = layout ?: return
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = strokeWidth * 2
        paint.color = color
        canvas.withTranslation(totalPaddingLeft.toFloat(), totalPaddingTop + dy) { textLayout.draw(this) }
    }

    private fun createGradient(): Shader? = gradientColors?.let { colors ->
        val endX = if (isVerticalGradient) 0f else width.toFloat()
        val endY = if (isVerticalGradient) height.toFloat() else 0f
        LinearGradient(0f, 0f, endX, endY, colors, null, Shader.TileMode.CLAMP)
    }

    fun setGradientColors(colors: IntArray, isVertical: Boolean = false) {
        gradientColors = colors
        isVerticalGradient = isVertical
        invalidate()
    }

    /** [width] là bề dày viền bên ngoài nét chữ, tính bằng pixel. */
    fun setStroke(color: Int, width: Float) {
        strokeColor = color
        strokeWidth = width
        invalidate()
    }

    fun setShadow(color: Int, dy: Float) {
        textShadowColor = color
        textShadowDy = dy
        invalidate()
    }
}
