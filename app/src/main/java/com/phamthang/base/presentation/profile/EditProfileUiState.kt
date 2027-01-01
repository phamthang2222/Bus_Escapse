package com.phamthang.base.presentation.profile

import com.phamthang.base.domain.profile.Avatar
import com.phamthang.base.domain.profile.Badge
import com.phamthang.base.domain.profile.ProfileName

enum class ProfileTab { AVATAR, BADGE }

/** Một món trong lưới chọn: ảnh đại diện hoặc huy hiệu. */
sealed interface ProfileChoice {
    data class OfAvatar(val avatar: Avatar) : ProfileChoice
    data class OfBadge(val badge: Badge) : ProfileChoice
}

/** [isPending]: người chơi vừa chạm vào món còn khóa và đang chờ quảng cáo. */
data class ProfileItem(
    val choice: ProfileChoice,
    val isUnlocked: Boolean,
    val isSelected: Boolean,
    val isPending: Boolean
)

sealed interface EditProfileUiState {
    data object Loading : EditProfileUiState

    /** Bản nháp đang sửa; chỉ lưu khi bấm Confirm, riêng món đã mở khóa thì giữ luôn. */
    data class Success(
        val name: String,
        val avatar: Avatar,
        val badge: Badge,
        val unlockedAvatars: Set<Avatar>,
        val unlockedBadges: Set<Badge>,
        val tab: ProfileTab = ProfileTab.AVATAR,
        val pending: ProfileChoice? = null
    ) : EditProfileUiState {
        val hasNameError: Boolean get() = ProfileName.hasIllegalCharacter(name)
        val canConfirm: Boolean get() = ProfileName.isValid(name)

        /** Các món của thẻ đang mở. */
        val items: List<ProfileItem>
            get() = when (tab) {
                ProfileTab.AVATAR -> Avatar.entries.map {
                    itemOf(ProfileChoice.OfAvatar(it), it in unlockedAvatars, it == avatar)
                }

                ProfileTab.BADGE -> Badge.entries.map {
                    itemOf(ProfileChoice.OfBadge(it), it in unlockedBadges, it == badge)
                }
            }

        private fun itemOf(choice: ProfileChoice, isUnlocked: Boolean, isSelected: Boolean) =
            ProfileItem(choice, isUnlocked, isSelected, isPending = choice == pending)
    }
}

sealed interface EditProfileEvent {
    data class Unlocked(val choice: ProfileChoice) : EditProfileEvent
    data object Saved : EditProfileEvent
}
