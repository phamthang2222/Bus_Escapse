package com.phamthang.base.ui.feature.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.phamthang.base.R
import com.phamthang.base.ui.feature.game.scene.GameSound
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Phát âm thanh của game. Muốn đổi tiếng nào thì thay file cùng tên trong res/raw.
 * Dùng trên main thread; nhớ gọi [release] khi đóng màn hình.
 */
class GameSoundPlayer @Inject constructor(@ApplicationContext private val context: Context) {

    var isEnabled = true

    private val pool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds: Map<GameSound, List<Int>> = GameSound.entries.associateWith { sound ->
        sound.files.map { pool.load(context, it, 1) }
    }
    private var boardCount = 0
    private var lastBoardAt = 0L

    fun play(sound: GameSound) {
        if (!isEnabled) return
        val ids = soundIds[sound].orEmpty()
        if (ids.isEmpty()) return
        val id = if (sound == GameSound.BOARD) nextBoardSound(ids) ?: return else ids.first()
        pool.play(id, 1f, 1f, if (sound == GameSound.BOARD) 0 else 1, 0, 1f)
    }

    /** Khách lên xe rất nhanh: đổi cao độ luân phiên và bỏ bớt tiếng quá sát nhau cho đỡ ồn. */
    private fun nextBoardSound(ids: List<Int>): Int? {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBoardAt < BOARD_GAP_MS) return null
        lastBoardAt = now
        return ids[boardCount++ % ids.size]
    }

    fun pause() = pool.autoPause()

    fun resume() = pool.autoResume()

    fun release() = pool.release()

    private companion object {
        const val MAX_STREAMS = 8
        const val BOARD_GAP_MS = 55L
    }
}

/** Các file trong res/raw; tiếng có nhiều file thì phát luân phiên. */
private val GameSound.files: List<Int>
    get() = when (this) {
        GameSound.TAP -> listOf(R.raw.sfx_tap)
        GameSound.LAUNCH -> listOf(R.raw.sfx_launch)
        GameSound.LAUNCH_SPORT -> listOf(R.raw.sfx_launch_sport)
        GameSound.LAUNCH_HEAVY -> listOf(R.raw.sfx_launch_heavy)
        GameSound.LAUNCH_FIRE -> listOf(R.raw.sfx_launch_fire)
        GameSound.LAUNCH_ICE_CREAM -> listOf(R.raw.sfx_launch_ice_cream)
        GameSound.LAUNCH_CAT -> listOf(R.raw.sfx_launch_cat)
        GameSound.CRASH -> listOf(R.raw.sfx_crash)
        GameSound.BLOCKED -> listOf(R.raw.sfx_blocked)
        GameSound.BOARD -> listOf(R.raw.sfx_board_1, R.raw.sfx_board_2, R.raw.sfx_board_3)
        GameSound.BUS_FULL -> listOf(R.raw.sfx_bus_full)
        GameSound.SLOT_OPEN -> listOf(R.raw.sfx_slot_open)
        GameSound.FENCE_OPEN -> listOf(R.raw.sfx_fence_open)
        GameSound.ICE_KNOCK -> listOf(R.raw.sfx_ice_knock)
        GameSound.ICE_BREAK -> listOf(R.raw.sfx_ice_break)
        GameSound.SKIN_SELECT -> listOf(R.raw.sfx_skin_select)
        GameSound.SKIN_UNLOCK -> listOf(R.raw.sfx_skin_unlock)
        GameSound.WIN -> listOf(R.raw.sfx_win)
        GameSound.LOSE -> listOf(R.raw.sfx_lose)
    }
