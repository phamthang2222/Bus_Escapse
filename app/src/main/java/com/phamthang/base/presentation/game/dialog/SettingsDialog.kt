package com.phamthang.base.presentation.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.fragment.app.activityViewModels
import com.phamthang.base.R
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.databinding.DialogGameSettingsBinding
import com.phamthang.base.databinding.ItemGameSettingBinding
import com.phamthang.base.presentation.game.GameUiState
import com.phamthang.base.presentation.game.GameViewModel

/** Cài đặt nhanh trong lúc chơi: nhạc, âm thanh, rung. */
class SettingsDialog : GameDialogFragment<DialogGameSettingsBinding>() {

    private val viewModel: GameViewModel by activityViewModels()

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameSettingsBinding =
        DialogGameSettingsBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.settingMusic.setup(R.drawable.ic_game_music, R.string.game_setting_music)
        binding.settingSound.setup(R.drawable.ic_game_sound, R.string.game_setting_sound)
        binding.settingVibration.setup(R.drawable.ic_game_vibration, R.string.game_setting_vibration)
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state is GameUiState.Success) render(state)
        }
    }

    override fun bindView() = with(binding) {
        settingMusic.onChange { viewModel.setMusicOn(it) }
        settingSound.onChange { viewModel.setSoundOn(it) }
        settingVibration.onChange { viewModel.setVibrationOn(it) }
        btnGoBack.closeOnTap(GameDialogAction.ASK_QUIT)
        ivClose.closeOnTap()
    }

    private fun render(state: GameUiState.Success) = with(binding) {
        tvLevel.text = getString(R.string.game_level, state.levelNumber)
        settingMusic.render(state.isMusicOn)
        settingSound.render(state.isSoundOn)
        settingVibration.render(state.isVibrationOn)
    }

    private fun ItemGameSettingBinding.setup(@DrawableRes icon: Int, @StringRes name: Int) {
        ivIcon.setImageResource(icon)
        tvName.setText(name)
        swSetting.contentDescription = getString(name)
    }

    private fun ItemGameSettingBinding.render(isOn: Boolean) {
        ivIcon.setBackgroundResource(if (isOn) R.drawable.bg_game_blue_small else R.drawable.bg_game_grey_small)
        if (swSetting.isChecked != isOn) swSetting.isChecked = isOn
    }

    private fun ItemGameSettingBinding.onChange(action: (Boolean) -> Unit) {
        swSetting.setOnClickListener { playTapSound() }
        swSetting.setOnCheckedChangeListener { _, isOn -> action(isOn) }
    }
}
