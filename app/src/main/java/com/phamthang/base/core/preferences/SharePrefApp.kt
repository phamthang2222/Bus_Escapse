package com.phamthang.base.core.preferences

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SharePrefApp @Inject constructor(
    @ApplicationContext context: Context
) {
    companion object {
        const val SHARED_PREF_NAME = "SharePrefConfigApp"
        const val FREE_THEME_VOICE_LOCK_IDS = "FREE_THEME_VOICE_LOCK_IDS"

        const val FIRST_OPEN_APP = "FIRST_OPEN_APP"
        const val RATING_APPEAR = "RatingAppear"
        const val APP_RATED = "APP_RATED"
        const val DEFAULTED_REMOTE_KEYS = "DEFAULTED_REMOTE_KEYS"
        const val GAME_LEVEL = "GAME_LEVEL"
        const val GAME_UNLOCKED_LEVEL = "GAME_UNLOCKED_LEVEL"
        const val GAME_MUSIC_ON = "GAME_MUSIC_ON"
        const val GAME_VIBRATION_ON = "GAME_VIBRATION_ON"
        const val GAME_SKIN = "GAME_SKIN"
        const val GAME_SKINS_UNLOCKED = "GAME_SKINS_UNLOCKED"
        const val GAME_MAP = "GAME_MAP"
        const val GAME_MAPS_UNLOCKED = "GAME_MAPS_UNLOCKED"
        const val GAME_SOUND_ON = "GAME_SOUND_ON"
        const val GAME_GUIDE_DONE = "GAME_GUIDE_DONE"
        const val GAME_INTROS_SEEN = "GAME_INTROS_SEEN"
        const val GAME_SKILL_COUNT = "GAME_SKILL_COUNT_"
        const val PROFILE_NAME = "PROFILE_NAME"
        const val PROFILE_PLAYER_ID = "PROFILE_PLAYER_ID"
        const val PROFILE_AVATAR = "PROFILE_AVATAR"
        const val PROFILE_AVATARS_UNLOCKED = "PROFILE_AVATARS_UNLOCKED"
        const val PROFILE_BADGE = "PROFILE_BADGE"
        const val PROFILE_BADGES_UNLOCKED = "PROFILE_BADGES_UNLOCKED"

        /** Số lượt tặng sẵn của mỗi skill. */
        const val FREE_SKILL_COUNT = 1

    }

    private val sharePref = context.getSharedPreferences(SHARED_PREF_NAME, Context.MODE_PRIVATE)


    var listThemeFree : Set<String>
        get() = sharePref.getStringSet(FREE_THEME_VOICE_LOCK_IDS, emptySet()) ?: emptySet()
        set(value) = sharePref.edit() { putStringSet(FREE_THEME_VOICE_LOCK_IDS, value) }
    /** Các Remote Config key đã được đặt giá trị mặc định trên máy này. */
    var defaultedRemoteKeys: Set<String>
        get() = sharePref.getStringSet(DEFAULTED_REMOTE_KEYS, emptySet()).orEmpty()
        set(value) = sharePref.edit { putStringSet(DEFAULTED_REMOTE_KEYS, value) }

    // first open app
    var isFirstOpenApp : Boolean
        get() = sharePref.getBoolean(FIRST_OPEN_APP, true)
        set(value) = sharePref.edit() { putBoolean(FIRST_OPEN_APP, value) }

    var countRatingAppear : Int
        get() = sharePref.getInt(RATING_APPEAR, 1)
        set(value) = sharePref.edit {
            putInt(RATING_APPEAR, value)
        }

    fun increaseCountRatingAppear(){
        val value = sharePref.getInt(RATING_APPEAR, 1)
        sharePref.edit {
            putInt(RATING_APPEAR, value + 1)
        }
    }
    //rating
    var isRated : Boolean
        get() = sharePref.getBoolean(APP_RATED, false)
        set(value) { sharePref.edit { putBoolean(APP_RATED, value) } }

    // Màn đang chơi, bắt đầu từ 1
    var gameLevel : Int
        get() = sharePref.getInt(GAME_LEVEL, 1)
        set(value) = sharePref.edit { putInt(GAME_LEVEL, value) }

    /** Màn cao nhất người chơi đã mở. Bản cũ chưa lưu số này thì tính theo màn đang chơi dở. */
    var gameUnlockedLevel : Int
        get() = sharePref.getInt(GAME_UNLOCKED_LEVEL, gameLevel)
        set(value) = sharePref.edit { putInt(GAME_UNLOCKED_LEVEL, value) }

    var isGameMusicOn : Boolean
        get() = sharePref.getBoolean(GAME_MUSIC_ON, true)
        set(value) = sharePref.edit { putBoolean(GAME_MUSIC_ON, value) }

    var isGameVibrationOn : Boolean
        get() = sharePref.getBoolean(GAME_VIBRATION_ON, true)
        set(value) = sharePref.edit { putBoolean(GAME_VIBRATION_ON, value) }

    // Skin xe đang dùng và các skin đã mở, lưu theo tên trong BusSkin
    var gameSkin : String
        get() = sharePref.getString(GAME_SKIN, null).orEmpty()
        set(value) = sharePref.edit { putString(GAME_SKIN, value) }

    var gameSkinsUnlocked : Set<String>
        get() = sharePref.getStringSet(GAME_SKINS_UNLOCKED, emptySet()) ?: emptySet()
        set(value) = sharePref.edit { putStringSet(GAME_SKINS_UNLOCKED, value) }

    // Map đang dùng và các map đã mở, lưu theo tên trong MapSkin
    var gameMap : String
        get() = sharePref.getString(GAME_MAP, null).orEmpty()
        set(value) = sharePref.edit { putString(GAME_MAP, value) }

    var gameMapsUnlocked : Set<String>
        get() = sharePref.getStringSet(GAME_MAPS_UNLOCKED, emptySet()) ?: emptySet()
        set(value) = sharePref.edit { putStringSet(GAME_MAPS_UNLOCKED, value) }

    var isGameSoundOn : Boolean
        get() = sharePref.getBoolean(GAME_SOUND_ON, true)
        set(value) = sharePref.edit { putBoolean(GAME_SOUND_ON, value) }

    // Đã làm theo hướng dẫn chạm ở màn 1 hay chưa
    var isGameGuideDone : Boolean
        get() = sharePref.getBoolean(GAME_GUIDE_DONE, false)
        set(value) = sharePref.edit { putBoolean(GAME_GUIDE_DONE, value) }

    // Các loại xe và vật cản đã được giới thiệu, lưu theo tên trong Intro
    var gameIntrosSeen : Set<String>
        get() = sharePref.getStringSet(GAME_INTROS_SEEN, emptySet()) ?: emptySet()
        set(value) = sharePref.edit { putStringSet(GAME_INTROS_SEEN, value) }

    // Số lượt còn lại của một skill, lưu theo tên trong Skill
    fun getGameSkillCount(name: String): Int = sharePref.getInt(GAME_SKILL_COUNT + name, FREE_SKILL_COUNT)

    fun setGameSkillCount(name: String, count: Int) = sharePref.edit { putInt(GAME_SKILL_COUNT + name, count) }

    // Hồ sơ người chơi: ảnh đại diện và huy hiệu lưu theo tên trong Avatar, Badge; ID là 0 khi chưa tạo
    var profileName : String
        get() = sharePref.getString(PROFILE_NAME, null).orEmpty()
        set(value) = sharePref.edit { putString(PROFILE_NAME, value) }

    var profilePlayerId : Int
        get() = sharePref.getInt(PROFILE_PLAYER_ID, 0)
        set(value) = sharePref.edit { putInt(PROFILE_PLAYER_ID, value) }

    var profileAvatar : String
        get() = sharePref.getString(PROFILE_AVATAR, null).orEmpty()
        set(value) = sharePref.edit { putString(PROFILE_AVATAR, value) }

    var profileAvatarsUnlocked : Set<String>
        get() = sharePref.getStringSet(PROFILE_AVATARS_UNLOCKED, emptySet()) ?: emptySet()
        set(value) = sharePref.edit { putStringSet(PROFILE_AVATARS_UNLOCKED, value) }

    var profileBadge : String
        get() = sharePref.getString(PROFILE_BADGE, null).orEmpty()
        set(value) = sharePref.edit { putString(PROFILE_BADGE, value) }

    var profileBadgesUnlocked : Set<String>
        get() = sharePref.getStringSet(PROFILE_BADGES_UNLOCKED, emptySet()) ?: emptySet()
        set(value) = sharePref.edit { putStringSet(PROFILE_BADGES_UNLOCKED, value) }
}
