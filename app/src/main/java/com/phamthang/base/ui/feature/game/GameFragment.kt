package com.phamthang.base.ui.feature.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.vibrate
import com.phamthang.base.ui.feature.game.scene.GameScene
import com.phamthang.base.ui.feature.game.scene.SlotController
import kotlinx.coroutines.flow.filterNotNull

/** Chứa sân chơi 3D của libGDX và nối nó với [GameViewModel]. */
class GameFragment : AndroidFragmentApplication() {

    private val viewModel: GameViewModel by activityViewModels()
    private var scene: GameScene? = null

    /** Điều khiển và lắng nghe các ô bến. Dùng được ngay, kể cả trước khi sân chơi vẽ xong. */
    val slots = SlotController()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val scene = GameScene(slots).also { this.scene = it }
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
            if (state.attempt != loadedAttempt) {
                loadedAttempt = state.attempt
                scene.load(state.level, state.attempt)
            }
        }
        collectLifecycleFlow(scene.progress.filterNotNull()) { viewModel.onProgress(it) }
        collectLifecycleFlow(scene.crashes) { context?.vibrate() }
        collectLifecycleFlow(slots.events) { slots.dispatch(it) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        scene = null
    }
}
