package com.phamthang.base.domain.game

import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.level.Level
import com.phamthang.base.domain.game.skill.Skill

interface GameRepository {
    /** Màn đang chơi dở, bắt đầu từ 1. */
    suspend fun getCurrentLevel(): Result<Int>
    suspend fun saveCurrentLevel(number: Int): Result<Unit>

    /** Màn cao nhất đã mở; bằng số màn cộng 1 khi đã qua hết. */
    suspend fun getUnlockedLevel(): Result<Int>

    /** Mở tới màn [number]. Không bao giờ khóa lại màn đã mở. */
    suspend fun unlockLevel(number: Int): Result<Unit>
    suspend fun getLevelCount(): Result<Int>
    suspend fun getLevel(number: Int): Result<Level>
    suspend fun isSoundOn(): Result<Boolean>
    suspend fun setSoundOn(isOn: Boolean): Result<Unit>
    suspend fun isMusicOn(): Result<Boolean>
    suspend fun setMusicOn(isOn: Boolean): Result<Unit>
    suspend fun isVibrationOn(): Result<Boolean>
    suspend fun setVibrationOn(isOn: Boolean): Result<Unit>

    /** Người chơi đã làm theo hướng dẫn chạm ở màn đầu chưa. */
    suspend fun isGuideDone(): Result<Boolean>
    suspend fun setGuideDone(): Result<Unit>

    /** Những thứ người chơi đã được giới thiệu. */
    suspend fun getSeenIntros(): Result<Set<Intro>>
    suspend fun setIntroSeen(intro: Intro): Result<Unit>

    /** Số lượt còn lại của từng skill. */
    suspend fun getSkillCounts(): Result<Map<Skill, Int>>
    suspend fun saveSkillCount(skill: Skill, count: Int): Result<Unit>
}
