package com.phamthang.base.presentation.default_ui.welcome_back

import androidx.activity.enableEdgeToEdge
import com.google.android.gms.ads.appopen.AppOpenAd
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.ActivityWelcomeBinding
import com.vifarmer.ads.lib.admob.AdmobApi
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import com.vifarmer.ads.lib.callback.AppOpenCallback

/** Hiện khi quay lại app và resume_wb đang bật. Dùng chung giao diện với WelcomeActivity. */
class WelcomeBackActivity : BaseActivity<WelcomeBackViewModel, ActivityWelcomeBinding>() {
    override fun createViewModel(): Class<WelcomeBackViewModel> = WelcomeBackViewModel::class.java

    override fun getViewDataBinding(): ActivityWelcomeBinding = ActivityWelcomeBinding.inflate(layoutInflater)

    override fun initView() {
        enableEdgeToEdge()
        binding.tvTitle.setText(R.string.welcome_back_title)
        // Chờ quảng cáo tải xong mới cho bấm
        binding.btnContinue.alpha = 0.5f
        binding.btnContinue.isEnabled = false
        //Preload
        AppOpenManager.getInstance().loadAd(this, AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.resume_wb), object : AppOpenCallback() {
            override fun onAdLoaded(ad: AppOpenAd?) {
                super.onAdLoaded(ad)
                binding.btnContinue.alpha = 1f
                binding.btnContinue.isEnabled = true
            }

            override fun onAdFailedToLoad() {
                super.onAdFailedToLoad()
                binding.btnContinue.alpha = 1f
                binding.btnContinue.isEnabled = true
            }
        }, Constants.RemoteKeys.resume_wb)

        binding.btnContinue.clickWithBounce {
            //Show resume preload
            AppOpenManager.getInstance().showAdIfAvailableWelcomeBack(
                this,
                AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.resume_wb),
                object : AppOpenCallback() {
                    override fun onAdFailedToShowFullScreenContent() {
                        super.onAdFailedToShowFullScreenContent()
                        finish()
                    }

                    override fun onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent()
                        finish()
                    }
                }, Constants.RemoteKeys.resume_wb
            )
        }
    }

    override fun bindViewModel() {

    }

    override fun onBackPressCustom() {

    }
}
