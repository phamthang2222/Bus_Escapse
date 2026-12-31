package com.phamthang.base.core.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseDialogFragment
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.DialogRewardBinding
import com.vifarmer.ads.lib.admob.Admob

class DialogReward : BaseDialogFragment<DialogRewardBinding>() {
    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): DialogRewardBinding = DialogRewardBinding.inflate(inflater, container, false)


    override fun initView() {
        val type = arguments?.getInt(KEY_TYPE, 2) ?: 2

        if (Admob.getInstance().checkCondition(requireActivity(), Constants.RemoteKeys.rewarded_all) && type != TYPE_SKILL) {
            binding.llWatchAll.visibility = View.VISIBLE
        } else {
            binding.llWatchAll.visibility = View.GONE
        }

        binding.tvWatchAll.text = when (type) {
            1 -> getString(R.string.content_2_reward_1)
            else -> getString(R.string.content_2_reward_2)
        }
        if (type == TYPE_SKILL) {
            binding.tvTitle.text = getString(R.string.game_skill_reward_title)
            binding.tvContent.text = getString(R.string.game_skill_reward_content)
        }
    }

    override fun bindView() {
        binding.llWatch.clickWithBounce {
            sendResult(ACTION_WATCH)
            dismissDialog()
        }

        binding.llWatchAll.clickWithBounce {
            sendResult(ACTION_WATCH_ALL)
            dismissDialog()
        }
    }

    override val isDialogCancelable: Boolean = true

    private fun sendResult(action: String) {
        val result = Bundle().apply {
            putString(KEY_ACTION_TYPE, action)
        }
        setFragmentResult(REQUEST_KEY, result)
    }

    companion object {
        const val REQUEST_KEY = "DialogReward_RequestKey"
        const val KEY_ACTION_TYPE = "KEY_ACTION_TYPE"
        const val ACTION_WATCH = "ACTION_WATCH"
        const val ACTION_WATCH_ALL = "ACTION_WATCH_ALL"
        private const val KEY_TYPE = "KEY_TYPE"

        /** Nhận thêm một lượt skill. */
        const val TYPE_SKILL = 5


        fun newInstance(type: Int = 2): DialogReward {
            return DialogReward().apply {
                arguments = bundleOf(KEY_TYPE to type)
            }
        }
    }
}