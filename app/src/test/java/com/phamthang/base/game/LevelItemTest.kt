package com.phamthang.base.game

import com.phamthang.base.ui.feature.game.LevelState
import com.phamthang.base.ui.feature.game.levelItems
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelItemTest {

    private fun states(levelCount: Int, current: Int, unlocked: Int) =
        levelItems(levelCount, current, unlocked).map { it.state }

    @Test
    fun `dang choi man moi nhat`() = assertEquals(
        listOf(LevelState.COMPLETE, LevelState.COMPLETE, LevelState.CURRENT, LevelState.LOCKED),
        states(levelCount = 4, current = 3, unlocked = 3)
    )

    @Test
    fun `choi lai man cu thi man moi nhat van mo`() = assertEquals(
        listOf(LevelState.CURRENT, LevelState.COMPLETE, LevelState.OPEN, LevelState.LOCKED),
        states(levelCount = 4, current = 1, unlocked = 3)
    )

    @Test
    fun `qua het thi khong con man nao khoa`() = assertEquals(
        listOf(LevelState.CURRENT, LevelState.COMPLETE, LevelState.COMPLETE),
        states(levelCount = 3, current = 1, unlocked = 4)
    )

    @Test
    fun `so thu tu lien tuc tu 1`() =
        assertEquals((1..10).toList(), levelItems(10, 1, 1).map { it.number })
}
