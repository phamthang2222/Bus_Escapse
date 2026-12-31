package com.phamthang.base.presentation.game.dialog

import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.os.bundleOf
import com.phamthang.base.databinding.DialogGameFailedBinding

/** Báo thua và lý do, cho chơi lại màn này. */
class FailedDialog : GameDialogFragment<DialogGameFailedBinding>() {

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameFailedBinding =
        DialogGameFailedBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.tvMessage.text = arguments?.getString(KEY_MESSAGE)
    }

    override fun bindView() = with(binding) {
        // Hộp thoại tự đóng khi màn chơi bắt đầu lại
        btnReplay.tapWithSound { sendAction(GameDialogAction.REPLAY) }
        ivClose.closeOnTap(GameDialogAction.QUIT_LEVEL)
    }

    /** Bấm nút quay lại của máy cũng giống bấm nút đóng. */
    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        sendAction(GameDialogAction.QUIT_LEVEL)
    }

    companion object {
        private const val KEY_MESSAGE = "KEY_MESSAGE"

        fun newInstance(message: String) = FailedDialog().apply { arguments = bundleOf(KEY_MESSAGE to message) }
    }
}
