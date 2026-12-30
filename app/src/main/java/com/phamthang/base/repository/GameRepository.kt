package com.phamthang.base.repository

import com.phamthang.base.domain.game.Level
import com.phamthang.base.domain.game.Skill

interface GameRepository {
    /** Màn đang chơi dở, bắt đầu từ 1. */
    suspend fun getCurrentLevel(): Result<Int>
    suspend fun saveCurrentLevel(number: Int): Result<Unit>
    suspend fun getLevelCount(): Result<Int>
    suspend fun getLevel(number: Int): Result<Level>
    suspend fun isSoundOn(): Result<Boolean>
    suspend fun setSoundOn(isOn: Boolean): Result<Unit>

    /** Số lượt còn lại của từng skill. */
    suspend fun getSkillCounts(): Result<Map<Skill, Int>>
    suspend fun saveSkillCount(skill: Skill, count: Int): Result<Unit>
}
