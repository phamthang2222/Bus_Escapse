package com.phamthang.base.ui.feature.game

import android.media.AudioManager
import android.view.View
import androidx.activity.viewModels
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
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.ui.feature.game.scene.GameSound
import com.phamthang.base.ui.feature.game.scene.SlotController
import com.phamthang.base.ui.feature.game.scene.SlotListener
import com.phamthang.base.ui.feature.game.scene.SlotState
import com.phamthang.base.utils.Constants
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameActivity : BaseActivity<GameViewModel, ActivityGameBinding>(), AndroidFragmentApplication.Callbacks,
    SkinListener {

    // Không dùng @Inject: KSP của Hilt chưa thấy ActivityGameBinding khi xử lý field trong class này
    private val soundPlayer by lazy { GameSoundPlayer(applicationContext) }

    private val skinViewModel: SkinViewModel by viewModels()

    private val gameFragment: GameFragment by lazy {
        supportFragmentManager.findFragmentById(R.id.fcvGame) as GameFragment
    }
    private val slots: SlotController get() = gameFragment.slots

    private sealed interface Reward {
        data class Slot(val index: Int) : Reward
        data class Skin(val skin: BusSkin) : Reward
    }

    /** Món đang chờ mở bằng quảng cáo. */
    private var pendingReward: Reward? = null
    private var isWaitingForAd = false

    override fun createViewModel(): Class<GameViewModel> = GameViewModel::class.java

    override fun getViewDataBinding(): ActivityGameBinding = ActivityGameBinding.inflate(layoutInflater)

    override fun initView() {
        volumeControlStream = AudioManager.STREAM_MUSIC
        binding.ivRestart.tapWithSound { viewModel.restart() }
        binding.tvSpeed.tapWithSound { viewModel.toggleSpeed() }
        binding.ivSkin.tapWithSound { openSkins() }
        binding.ivSound.tapWithSound { viewModel.toggleSound() }
        if (BuildConfig.DEBUG) binding.llInfo.tap { pickLevel() }
        setupReward()
        slots.listener = slotListener
    }

    private fun View.tapWithSound(action: () -> Unit) = tap {
        soundPlayer.play(GameSound.TAP)
        action()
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
            if (!slot.isUnlocked) showReward(Reward.Slot(slot.index), DialogReward.TYPE_DOCK)
        }
    }

    // endregion

    // region Skin xe: sửa logic mở khóa ở đây

    private fun openSkins() {
        slots.pauseGame()
        SkinDialog().safeShow(supportFragmentManager)
    }

    override fun onSkinClick(item: SkinItem) {
        if (item.isUnlocked) {
            soundPlayer.play(GameSound.SKIN_SELECT)
            skinViewModel.selectSkin(item.skin)
        } else {
            showReward(Reward.Skin(item.skin), DialogReward.TYPE_SKIN)
        }
    }

    override fun onSkinUnlocked(skin: BusSkin) = soundPlayer.play(GameSound.SKIN_UNLOCK)

    // endregion

    // region Xem quảng cáo nhận thưởng

    private fun setupReward() {
        AdsHelper.loadReward(this, Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        AdsHelper.loadReward(this, Constants.AdsKey.rewarded_all, Constants.RemoteKeys.rewarded_all)

        supportFragmentManager.setFragmentResultListener(DialogReward.REQUEST_KEY, this) { _, bundle ->
            isWaitingForAd = true
            when (bundle.getString(DialogReward.KEY_ACTION_TYPE)) {
                DialogReward.ACTION_WATCH -> watchAd()
                DialogReward.ACTION_WATCH_ALL -> watchAdsForAllSlots()
            }
        }
        // Đóng hết dialog mà không xem quảng cáo thì game chạy tiếp
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentDestroyed(fm: FragmentManager, f: Fragment) {
                if (f.isGameDialog && !isWaitingForAd) resumeIfNoDialog(closing = f)
            }
        }, false)
    }

    private val Fragment.isGameDialog get() = this is DialogReward || this is SkinDialog

    private fun resumeIfNoDialog(closing: Fragment? = null) {
        if (supportFragmentManager.fragments.none { it !== closing && it.isGameDialog }) slots.resumeGame()
    }

    private fun showReward(reward: Reward, dialogType: Int) {
        pendingReward = reward
        isWaitingForAd = false
        slots.pauseGame()
        DialogReward.newInstance(dialogType).safeShow(supportFragmentManager)
    }

    private fun watchAd() {
        val reward = pendingReward ?: return onRewardNotEarned()
        AdsHelper.showReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = ::onRewardNotEarned
        ) {
            isWaitingForAd = false
            when (reward) {
                is Reward.Slot -> slots.unlockSlot(reward.index)
                is Reward.Skin -> skinViewModel.unlockSkin(reward.skin)
            }
            resumeIfNoDialog()
        }
    }

    private fun watchAdsForAllSlots() {
        AdsHelper.showDoubleReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_all,
            remoteKey = Constants.RemoteKeys.rewarded_all,
            onNotEarned = ::onRewardNotEarned
        ) {
            isWaitingForAd = false
            slots.unlockAllSlots()
            resumeIfNoDialog()
        }
    }

    private fun onRewardNotEarned() {
        isWaitingForAd = false
        resumeIfNoDialog()
        val isSkin = pendingReward is Reward.Skin
        toast(getString(if (isSkin) R.string.game_skin_not_unlocked else R.string.game_dock_not_opened))
    }

    override fun onResume() {
        super.onResume()
        // Quay lại từ quảng cáo; nếu dialog vẫn mở thì game tiếp tục dừng
        resumeIfNoDialog()
        soundPlayer.resume()
    }

    override fun onPause() {
        super.onPause()
        soundPlayer.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        soundPlayer.release()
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
        collectLifecycleFlow(gameFragment.sounds) { soundPlayer.play(it) }
        collectLifecycleFlow(skinViewModel.events) { event ->
            when (event) {
                is SkinEvent.Unlocked -> onSkinUnlocked(event.skin)
                is SkinEvent.Selected -> onSkinSelected(event.skin)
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
        soundPlayer.isEnabled = state.isSoundOn
        ivSound.setImageResource(if (state.isSoundOn) R.drawable.ic_game_sound_on else R.drawable.ic_game_sound_off)
        ivSound.contentDescription = getString(if (state.isSoundOn) R.string.game_sound_off else R.string.game_sound_on)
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
        btnResult.tapWithSound(action)
        flResult.visibleOrGone(true)
    }
}
