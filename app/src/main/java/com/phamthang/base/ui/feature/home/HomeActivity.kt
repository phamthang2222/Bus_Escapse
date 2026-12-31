package com.phamthang.base.ui.feature.home

import androidx.activity.enableEdgeToEdge
import com.phamthang.base.ads.AdsHelper
import com.phamthang.base.base.BaseActivity
import com.phamthang.base.databinding.ActivityHomeBinding
import com.phamthang.base.utils.Constants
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
    }

    override fun bindViewModel() = Unit
}
