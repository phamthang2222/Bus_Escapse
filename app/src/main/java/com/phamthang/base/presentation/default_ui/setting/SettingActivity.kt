package com.phamthang.base.presentation.default_ui.setting

import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.core.extension.getAppVersionName
import com.phamthang.base.core.ui.rate.showRate
import com.phamthang.base.core.util.Constants
import com.phamthang.base.core.util.SystemUtil
import com.phamthang.base.core.util.policy
import com.phamthang.base.core.util.shareApp
import com.phamthang.base.databinding.ActivitySettingBinding
import com.phamthang.base.databinding.ItemSettingLinkBinding
import com.phamthang.base.databinding.ItemSettingToggleBinding
import com.phamthang.base.domain.profile.PlayerProfile
import com.phamthang.base.presentation.default_ui.language.LanguageSettingActivity
import com.phamthang.base.presentation.profile.EditProfileActivity
import com.phamthang.base.presentation.profile.imageRes
import com.vifarmer.ads.lib.Utils.EventTrackingHelper
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import dagger.hilt.android.AndroidEntryPoint
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SettingActivity : BaseActivity<SettingViewModel, ActivitySettingBinding>() {

    override fun createViewModel(): Class<SettingViewModel> = SettingViewModel::class.java

    override fun getViewDataBinding(): ActivitySettingBinding = ActivitySettingBinding.inflate(layoutInflater)

    override fun initView() {
        EventTrackingHelper.logEvent(this, Constants.TrackingKeys.setting_view)
        setupToggles()
        setupLinks()
        binding.llProfile.clickWithBounce {
            EventTrackingHelper.logEvent(this, Constants.TrackingKeys.setting_profile_click)
            showActivity(EditProfileActivity::class.java, null)
        }
    }

    private fun setupToggles() = with(binding) {
        settingMusic.setup(R.drawable.ic_game_music, R.string.game_setting_music) { viewModel.setMusicOn(it) }
        settingSound.setup(R.drawable.ic_game_sound, R.string.game_setting_sound) { viewModel.setSoundOn(it) }
        settingVibration.setup(R.drawable.ic_game_vibration, R.string.game_setting_vibration) {
            viewModel.setVibrationOn(it)
        }
    }

    private fun setupLinks() = with(binding) {
        val languageName = SystemUtil.getPreLanguageName(this@SettingActivity)
            .ifBlank { getString(R.string.language_default) }
        linkLanguage.setup(R.drawable.ic_setting_lang, R.string.language, languageName) {
            EventTrackingHelper.logEvent(this@SettingActivity, Constants.TrackingKeys.setting_language_click)
            showActivity(LanguageSettingActivity::class.java, null)
        }
        linkRate.setup(R.drawable.ic_setting_rate, R.string.label_rate) {
            showRate(sharePrefApp, onSuccess = { showRateRow(false) }, onDismiss = {})
        }
        linkShare.setup(R.drawable.ic_setting_share, R.string.label_share) {
            EventTrackingHelper.logEvent(this@SettingActivity, Constants.TrackingKeys.setting_share_click)
            shareApp()
        }
        linkPolicy.setup(R.drawable.ic_setting_policy, R.string.label_private_policy) {
            EventTrackingHelper.logEvent(this@SettingActivity, Constants.TrackingKeys.setting_policy_click)
            policy()
        }
        showRateRow(!sharePrefApp.isRated)
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state != null) render(state)
        }
    }

    private fun render(state: SettingUiState) = with(binding) {
        settingMusic.render(state.isMusicOn)
        settingSound.render(state.isSoundOn)
        settingVibration.render(state.isVibrationOn)
        state.profile?.let { renderProfile(it) }
    }

    private fun renderProfile(profile: PlayerProfile) = with(binding) {
        ivAvatar.setImageResource(profile.avatar.imageRes)
        tvName.text = profile.name
        tvVersion.text = getString(R.string.version, getAppVersionName(), profile.playerId)
    }

    /** Đã đánh giá thì ẩn hàng Rate. */
    private fun showRateRow(isShown: Boolean) = with(binding) {
        linkRate.root.isVisible = isShown
        vRateDivider.isVisible = isShown
    }

    private fun ItemSettingToggleBinding.setup(
        @DrawableRes icon: Int,
        @StringRes name: Int,
        onChange: (Boolean) -> Unit
    ) {
        ivIcon.setImageResource(icon)
        tvName.setText(name)
        swSetting.contentDescription = getString(name)
        swSetting.setOnCheckedChangeListener { _, isOn -> onChange(isOn) }
    }

    private fun ItemSettingToggleBinding.render(isOn: Boolean) {
        ivIcon.setBackgroundResource(if (isOn) R.drawable.bg_game_blue_small else R.drawable.bg_game_grey_small)
        if (swSetting.isChecked != isOn) swSetting.isChecked = isOn
    }

    private fun ItemSettingLinkBinding.setup(
        @DrawableRes icon: Int,
        @StringRes name: Int,
        value: String = "",
        onClick: () -> Unit
    ) {
        ivIcon.setImageResource(icon)
        tvName.setText(name)
        tvValue.text = value
        tvValue.visibility = if (value.isEmpty()) View.INVISIBLE else View.VISIBLE
        root.clickWithBounce { onClick() }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
        lifecycleScope.launch {
            delay(500.milliseconds)
            AppOpenManager.getInstance().enableAppResumeWithActivity(SettingActivity::class.java)
        }
    }
}
