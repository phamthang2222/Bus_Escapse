package com.phamthang.base.presentation.default_ui.welcome

import com.phamthang.base.R
import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.ads.NativeType
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.base.CommonVM
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.setupCtaZoomAnimation
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.ActivityWelcomeBinding
import com.phamthang.base.presentation.home.HomeActivity
import com.vifarmer.ads.lib.Utils.EventTrackingHelper

/** Màn chào ở lần mở app đầu tiên, sau Intro. Quảng cáo dùng key native_per vì màn này thay cho màn xin quyền. */
class WelcomeActivity : BaseActivity<CommonVM, ActivityWelcomeBinding>() {

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java

    override fun getViewDataBinding(): ActivityWelcomeBinding = ActivityWelcomeBinding.inflate(layoutInflater)

    override fun initView() {
        EventTrackingHelper.logEvent(this, Constants.TrackingKeys.welcome_open)
        binding.tvTitle.setText(R.string.welcome_title)
        binding.btnContinue.clickWithBounce {
            EventTrackingHelper.logEvent(this, Constants.TrackingKeys.welcome_continue_click)
            showActivity(HomeActivity::class.java, null)
            finishAffinity()
        }
        AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_per,
            type = NativeType.NATIVE_LARGE_ABOVE
        )
        binding.frAds.setupCtaZoomAnimation()
    }

    override fun bindViewModel() {

    }
}
