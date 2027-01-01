package com.phamthang.base.presentation.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.core.extension.vibrate
import com.phamthang.base.domain.game.skill.Skill
import com.phamthang.base.engine.control.SkillController
import com.phamthang.base.engine.control.SlotController
import com.phamthang.base.engine.scene.GameScene
import com.phamthang.base.engine.scene.GuideTarget
import com.phamthang.base.engine.scene.IntroTarget
import com.phamthang.base.engine.scene.TowChoice
import com.phamthang.base.engine.sound.GameSound
import com.phamthang.base.presentation.skin.MapSkinUiState
import com.phamthang.base.presentation.skin.MapSkinViewModel
import com.phamthang.base.presentation.skin.SkinUiState
import com.phamthang.base.presentation.skin.SkinViewModel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull

/** Chứa sân chơi 3D của libGDX và nối nó với [GameViewModel]. */
class GameFragment : AndroidFragmentApplication() {

    private val viewModel: GameViewModel by activityViewModels()
    private val skinViewModel: SkinViewModel by activityViewModels()
    private val mapSkinViewModel: MapSkinViewModel by activityViewModels()
    private var scene: GameScene? = null

    /** Điều khiển và lắng nghe các ô bến. Dùng được ngay, kể cả trước khi sân chơi vẽ xong. */
    val slots = SlotController()

    /** Dùng và lắng nghe ba skill. Dùng được ngay, kể cả trước khi sân chơi vẽ xong. */
    val skills = SkillController()

    /** Số điểm ảnh ở đáy màn hình bị thanh skill che. */
    var bottomInset = 0
        set(value) {
            field = value
            scene?.bottomInset = value
        }

    private val _sounds = MutableSharedFlow<GameSound>(
        extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** Các âm thanh sân chơi muốn phát. */
    val sounds: SharedFlow<GameSound> = _sounds.asSharedFlow()

    private val _guideTarget = MutableStateFlow<GuideTarget?>(null)

    /** Xe đang được chỉ cho người chơi chạm, hoặc null khi không hướng dẫn. */
    val guideTarget: StateFlow<GuideTarget?> = _guideTarget.asStateFlow()

    private val _introTarget = MutableStateFlow<IntroTarget?>(null)

    /** Loại xe hoặc vật cản mới đang được giới thiệu, null khi không có. */
    val introTarget: StateFlow<IntroTarget?> = _introTarget.asStateFlow()

    private val _towChoices = MutableStateFlow<List<TowChoice>>(emptyList())

    /** Các xe đang đậu ở bến lúc người chơi chọn xe để kéo, rỗng khi không chọn. */
    val towChoices: StateFlow<List<TowChoice>> = _towChoices.asStateFlow()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val scene = GameScene(slots, _sounds, skills).also { this.scene = it }
        scene.bottomInset = bottomInset
        return initializeForView(scene, createConfig())
    }

    private fun createConfig() = AndroidApplicationConfiguration().apply {
        depth = 24
        stencil = 8 // bóng đổ
        numSamples = 4 // khử răng cưa
        useAccelerometer = false
        useCompass = false
        disableAudio = true
        useWakelock = true
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val scene = scene ?: return
        var loadedAttempt = 0
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state !is GameUiState.Success) return@collectLifecycleFlow
            scene.fast = state.isFast
            scene.isGuiding = state.isGuiding
            scene.intros.pending = state.pendingIntros
            scene.isChoosingTow = state.towSelection != null
            scene.hasSkillLeft = state.usedSkills.size < Skill.entries.size
            if (state.attempt != loadedAttempt) {
                loadedAttempt = state.attempt
                // Sân chơi dựng lại từ đầu, ví dụ sau khi xoay máy: các xe đang chọn không còn nữa
                viewModel.endTowSelection()
                scene.load(state.level, state.attempt)
            }
        }
        collectLifecycleFlow(skinViewModel.uiState) { state ->
            if (state is SkinUiState.Success) scene.skin = state.selected
        }
        collectLifecycleFlow(mapSkinViewModel.uiState) { state ->
            if (state is MapSkinUiState.Success) scene.mapSkin = state.selected
        }
        collectLifecycleFlow(scene.progress.filterNotNull()) { viewModel.onProgress(it) }
        collectLifecycleFlow(scene.guideTarget) { target ->
            val wasGuiding = _guideTarget.value != null
            _guideTarget.value = target
            if (wasGuiding && target == null) viewModel.finishGuide()
        }
        collectLifecycleFlow(scene.intros.target) { _introTarget.value = it }
        collectLifecycleFlow(scene.intros.finished) { viewModel.finishIntro(it) }
        collectLifecycleFlow(scene.towChoices) { _towChoices.value = it }
        collectLifecycleFlow(scene.crashes) {
            if ((viewModel.uiState.value as? GameUiState.Success)?.isVibrationOn == true) context?.vibrate()
        }
        collectLifecycleFlow(slots.events) { slots.dispatch(it) }
        collectLifecycleFlow(skills.events) { skills.dispatch(it) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        scene = null
        _guideTarget.value = null
        _introTarget.value = null
        _towChoices.value = emptyList()
    }
}
