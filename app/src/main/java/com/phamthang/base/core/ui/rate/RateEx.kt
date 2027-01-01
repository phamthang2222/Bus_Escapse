package com.phamthang.base.core.ui.rate

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory
import com.phamthang.base.R
import com.phamthang.base.core.extension.toast
import com.phamthang.base.core.preferences.SharePrefApp

/**
 * Hiện hộp thoại Rate Us. Bấm Yes thì mở phần đánh giá của Google Play rồi gọi [onSuccess].
 * Bấm No, hoặc máy không mở được phần đánh giá, thì gọi [onDismiss]; lần sau vẫn hỏi lại được.
 */
fun Activity.showRate(
    sharePrefApp: SharePrefApp,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    RatingDialog(this, onYes = { openReview(sharePrefApp, onSuccess, onDismiss) }, onNo = onDismiss).show()
}

private fun Activity.openReview(sharePrefApp: SharePrefApp, onSuccess: () -> Unit, onDismiss: () -> Unit) {
    val manager = ReviewManagerFactory.create(this)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        when {
            isFinishing || isDestroyed -> Unit
            !request.isSuccessful -> onDismiss()
            // Google không cho biết người chơi có gửi đánh giá hay không, nên mở được là tính xong
            else -> manager.launchReviewFlow(this, request.result).addOnCompleteListener {
                sharePrefApp.isRated = true
                toast(getString(R.string.thank_you_for_choosing_us))
                onSuccess()
            }
        }
    }
}
