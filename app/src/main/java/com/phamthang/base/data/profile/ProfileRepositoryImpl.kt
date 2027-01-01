package com.phamthang.base.data.profile

import com.phamthang.base.core.preferences.SharePrefApp
import com.phamthang.base.domain.profile.Avatar
import com.phamthang.base.domain.profile.Badge
import com.phamthang.base.domain.profile.PlayerProfile
import com.phamthang.base.domain.profile.ProfileName
import com.phamthang.base.domain.profile.ProfileRepository
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ProfileRepositoryImpl @Inject constructor(
    private val sharePrefApp: SharePrefApp
) : ProfileRepository {

    override suspend fun getProfile(): Result<PlayerProfile> = onIo {
        val avatars = Avatar.entries.filter { it.isFree || it.name in sharePrefApp.profileAvatarsUnlocked }.toSet()
        val badges = Badge.entries.filter { it.isFree || it.name in sharePrefApp.profileBadgesUnlocked }.toSet()
        PlayerProfile(
            name = getOrCreateName(),
            avatar = avatars.firstOrNull { it.name == sharePrefApp.profileAvatar } ?: Avatar.entries.first(),
            badge = badges.firstOrNull { it.name == sharePrefApp.profileBadge } ?: Badge.entries.first(),
            playerId = getOrCreateId(),
            unlockedAvatars = avatars,
            unlockedBadges = badges
        )
    }

    override suspend fun saveProfile(name: String, avatar: Avatar, badge: Badge): Result<Unit> = onIo {
        require(ProfileName.isValid(name)) { "Tên không hợp lệ" }
        sharePrefApp.profileName = name
        sharePrefApp.profileAvatar = avatar.name
        sharePrefApp.profileBadge = badge.name
    }

    override suspend fun unlockAvatar(avatar: Avatar): Result<Unit> = onIo {
        sharePrefApp.profileAvatarsUnlocked += avatar.name
    }

    override suspend fun unlockBadge(badge: Badge): Result<Unit> = onIo {
        sharePrefApp.profileBadgesUnlocked += badge.name
    }

    private fun getOrCreateName(): String {
        val saved = sharePrefApp.profileName
        if (ProfileName.isValid(saved)) return saved
        return (DEFAULT_NAME + Random.nextInt(1_000, 10_000)).also { sharePrefApp.profileName = it }
    }

    private fun getOrCreateId(): Int {
        val saved = sharePrefApp.profilePlayerId
        if (saved in PLAYER_IDS) return saved
        return PLAYER_IDS.random().also { sharePrefApp.profilePlayerId = it }
    }

    private suspend fun <T> onIo(block: () -> T): Result<T> = withContext(Dispatchers.IO) { runCatching(block) }

    private companion object {
        const val DEFAULT_NAME = "Player"
        val PLAYER_IDS = 100_000..999_999
    }
}
