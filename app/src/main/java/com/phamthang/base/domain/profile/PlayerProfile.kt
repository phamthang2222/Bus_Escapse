package com.phamthang.base.domain.profile

/** Hồ sơ người chơi. [playerId] gồm 6 chữ số, tạo một lần và chỉ nằm trên máy này. */
data class PlayerProfile(
    val name: String,
    val avatar: Avatar,
    val badge: Badge,
    val playerId: Int,
    val unlockedAvatars: Set<Avatar>,
    val unlockedBadges: Set<Badge>
)
