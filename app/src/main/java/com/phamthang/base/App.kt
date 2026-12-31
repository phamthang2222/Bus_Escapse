package com.phamthang.base

import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.presentation.default_ui.splash.SplashActivity
import com.vifarmer.ads.lib.admob.Admob
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import com.vifarmer.ads.lib.application.AdsApplication
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlin.jvm.java

@HiltAndroidApp
class App : AdsApplication() {

    @Inject
    lateinit var sharePrefApp: SharePrefApp

    override fun onCreate() {
        super.onCreate()
        AdsHelper.setRewardDefaults(this, sharePrefApp)
        AppOpenManager.getInstance().disableAppResumeWithActivity(SplashActivity::class.java)
        Admob.getInstance().tokenEventAdjust = ""
    }

    override fun getAppTokenAdjust(): String {
        return getString(R.string.adjust_key)
    }

    override fun getFacebookID(): String {
        return getString(R.string.facebook_app_id)
    }

    override fun buildDebug(): Boolean {
        return false
    }
}