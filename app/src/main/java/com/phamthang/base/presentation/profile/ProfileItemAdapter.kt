package com.phamthang.base.presentation.profile

import androidx.annotation.DimenRes
import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseAdapter
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.databinding.ItemProfileArtBinding

/** [isAdOn] tắt thì món còn khóa nhận được ngay, nên không gắn nhãn Ads. */
class ProfileItemAdapter(private val isAdOn: Boolean, private val onClick: (ProfileItem) -> Unit) :
    BaseAdapter<ItemProfileArtBinding, ProfileItem>(ItemProfileArtBinding::inflate) {

    override fun areItemsTheSame(oldItem: ProfileItem, newItem: ProfileItem) = oldItem.choice == newItem.choice

    override fun areContentsTheSame(oldItem: ProfileItem, newItem: ProfileItem) = oldItem == newItem

    override fun onBindData(binding: ItemProfileArtBinding, item: ProfileItem, position: Int) = with(binding) {
        val isLocked = !item.isUnlocked && isAdOn
        val name = when (val choice = item.choice) {
            is ProfileChoice.OfAvatar -> {
                ivArt.setBackgroundResource(R.drawable.bg_profile_avatar)
                ivArt.setImageResource(choice.avatar.imageRes)
                vLock.setBackgroundResource(R.drawable.bg_profile_lock_avatar)
                setArtPadding(R.dimen.game_profile_avatar_padding, edge = 0)
                context.getString(R.string.profile_avatar_name, choice.avatar.ordinal + 1)
            }

            is ProfileChoice.OfBadge -> {
                ivArt.setBackgroundResource(R.drawable.bg_profile_badge)
                ivArt.setImageResource(choice.badge.imageRes)
                vLock.setBackgroundResource(R.drawable.bg_profile_lock_badge)
                setArtPadding(
                    R.dimen.game_profile_badge_padding,
                    edge = context.resources.getDimensionPixelSize(R.dimen.game_profile_badge_edge)
                )
                context.getString(R.string.profile_badge_name, choice.badge.ordinal + 1)
            }
        }
        ivArt.isSelected = item.isSelected
        ivArt.isActivated = item.isPending
        ivCheck.isVisible = item.isSelected
        vLock.isVisible = isLocked
        ivAds.isVisible = isLocked
        root.isSelected = item.isSelected
        root.contentDescription = if (isLocked) context.getString(R.string.game_skin_locked, name) else name
        root.clickWithBounce { onClick(item) }
    }

    /** [edge] là gờ dưới của nền; chừa thêm để hình vẫn nằm giữa. */
    private fun ItemProfileArtBinding.setArtPadding(@DimenRes paddingRes: Int, edge: Int) {
        val padding = context.resources.getDimensionPixelSize(paddingRes)
        ivArt.setPadding(padding, padding, padding, padding + edge)
    }
}
