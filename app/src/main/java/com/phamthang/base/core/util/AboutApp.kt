package com.phamthang.base.core.util

import android.app.Activity
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import com.phamthang.base.R
import com.phamthang.base.core.extension.launchActivityIntent
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager

// Trước khi phát hành phải đổi: link này là trang chính sách của app khác (Voice Lock)
private const val POLICY_URL = "https://amazic.net/Privacy-Policy-ASA314VoiceLock.html"

fun Activity.shareApp() {
    AppOpenManager.getInstance().disableAppResumeWithActivity(javaClass)
    ShareCompat.IntentBuilder(this)
        .setType("text/plain")
        .setChooserTitle(R.string.share_app_title)
        .setText("https://play.google.com/store/apps/details?id=$packageName")
        .startChooser()
}

fun Activity.policy() {
    AppOpenManager.getInstance().disableAppResumeWithActivity(javaClass)
    launchActivityIntent(Intent(Intent.ACTION_VIEW, POLICY_URL.toUri()))
}
