package com.phamthang.base.domain.profile

interface ProfileRepository {
    /** Lần đầu gọi thì tự tạo tên và ID cho người chơi. */
    suspend fun getProfile(): Result<PlayerProfile>
    suspend fun saveProfile(name: String, avatar: Avatar, badge: Badge): Result<Unit>

    /** Mở khóa vĩnh viễn một ảnh đại diện. */
    suspend fun unlockAvatar(avatar: Avatar): Result<Unit>

    /** Mở khóa vĩnh viễn một huy hiệu. */
    suspend fun unlockBadge(badge: Badge): Result<Unit>
}
