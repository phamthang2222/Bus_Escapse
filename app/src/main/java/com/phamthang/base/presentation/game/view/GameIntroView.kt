package com.phamthang.base.presentation.game.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.databinding.ViewGameIntroBinding
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.engine.scene.IntroTarget
import com.phamthang.base.engine.scene.ScreenPoint

/**
 * Giới thiệu loại xe hoặc vật cản mới: một câu thông báo ở mép dưới và nhãn nhỏ trên xe.
 * Không nhận chạm, nên người chơi vẫn chạm được vào xe nằm bên dưới. Mép trên và hai bên phải trùng với sân chơi.
 */
class GameIntroView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val binding = ViewGameIntroBinding.inflate(LayoutInflater.from(context), this)
    private var shownIntro: Intro? = null

    init {
        binding.tvIntro.isVisible = false
        binding.tvIntroLabel.isVisible = false
    }

    fun render(target: IntroTarget?) {
        val isNew = target?.intro != shownIntro
        shownIntro = target?.intro
        if (target == null) {
            binding.tvIntro.fadeOut()
            binding.tvIntroLabel.fadeOut()
            return
        }
        binding.tvIntro.text = messageOf(target)
        if (isNew) binding.tvIntro.appear(fromScale = 1f, fromY = RISE_DP * resources.displayMetrics.density)

        val label = labelOf(target)
        val anchor = target.anchor
        if (label == null || anchor == null) return binding.tvIntroLabel.fadeOut()
        binding.tvIntroLabel.text = label
        binding.tvIntroLabel.setBackgroundResource(
            if (target.intro == Intro.FROZEN) R.drawable.bg_game_intro_label_ice else R.drawable.bg_game_intro_label
        )
        if (isNew) binding.tvIntroLabel.appear(fromScale = 0.6f, fromY = 0f)
        placeLabel(anchor)
    }

    private fun messageOf(target: IntroTarget): String = with(resources) {
        val count = target.count
        when (target.intro) {
            Intro.SMALL_BUS -> getString(R.string.game_intro_small_bus, count)
            Intro.TRUCK -> getString(R.string.game_intro_truck, count)
            Intro.HIDDEN_COLOR -> getString(R.string.game_intro_hidden_color)
            Intro.KEY -> getString(R.string.game_intro_key)
            Intro.SPINNER -> getString(R.string.game_intro_spinner)
            Intro.LINKED -> getString(R.string.game_intro_linked)
            Intro.COUNTDOWN_FENCE -> getQuantityString(R.plurals.game_intro_countdown_fence, count, count)
            Intro.FROZEN -> getQuantityString(R.plurals.game_intro_frozen, count, count)
        }
    }

    /** Những thứ khác đã có dấu riêng trên xe nên không cần nhãn. */
    private fun labelOf(target: IntroTarget): String? = when (target.intro) {
        Intro.SMALL_BUS, Intro.TRUCK -> resources.getString(R.string.game_intro_seats, target.count)
        Intro.FROZEN -> resources.getQuantityString(R.plurals.game_intro_buses, target.count, target.count)
        else -> null
    }

    /** Nhãn nằm giữa mép trên của xe, không tràn ra khỏi màn hình. */
    private fun placeLabel(anchor: ScreenPoint) = binding.tvIntroLabel.run {
        // Chữ vừa đổi nên phải đợi đo lại mới biết bề ngang
        requestLayout()
        doOnLayout {
            x = (anchor.x - width / 2f).coerceIn(0f, (this@GameIntroView.width - width).coerceAtLeast(0).toFloat())
            y = anchor.y - height / 2f
        }
    }

    private fun View.appear(fromScale: Float, fromY: Float) {
        animate().cancel()
        isVisible = true
        alpha = 0f
        scaleX = fromScale
        scaleY = fromScale
        if (fromY != 0f) translationY = fromY
        animate().alpha(1f).scaleX(1f).scaleY(1f).apply { if (fromY != 0f) translationY(0f) }
            .setDuration(APPEAR_MILLIS).start()
    }

    private fun View.fadeOut() {
        if (!isVisible) return
        animate().cancel()
        animate().alpha(0f).setDuration(FADE_MILLIS).withEndAction { isVisible = false }.start()
    }

    private companion object {
        const val RISE_DP = 12f
        const val APPEAR_MILLIS = 220L
        const val FADE_MILLIS = 150L
    }
}
