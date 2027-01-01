package com.phamthang.base.engine.scene

import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.bus.Bus
import com.phamthang.base.domain.game.intro.Intro
import com.phamthang.base.domain.game.intro.IntroSubject
import com.phamthang.base.domain.game.intro.introSubject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/** Thứ đang được giới thiệu. Là xe thì có [busId] và [anchor], tức giữa mép trên của xe trên màn hình. */
data class IntroTarget(val intro: Intro, val count: Int, val busId: Int? = null, val anchor: ScreenPoint? = null)

/**
 * Chọn thứ cần giới thiệu trong màn đang chơi: mỗi lúc một thứ, chạm vào xe bất kỳ thì xong thứ đó.
 * Thứ chưa có mặt trên sân thì để dành cho màn sau. Chạy trên luồng OpenGL, riêng [pending] đặt được từ luồng giao diện.
 */
class IntroGuide {
    /** Những thứ người chơi chưa được giới thiệu. */
    @Volatile
    var pending: List<Intro> = emptyList()

    private val _target = MutableStateFlow<IntroTarget?>(null)
    val target: StateFlow<IntroTarget?> = _target.asStateFlow()

    private val _finished = MutableSharedFlow<Intro>(extraBufferCapacity = Intro.entries.size)

    /** Phát ra khi người chơi đã xem xong một thứ, để lưu lại. */
    val finished: SharedFlow<Intro> = _finished.asSharedFlow()

    /** [pending] chỉ đổi sau khi luồng giao diện nhận được [finished], nên phải tự nhớ những thứ đã xong. */
    private val done = mutableSetOf<Intro>()
    private var rest = 0f

    /** [anchorOf] cho biết chỗ đặt nhãn của một xe. Khi không [isAllowed] thì ẩn nhưng chưa tính là đã xem. */
    fun update(engine: GameEngine, dt: Float, isAllowed: Boolean, anchorOf: (Bus) -> ScreenPoint) {
        rest = (rest - dt).coerceAtLeast(0f)
        _target.value = if (isAllowed && rest == 0f && engine.status == GameStatus.Playing) find(engine, anchorOf) else null
    }

    private fun find(engine: GameEngine, anchorOf: (Bus) -> ScreenPoint): IntroTarget? {
        for (intro in pending) {
            if (intro in done) continue
            val subject = engine.introSubject(intro) ?: continue
            return when (subject) {
                is IntroSubject.OfBus -> IntroTarget(intro, subject.count, subject.bus.id, anchorOf(subject.bus))
                is IntroSubject.OfFence -> IntroTarget(intro, subject.count)
            }
        }
        return null
    }

    /** Người chơi vừa chạm vào một xe bất kỳ. */
    fun onBusTapped() {
        val intro = _target.value?.intro ?: return
        done += intro
        _target.value = null
        rest = REST_SECONDS
        _finished.tryEmit(intro)
    }

    private companion object {
        /** Nghỉ một nhịp trước khi giới thiệu thứ tiếp theo, để người chơi kịp thấy câu cũ đã đổi. */
        const val REST_SECONDS = 0.7f
    }
}
