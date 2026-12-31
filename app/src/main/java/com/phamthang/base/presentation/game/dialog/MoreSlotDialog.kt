package com.phamthang.base.presentation.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import com.phamthang.base.databinding.DialogGameSlotBinding

/** Mời xem quảng cáo để mở thêm một ô bến. */
class MoreSlotDialog : GameDialogFragment<DialogGameSlotBinding>() {

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameSlotBinding =
        DialogGameSlotBinding.inflate(inflater, container, false)

    override fun initView() = Unit

    override fun bindView() = with(binding) {
        llWatch.closeOnTap(GameDialogAction.WATCH_AD)
        ivClose.closeOnTap()
    }
}
