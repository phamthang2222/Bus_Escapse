package com.phamthang.base.core.ui.component

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.util.TypedValue
import android.view.animation.DecelerateInterpolator
import android.widget.CompoundButton
import android.widget.Switch
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.phamthang.base.R
import com.phamthang.base.core.extension.clickWithBounce
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Công tắc của game, dùng chung cho màn Setting và hộp thoại Settings trong lúc chơi.
 * Kích thước cố định theo Figma; padding đặt trong layout chỉ để vùng chạm rộng hơn.
 * Bóng của rãnh và núm được vẽ sẵn ra ảnh, vì Android cũ không vẽ được bóng mờ trực tiếp lên màn hình.
 */
class GameSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : CompoundButton(context, attrs, defStyleAttr) {

    private val trackWidth = dp(45.6f)
    private val trackHeight = dp(27.36f)
    private val thumbSize = dp(20.52f)
    private val thumbTop = dp(3.74f)
    private val thumbStartOff = dp(3.42f)
    private val thumbStartOn = dp(21.66f)
    private val thumbMargin = dp(8f)

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val trackOn by lazy { drawTrack(R.color.game_orange_start, R.color.game_orange_end) }
    private val trackOff by lazy { drawTrack(R.color.game_switch_off, R.color.game_switch_off) }
    private val thumb by lazy { drawThumb() }

    /** 0 là tắt, 1 là bật, ở giữa là lúc núm đang trượt. */
    private var progress = if (isChecked) 1f else 0f
    private var animator: ValueAnimator? = null

    init {
        isClickable = true
        isFocusable = true
        // performClick để TalkBack và cú chạm đi cùng một đường
        clickWithBounce { performClick() }
    }

    override fun setChecked(checked: Boolean) {
        val isChanged = checked != isChecked
        super.setChecked(checked)
        if (!isChanged) return
        animator?.cancel()
        val target = if (checked) 1f else 0f
        if (!isLaidOut) {
            progress = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = SLIDE_DURATION
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun getAccessibilityClassName(): CharSequence = Switch::class.java.name

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            ceil(trackWidth).toInt() + paddingLeft + paddingRight,
            ceil(trackHeight).toInt() + paddingTop + paddingBottom
        )
    }

    override fun onDraw(canvas: Canvas) {
        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat()
        if (progress < 1f) canvas.drawBitmap(trackOff, left, top, bitmapPaint)
        if (progress > 0f) {
            bitmapPaint.alpha = (progress * 255).roundToInt()
            canvas.drawBitmap(trackOn, left, top, bitmapPaint)
            bitmapPaint.alpha = 255
        }
        val thumbLeft = thumbStartOff + (thumbStartOn - thumbStartOff) * progress
        canvas.drawBitmap(thumb, left + thumbLeft - thumbMargin, top + thumbTop - thumbMargin, bitmapPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.end()
    }

    /** Rãnh bo tròn, tô chuyển màu từ trên xuống, có bóng lõm ở mép trên. */
    private fun drawTrack(@ColorRes topColor: Int, @ColorRes bottomColor: Int): Bitmap {
        val bitmap = createBitmap(ceil(trackWidth).toInt(), ceil(trackHeight).toInt())
        val canvas = Canvas(bitmap)
        val bounds = RectF(0f, 0f, trackWidth, trackHeight)
        val radius = trackHeight / 2
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, trackHeight, colorOf(topColor), colorOf(bottomColor), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(bounds, radius, radius, fill)

        // Bóng lõm: phần nằm ngoài rãnh đã dịch xuống, làm mờ rồi chỉ giữ lại trong rãnh
        val outside = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRect(-trackHeight, -trackHeight, trackWidth + trackHeight, trackHeight * 2, Path.Direction.CW)
            addRoundRect(RectF(bounds).apply { offset(0f, dp(1.8f)) }, radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) })
        canvas.drawPath(outside, shadowPaint(R.color.game_switch_shade, dp(2f)))
        return bitmap
    }

    /** Núm trắng kèm hai lớp bóng đổ; chừa [thumbMargin] quanh núm cho phần bóng. */
    private fun drawThumb(): Bitmap {
        val size = ceil(thumbSize + thumbMargin * 2).toInt()
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val radius = thumbSize / 2
        val center = thumbMargin + radius
        val shadowY = center + dp(2.37f)
        canvas.drawCircle(center, shadowY, radius, shadowPaint(R.color.game_switch_thumb_shadow, dp(6.3f)))
        canvas.drawCircle(center, shadowY, radius, shadowPaint(R.color.game_switch_thumb_edge, dp(0.8f)))
        canvas.drawCircle(center, center, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorOf(R.color.white) })
        return bitmap
    }

    /** [figmaBlur] là độ mờ ghi trên Figma, tức gấp đôi sigma; BlurMaskFilter tính sigma = 0,577 x bán kính + 0,5. */
    private fun shadowPaint(@ColorRes colorRes: Int, figmaBlur: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOf(colorRes)
        val radius = (figmaBlur / 2 - 0.5f) / 0.57735f
        if (radius > 0f) maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
    }

    private fun colorOf(@ColorRes colorRes: Int): Int = ContextCompat.getColor(context, colorRes)

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private companion object {
        const val SLIDE_DURATION = 180L
    }
}
