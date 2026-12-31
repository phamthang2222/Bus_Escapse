package com.phamthang.base.presentation.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import com.phamthang.base.R
import com.phamthang.base.databinding.DialogGameWinBinding

/** Báo thắng, bấm Claim để sang màn kế tiếp. */
class WinDialog : GameDialogFragment<DialogGameWinBinding>() {

    override val isDialogCancelable: Boolean = false

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameWinBinding =
        DialogGameWinBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.tvLevel.text = getString(R.string.game_level, arguments?.getInt(KEY_LEVEL) ?: 1)
    }

    override fun bindView() {
        // Hộp thoại tự đóng khi màn kế tiếp bắt đầu
        binding.btnClaim.tapWithSound { sendAction(GameDialogAction.NEXT_LEVEL) }
    }

    companion object {
        private const val KEY_LEVEL = "KEY_LEVEL"

        fun newInstance(levelNumber: Int) = WinDialog().apply { arguments = bundleOf(KEY_LEVEL to levelNumber) }
    }
}
