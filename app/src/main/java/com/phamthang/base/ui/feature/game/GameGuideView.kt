package com.phamthang.base.ui.feature.game

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Region
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.databinding.ViewGameGuideBinding
import com.phamthang.base.ui.feature.game.scene.GuideTarget

/**
 * Lớp hướng dẫn chạm: làm tối cả màn hình, chừa lại chiếc xe cần chạm, kèm bàn tay và câu nhắc.
 * Chạm vào xe thì sân chơi bên dưới nhận được, chạm chỗ khác thì không có gì xảy ra.
 */
class GameGuideView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val binding = ViewGameGuideBinding.inflate(LayoutInflater.from(context), this)
    private val density = resources.displayMetrics.density
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.game_guide_scrim)
        pathEffect = CornerPathEffect(HOLE_CORNER_DP * density)
    }
    private val scrim = Path().apply { fillType = Path.FillType.EVEN_ODD }
    private val hole = Path()
    private val holeBounds = RectF()
    private val holeRegion = Region()
    private var handAnimator: Animator? = null

    init {
        setWillNotDraw(false)
    }

    fun show(target: GuideTarget, message: String) {
        binding.tvGuide.text = message
        isVisible = true
        doOnLayout { place(target) }
        startHand()
    }

    fun hide() {
        isVisible = false
        stopHand()
    }

    private fun place(target: GuideTarget) {
        hole.rewind()
        target.outline.forEachIndexed { index, point ->
            if (index == 0) hole.moveTo(point.x, point.y) else hole.lineTo(point.x, point.y)
        }
        hole.close()
        hole.computeBounds(holeBounds, true)
        holeRegion.setPath(hole, Region(0, 0, width, height))

        // Viền ngoài vẽ rộng hơn màn hình để hiệu ứng bo góc không làm hở bốn góc
        val outside = HOLE_CORNER_DP * density * 2
        scrim.rewind()
        scrim.addRect(-outside, -outside, width + outside, height + outside, Path.Direction.CW)
        scrim.addPath(hole)

        placeHand()
        placeMessage()
        invalidate()
    }

    /** Đầu ngón tay nằm ở phần dưới bên phải của xe để không che mũi tên. */
    private fun placeHand() = with(binding.ivHand) {
        pivotX = width * FINGER_TIP_X
        pivotY = height * FINGER_TIP_Y
        x = holeBounds.centerX() + holeBounds.width() * FINGER_OFFSET - pivotX
        y = holeBounds.centerY() + holeBounds.height() * FINGER_OFFSET - pivotY
    }

    /** Câu nhắc nằm giữa màn hình như thiết kế, hoặc ngay trên xe nếu chỗ đó đè lên xe. */
    private fun placeMessage() = with(binding.tvGuide) {
        val aboveBus = holeBounds.top - MESSAGE_GAP_DP * density - height
        y = minOf(this@GameGuideView.height * MESSAGE_TOP, aboveBus)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawPath(scrim, scrimPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = !holeRegion.contains(event.x.toInt(), event.y.toInt())

    private fun startHand() {
        if (handAnimator != null) return
        handAnimator = ObjectAnimator.ofPropertyValuesHolder(
            binding.ivHand,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, HAND_PRESSED_SCALE),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, HAND_PRESSED_SCALE)
        ).apply {
            duration = HAND_PRESS_MILLIS
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun stopHand() {
        handAnimator?.cancel()
        handAnimator = null
    }

    override fun onDetachedFromWindow() {
        stopHand()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val HOLE_CORNER_DP = 8f
        const val MESSAGE_GAP_DP = 16f

        /** Vị trí câu nhắc theo chiều cao màn hình: 323/800 trên Figma. */
        const val MESSAGE_TOP = 0.404f

        /** Vị trí đầu ngón tay trong ảnh bàn tay. */
        const val FINGER_TIP_X = 0.577f
        const val FINGER_TIP_Y = 0.06f

        /** Đầu ngón tay lệch khỏi tâm xe bao nhiêu phần kích thước xe. */
        const val FINGER_OFFSET = 0.3f
        const val HAND_PRESSED_SCALE = 0.86f
        const val HAND_PRESS_MILLIS = 450L
    }
}
