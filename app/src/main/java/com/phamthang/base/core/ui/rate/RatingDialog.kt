package com.phamthang.base.core.ui.rate

import android.app.Activity
import android.app.Dialog
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import com.phamthang.base.R
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.hideNavigation
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.DialogRatingAppBinding
import com.vifarmer.ads.lib.Utils.EventTrackingHelper

/** Hỏi người chơi có muốn đánh giá trên Google Play không. Bấm No, nút đóng hay nút Back đều gọi [onNo]. */
class RatingDialog(
    private val activity: Activity,
    private val onYes: () -> Unit,
    private val onNo: () -> Unit
) : Dialog(activity, R.style.Theme_Transparent2) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = DialogRatingAppBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            hideNavigation()
        }
        setCanceledOnTouchOutside(false)
        setOnCancelListener {
            EventTrackingHelper.logEvent(activity, Constants.TrackingKeys.rate_not_now)
            onNo()
        }
        binding.btnNo.clickWithBounce { cancel() }
        binding.ivClose.clickWithBounce { cancel() }
        binding.btnYes.clickWithBounce {
            EventTrackingHelper.logEvent(activity, Constants.TrackingKeys.rate_submit)
            dismiss()
            onYes()
        }
        EventTrackingHelper.logEvent(activity, Constants.TrackingKeys.rate_show)
    }
}
