package com.phamthang.base.presentation.profile

import androidx.annotation.DrawableRes
import com.phamthang.base.R
import com.phamthang.base.domain.profile.Avatar
import com.phamthang.base.domain.profile.Badge

@get:DrawableRes
val Avatar.imageRes: Int
    get() = when (this) {
        Avatar.CONDUCTOR -> R.drawable.img_avatar_1
        Avatar.HEADPHONES -> R.drawable.img_avatar_2
        Avatar.SAILOR_CAT -> R.drawable.img_avatar_3
        Avatar.PINK_BOW -> R.drawable.img_avatar_4
        Avatar.GLASSES -> R.drawable.img_avatar_5
        Avatar.CORGI -> R.drawable.img_avatar_6
        Avatar.EXPLORER -> R.drawable.img_avatar_7
        Avatar.GREEN_CAP -> R.drawable.img_avatar_8
    }

@get:DrawableRes
val Badge.imageRes: Int
    get() = when (this) {
        Badge.MEDAL -> R.drawable.img_badge_medal
        Badge.CUP -> R.drawable.img_badge_cup
        Badge.STAR -> R.drawable.img_badge_star
        Badge.DEPARTURE -> R.drawable.img_badge_departure
        Badge.PARKING -> R.drawable.img_badge_parking
        Badge.REVIVE -> R.drawable.img_badge_revive
        Badge.CROWN -> R.drawable.img_badge_crown
        Badge.BUS -> R.drawable.img_badge_bus
    }
