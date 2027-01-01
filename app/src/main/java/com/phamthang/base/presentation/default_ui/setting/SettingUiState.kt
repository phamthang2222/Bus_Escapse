package com.phamthang.base.presentation.default_ui.setting

import com.phamthang.base.domain.profile.PlayerProfile

data class SettingUiState(
    val profile: PlayerProfile? = null,
    val isMusicOn: Boolean = true,
    val isSoundOn: Boolean = true,
    val isVibrationOn: Boolean = true
)
