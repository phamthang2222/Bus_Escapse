package com.phamthang.base.ui.feature.game.scene

import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.GameEvent

/** Các âm thanh của game. */
enum class GameSound {
    TAP,
    LAUNCH, LAUNCH_SPORT, LAUNCH_HEAVY, LAUNCH_FIRE, LAUNCH_ICE_CREAM, LAUNCH_CAT,
    CRASH, BLOCKED, BOARD, BUS_FULL,
    SLOT_OPEN, FENCE_OPEN, ICE_KNOCK, ICE_BREAK,
    SKIN_SELECT, SKIN_UNLOCK,
    WIN, LOSE
}

/** Tiếng xe chạy ra khỏi bãi, riêng cho từng nhóm skin. */
val BusSkin.launchSound: GameSound
    get() = when (this) {
        BusSkin.CLASSIC, BusSkin.SURF -> GameSound.LAUNCH
        BusSkin.ICE_CREAM -> GameSound.LAUNCH_ICE_CREAM
        BusSkin.FIRE_TRUCK -> GameSound.LAUNCH_FIRE
        BusSkin.SUPERCAR, BusSkin.FORMULA, BusSkin.DRIFT -> GameSound.LAUNCH_SPORT
        BusSkin.TANK, BusSkin.ARTILLERY, BusSkin.ARMORED, BusSkin.MONSTER -> GameSound.LAUNCH_HEAVY
        BusSkin.CAT -> GameSound.LAUNCH_CAT
    }

/** Âm thanh của một sự kiện trong sân chơi, hoặc null khi sự kiện không có tiếng. */
internal fun GameEvent.toSound(skin: BusSkin): GameSound? = when (this) {
    is GameEvent.Launched -> skin.launchSound
    is GameEvent.Towed -> GameSound.LAUNCH_HEAVY
    is GameEvent.Refreshed -> GameSound.SKIN_SELECT
    is GameEvent.Crashed -> GameSound.CRASH
    is GameEvent.DocksFull -> GameSound.BLOCKED
    is GameEvent.Boarded -> GameSound.BOARD
    is GameEvent.BusFilled -> GameSound.BUS_FULL
    is GameEvent.DockUnlocked -> GameSound.SLOT_OPEN
    is GameEvent.FenceOpened -> GameSound.FENCE_OPEN
    is GameEvent.StillFrozen -> GameSound.ICE_KNOCK
    is GameEvent.Thawed -> GameSound.ICE_BREAK
    is GameEvent.DockLocked, is GameEvent.TowedOut, is GameEvent.TowedBusReturned -> null
}
