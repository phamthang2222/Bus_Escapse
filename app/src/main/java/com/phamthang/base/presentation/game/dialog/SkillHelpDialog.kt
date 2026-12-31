package com.phamthang.base.presentation.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import com.phamthang.base.R
import com.phamthang.base.databinding.DialogSkillHelpBinding
import com.phamthang.base.domain.game.skill.Skill

/** Màn hình mở [SkillHelpDialog] cài đặt interface này. */
interface SkillHelpListener {
    /** Người chơi đã đọc và bấm nút dùng skill. Đóng hộp thoại thì hàm này không được gọi. */
    fun onSkillHelpConfirmed(skill: Skill)
}

/** Giải thích một skill ngay trước khi dùng. */
class SkillHelpDialog : GameDialogFragment<DialogSkillHelpBinding>() {

    private val skill: Skill
        get() = arguments?.getString(KEY_SKILL)?.let(Skill::valueOf) ?: Skill.REFRESH

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogSkillHelpBinding =
        DialogSkillHelpBinding.inflate(inflater, container, false)

    override fun initView() = with(binding) {
        val help = skill.help
        tvTitle.setText(help.title)
        tvTitle.isAllCaps = help.isTitleCaps
        ivHelp.setImageResource(help.image)
        tvEffect.setText(help.effect)
        tvNote.setText(help.note)
        btnAction.setText(help.action)
    }

    override fun bindView() = with(binding) {
        ivClose.closeOnTap()
        btnAction.tapWithSound {
            (activity as? SkillHelpListener)?.onSkillHelpConfirmed(skill)
            dismissDialog()
        }
    }

    private class Help(
        @StringRes val title: Int,
        @DrawableRes val image: Int,
        @StringRes val effect: Int,
        @StringRes val note: Int,
        @StringRes val action: Int,
        val isTitleCaps: Boolean = true
    )

    private val Skill.help: Help
        get() = when (this) {
            Skill.REFRESH -> Help(
                R.string.game_skill_refresh, R.drawable.img_help_refresh, R.string.game_help_refresh_effect,
                R.string.game_help_refresh_note, R.string.game_help_refresh_action
            )
            Skill.CLEAR -> Help(
                R.string.game_skill_clear, R.drawable.img_help_clear, R.string.game_help_clear_effect,
                R.string.game_help_clear_note, R.string.game_help_clear_action
            )
            Skill.TOW_TRUCK -> Help(
                R.string.game_skill_tow, R.drawable.img_help_tow, R.string.game_help_tow_effect,
                R.string.game_help_tow_note, R.string.game_help_tow_action, isTitleCaps = false
            )
        }

    companion object {
        private const val KEY_SKILL = "KEY_SKILL"

        fun newInstance(skill: Skill) = SkillHelpDialog().apply { arguments = bundleOf(KEY_SKILL to skill.name) }
    }
}
