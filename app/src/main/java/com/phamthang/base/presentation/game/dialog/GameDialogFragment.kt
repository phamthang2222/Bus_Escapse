package com.phamthang.base.presentation.game.dialog

import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.viewbinding.ViewBinding
import com.phamthang.base.core.base.BaseDialogFragment
import com.phamthang.base.core.extension.clickWithBounce

/** Việc người chơi chọn trong một hộp thoại của game. */
enum class GameDialogAction { WATCH_AD, ASK_QUIT, QUIT_LEVEL, REPLAY, NEXT_LEVEL }

/** Màn hình mở hộp thoại cài đặt interface này để tự quyết định làm gì. Chạy trên main thread. */
interface GameDialogHost {
    fun playTapSound()

    fun onDialogAction(action: GameDialogAction)
}

/**
 * Lớp cha của mọi hộp thoại trong game: phủ kín màn hình, nền mờ nằm ngay trong layout (game_scrim).
 * Khung và nút dùng các style Widget.Game.Dialog và Widget.Game.Action. Game tự dừng khi có hộp thoại đang mở.
 */
abstract class GameDialogFragment<VB : ViewBinding> : BaseDialogFragment<VB>() {

    override val isDialogCancelable: Boolean = true

    private val host: GameDialogHost? get() = activity as? GameDialogHost

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
    }

    protected fun View.tapWithSound(action: () -> Unit) = clickWithBounce {
        playTapSound()
        action()
    }

    protected fun playTapSound() {
        host?.playTapSound()
    }

    /** Chạm vào thì đóng hộp thoại; có [action] thì báo cho màn hình trước. */
    protected fun View.closeOnTap(action: GameDialogAction? = null) = tapWithSound {
        action?.let { host?.onDialogAction(it) }
        dismissDialog()
    }

    /** Báo cho màn hình mà không tự đóng hộp thoại. */
    protected fun sendAction(action: GameDialogAction) {
        host?.onDialogAction(action)
    }
}
