package com.phamthang.base.ui.feature.game

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.R
import com.phamthang.base.ads.AdsHelper
import com.phamthang.base.dialog.DialogReward
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.toast
import com.phamthang.base.extention.vibrate
import com.phamthang.base.ui.feature.game.scene.GameScene
import com.phamthang.base.utils.Constants
import kotlinx.coroutines.flow.filterNotNull

/** Chứa sân chơi 3D của libGDX và nối nó với [GameViewModel]. */
class GameFragment : AndroidFragmentApplication() {

    private val viewModel: GameViewModel by activityViewModels()
    private var scene: GameScene? = null

    /** Ô bến đang chờ mở bằng quảng cáo. */
    private var pendingDock: Int? = null
    private var isWaitingForAd = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val scene = GameScene().also { this.scene = it }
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
        setupDockReward(scene)
    }

    override fun onResume() {
        super.onResume()
        // Quay lại từ quảng cáo; nếu hộp thoại vẫn mở thì game tiếp tục dừng
        if (childFragmentManager.fragments.none { it is DialogReward }) scene?.paused = false
    }

    /** Chạm ô bến bị khóa thì hiện [DialogReward]; xem 1 quảng cáo mở ô đó, xem 2 quảng cáo mở hết. */
    private fun setupDockReward(scene: GameScene) {
        AdsHelper.loadReward(requireActivity(), Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        AdsHelper.loadReward(requireActivity(), Constants.AdsKey.rewarded_all, Constants.RemoteKeys.rewarded_all)

        collectLifecycleFlow(scene.dockRequests) { dock ->
            pendingDock = dock
            isWaitingForAd = false
            DialogReward.newInstance(DialogReward.TYPE_DOCK).safeShow(childFragmentManager)
        }
        childFragmentManager.setFragmentResultListener(DialogReward.REQUEST_KEY, viewLifecycleOwner) { _, bundle ->
            isWaitingForAd = true
            when (bundle.getString(DialogReward.KEY_ACTION_TYPE)) {
                DialogReward.ACTION_WATCH -> watchAdForOneDock(scene)
                DialogReward.ACTION_WATCH_ALL -> watchAdsForAllDocks(scene)
            }
        }
        childFragmentManager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentDestroyed(fm: FragmentManager, f: Fragment) {
                if (f is DialogReward && !isWaitingForAd) scene.paused = false
            }
        }, false)
    }

    private fun watchAdForOneDock(scene: GameScene) {
        val dock = pendingDock ?: return
        AdsHelper.showReward(
            activity = requireActivity(),
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = { onRewardNotEarned(scene) }
        ) {
            scene.unlockDock(dock)
            scene.paused = false
        }
    }

    private fun watchAdsForAllDocks(scene: GameScene) {
        AdsHelper.showDoubleReward(
            activity = requireActivity(),
            adsKey = Constants.AdsKey.rewarded_all,
            remoteKey = Constants.RemoteKeys.rewarded_all,
            onNotEarned = { onRewardNotEarned(scene) }
        ) {
            scene.unlockAllDocks()
            scene.paused = false
        }
    }

    private fun onRewardNotEarned(scene: GameScene) {
        scene.paused = false
        context?.let { it.toast(it.getString(R.string.game_dock_not_opened)) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        scene = null
    }
}
