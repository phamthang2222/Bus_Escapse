package com.phamthang.base.ui.feature.game

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.phamthang.base.base.BaseDialogFragment
import com.phamthang.base.databinding.DialogSkinBinding
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.tap

/** Danh sách skin. Chạm vào skin nào thì báo cho [SkinListener] của màn hình đang mở dialog. */
class SkinDialog : BaseDialogFragment<DialogSkinBinding>() {

    private val viewModel: SkinViewModel by activityViewModels()

    override val isDialogCancelable: Boolean = true

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogSkinBinding =
        DialogSkinBinding.inflate(inflater, container, false)

    override fun initView() {
        val adapter = SkinAdapter { (activity as? SkinListener)?.onSkinClick(it) }
        binding.rcvSkin.adapter = adapter
        // Không nháy ảnh khi một ô đổi trạng thái
        binding.rcvSkin.itemAnimator = null
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state is SkinUiState.Success) adapter.submitList(state.items)
        }
    }

    override fun bindView() {
        binding.ivClose.tap { dismissDialog() }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
