package com.phamthang.base.ui.feature.game

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Region
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import com.phamthang.base.R
import com.phamthang.base.ui.feature.game.scene.ScreenPoint
import com.phamthang.base.ui.feature.game.scene.TowChoice

/**
 * Lớp chọn xe để kéo, phủ kín sân chơi. Chạm vào xe nào ở bến thì báo qua [onChoiceClick];
 * xe đang chọn có viền vàng và dấu tick. Sân chơi bên dưới không nhận được lần chạm nào.
 */
class TowSelectView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onChoiceClick: ((TowChoice) -> Unit)? = null

    var choices: List<TowChoice> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var selectedBusId: Int? = null
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val outline = Path()
    private val corners = CornerPathEffect(CORNER_DP * density)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.game_tow_selected_fill)
        pathEffect = corners
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.game_tow_selected)
        style = Paint.Style.STROKE
        strokeWidth = STROKE_DP * density
        pathEffect = corners
    }
    private val check = AppCompatResources.getDrawable(context, R.drawable.ic_game_tow_check)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val selected = choices.firstOrNull { it.busId == selectedBusId } ?: return
        outline.trace(selected.outline)
        canvas.drawPath(outline, fillPaint)
        canvas.drawPath(outline, strokePaint)
        drawCheck(canvas, selected.outline)
    }

    /** Dấu tick nằm ở góc trên bên phải của xe. */
    private fun drawCheck(canvas: Canvas, points: List<ScreenPoint>) {
        val icon = check ?: return
        val anchor = points.maxByOrNull { it.x - it.y } ?: return
        val left = (anchor.x - icon.intrinsicWidth / 2f).toInt()
        val top = (anchor.y - icon.intrinsicHeight / 2f).toInt()
        icon.setBounds(left, top, left + icon.intrinsicWidth, top + icon.intrinsicHeight)
        icon.draw(canvas)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            choices.firstOrNull { it.contains(event.x, event.y) }?.let { onChoiceClick?.invoke(it) }
        }
        return true
    }

    private fun TowChoice.contains(x: Float, y: Float): Boolean {
        val area = Region()
        area.setPath(Path().also { it.trace(outline) }, Region(0, 0, width, height))
        return area.contains(x.toInt(), y.toInt())
    }

    private fun Path.trace(points: List<ScreenPoint>) {
        rewind()
        points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
        close()
    }

    private companion object {
        const val CORNER_DP = 8f
        const val STROKE_DP = 3f
    }
}
