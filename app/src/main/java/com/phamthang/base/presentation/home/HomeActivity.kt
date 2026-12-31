package com.phamthang.base.presentation.home

import androidx.activity.enableEdgeToEdge
import androidx.core.view.isInvisible
import com.phamthang.base.R
import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.ActivityHomeBinding
import com.phamthang.base.presentation.default_ui.setting.SettingActivity
import com.phamthang.base.presentation.game.GameActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeActivity : BaseActivity<HomeVM, ActivityHomeBinding>() {

    override fun createViewModel(): Class<HomeVM> = HomeVM::class.java

    override fun getViewDataBinding(): ActivityHomeBinding = ActivityHomeBinding.inflate(layoutInflater)

    override fun initView() {
        enableEdgeToEdge()

        sharePrefApp.increaseCountRatingAppear()
        if (sharePrefApp.isFirstOpenApp) sharePrefApp.isFirstOpenApp = false

        AdsHelper.loadCollapseBanner(
            this,
            this,
            Constants.AdsKey.collapse_banner,
            Constants.RemoteKeys.collapse_banner,
            binding.collapsibleBannerContainerView
        )
        binding.btnPlay.clickWithBounce { showActivity(GameActivity::class.java, null) }
        binding.ivSettings.clickWithBounce { showActivity(SettingActivity::class.java, null) }
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            binding.tvLevel.isInvisible = state !is HomeUiState.Success
            if (state is HomeUiState.Success) binding.tvLevel.text = getString(R.string.game_level, state.levelNumber)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadLevel()
    }
}
