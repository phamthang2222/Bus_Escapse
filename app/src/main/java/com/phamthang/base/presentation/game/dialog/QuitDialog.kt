package com.phamthang.base.presentation.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import com.phamthang.base.databinding.DialogGameQuitBinding

/** Hỏi lại trước khi bỏ màn đang chơi. */
class QuitDialog : GameDialogFragment<DialogGameQuitBinding>() {

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameQuitBinding =
        DialogGameQuitBinding.inflate(inflater, container, false)

    override fun initView() = Unit

    override fun bindView() = with(binding) {
        btnQuit.closeOnTap(GameDialogAction.QUIT_LEVEL)
        btnStay.closeOnTap()
        ivClose.closeOnTap()
    }
}
