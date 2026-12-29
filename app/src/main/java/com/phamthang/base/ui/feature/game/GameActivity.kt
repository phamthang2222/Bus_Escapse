package com.phamthang.base.ui.feature.game

import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.BuildConfig
import com.phamthang.base.R
import com.phamthang.base.ads.AdsHelper
import com.phamthang.base.base.BaseActivity
import com.phamthang.base.databinding.ActivityGameBinding
import com.phamthang.base.dialog.DialogReward
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.tap
import com.phamthang.base.extention.toast
import com.phamthang.base.extention.visibleOrGone
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.ui.feature.game.scene.SlotController
import com.phamthang.base.ui.feature.game.scene.SlotListener
import com.phamthang.base.ui.feature.game.scene.SlotState
import com.phamthang.base.utils.Constants
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameActivity : BaseActivity<GameViewModel, ActivityGameBinding>(), AndroidFragmentApplication.Callbacks {

    private val slots: SlotController by lazy {
        (supportFragmentManager.findFragmentById(R.id.fcvGame) as GameFragment).slots
    }

    /** Ô bến đang chờ mở bằng quảng cáo. */
    private var pendingSlot: Int? = null
    private var isWaitingForAd = false

    override fun createViewModel(): Class<GameViewModel> = GameViewModel::class.java

    override fun getViewDataBinding(): ActivityGameBinding = ActivityGameBinding.inflate(layoutInflater)

    override fun initView() {
        binding.ivRestart.tap { viewModel.restart() }
        binding.tvSpeed.tap { viewModel.toggleSpeed() }
        if (BuildConfig.DEBUG) binding.llInfo.tap { pickLevel() }
        setupSlots()
    }

    /** Chỉ có trong bản debug: chạm vào ô tên màn để nhảy tới màn bất kỳ. */
    private fun pickLevel() {
        val state = viewModel.uiState.value as? GameUiState.Success ?: return
        val names = Array(state.levelCount) { getString(R.string.game_level, it + 1) }
        slots.pauseGame()
        AlertDialog.Builder(this)
            .setTitle(R.string.game_pick_level)
            .setItems(names) { _, index -> viewModel.openLevel(index + 1) }
            .setOnDismissListener { slots.resumeGame() }
            .show()
    }

    // region Ô bến: sửa logic mở khóa ở đây

    private val slotListener = object : SlotListener {
        override fun onSlotClick(slot: SlotState) {
            if (!slot.isUnlocked) showSlotReward(slot.index)
        }
    }

    private fun setupSlots() {
        slots.listener = slotListener
        AdsHelper.loadReward(this, Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        AdsHelper.loadReward(this, Constants.AdsKey.rewarded_all, Constants.RemoteKeys.rewarded_all)

        supportFragmentManager.setFragmentResultListener(DialogReward.REQUEST_KEY, this) { _, bundle ->
            isWaitingForAd = true
            when (bundle.getString(DialogReward.KEY_ACTION_TYPE)) {
                DialogReward.ACTION_WATCH -> watchAdForOneSlot()
                DialogReward.ACTION_WATCH_ALL -> watchAdsForAllSlots()
            }
        }
        // Đóng dialog mà không xem quảng cáo thì game chạy tiếp
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentDestroyed(fm: FragmentManager, f: Fragment) {
                if (f is DialogReward && !isWaitingForAd) slots.resumeGame()
            }
        }, false)
    }

    private fun showSlotReward(index: Int) {
        pendingSlot = index
        isWaitingForAd = false
        slots.pauseGame()
        DialogReward.newInstance(DialogReward.TYPE_DOCK).safeShow(supportFragmentManager)
    }

    private fun watchAdForOneSlot() {
        val index = pendingSlot ?: return
        AdsHelper.showReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = ::onRewardNotEarned
        ) {
            slots.unlockSlot(index)
            slots.resumeGame()
        }
    }

    private fun watchAdsForAllSlots() {
        AdsHelper.showDoubleReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_all,
            remoteKey = Constants.RemoteKeys.rewarded_all,
            onNotEarned = ::onRewardNotEarned
        ) {
            slots.unlockAllSlots()
            slots.resumeGame()
        }
    }

    private fun onRewardNotEarned() {
        slots.resumeGame()
        toast(getString(R.string.game_dock_not_opened))
    }

    override fun onResume() {
        super.onResume()
        // Quay lại từ quảng cáo; nếu dialog vẫn mở thì game tiếp tục dừng
        if (supportFragmentManager.fragments.none { it is DialogReward }) slots.resumeGame()
    }

    // endregion

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            when (state) {
                GameUiState.Loading -> binding.flResult.visibleOrGone(false)
                GameUiState.Error -> showResult(
                    title = getString(R.string.game_lost_title),
                    message = getString(R.string.game_load_error),
                    button = getString(R.string.game_try_again)
                ) { viewModel.loadCurrentLevel() }
                is GameUiState.Success -> render(state)
            }
        }
    }

    /** libGDX gọi khi sân chơi muốn đóng. */
    override fun exit() = finish()

    private fun render(state: GameUiState.Success) = with(binding) {
        val levelName = getString(R.string.game_level, state.levelNumber)
        tvLevel.text = if (BuildConfig.DEBUG) getString(R.string.game_level_pickable, levelName) else levelName
        tvPassengers.text = getString(R.string.game_passengers_left, state.passengersLeft)
        tvSpeed.text = getString(if (state.isFast) R.string.game_speed_fast else R.string.game_speed_normal)
        llLives.contentDescription = getString(R.string.game_lives_left, state.livesLeft)
        listOf(ivHeart1, ivHeart2, ivHeart3).forEachIndexed { index, heart ->
            heart.visibleOrGone(index < state.level.lives)
            heart.setImageResource(if (index < state.livesLeft) R.drawable.ic_game_heart_on else R.drawable.ic_game_heart_off)
        }
        when (val status = state.status) {
            GameStatus.Playing -> flResult.visibleOrGone(false)
            GameStatus.Won -> showWon(state.hasNextLevel)
            is GameStatus.Lost -> showLost(status.reason)
        }
    }

    private fun showWon(hasNextLevel: Boolean) = showResult(
        title = getString(R.string.game_won_title),
        message = getString(if (hasNextLevel) R.string.game_won_message else R.string.game_won_all_message),
        button = getString(if (hasNextLevel) R.string.game_next_level else R.string.game_play_from_start)
    ) { viewModel.nextLevel() }

    private fun showLost(reason: LoseReason) = showResult(
        title = getString(R.string.game_lost_title),
        message = when (reason) {
            LoseReason.TOO_MANY_CRASHES -> getString(R.string.game_lost_crash)
            LoseReason.DOCKS_STUCK -> getString(R.string.game_lost_stuck)
        },
        button = getString(R.string.game_try_again)
    ) { viewModel.restart() }

    private fun showResult(title: String, message: String, button: String, action: () -> Unit) = with(binding) {
        tvResultTitle.text = title
        tvResultMessage.text = message
        btnResult.text = button
        btnResult.tap { action() }
        flResult.visibleOrGone(true)
    }
}
