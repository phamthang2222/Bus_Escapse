package com.phamthang.base.ui.feature.game

import android.media.AudioManager
import android.view.View
import androidx.activity.viewModels
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.BuildConfig
import com.phamthang.base.R
import com.phamthang.base.ads.AdsHelper
import com.phamthang.base.base.BaseActivity
import com.phamthang.base.databinding.ActivityGameBinding
import com.phamthang.base.databinding.ItemGameSkillBinding
import com.phamthang.base.dialog.DialogReward
import com.phamthang.base.extention.clickWithBounce
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.tap
import com.phamthang.base.extention.toast
import com.phamthang.base.extention.visibleOrGone
import com.phamthang.base.domain.game.BusColor
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import com.phamthang.base.domain.game.Skill
import com.phamthang.base.domain.game.SkillError
import com.phamthang.base.ui.default_ui.setting.SettingActivity
import com.phamthang.base.ui.feature.game.dialog.GameDialogAction
import com.phamthang.base.ui.feature.game.dialog.GameDialogFragment
import com.phamthang.base.ui.feature.game.dialog.GameDialogHost
import com.phamthang.base.ui.feature.game.dialog.SkillHelpDialog
import com.phamthang.base.ui.feature.game.dialog.SkillHelpListener
import com.phamthang.base.ui.feature.game.scene.GameSound
import com.phamthang.base.ui.feature.game.scene.SkillController
import com.phamthang.base.ui.feature.game.scene.SkillListener
import com.phamthang.base.ui.feature.game.scene.SlotController
import com.phamthang.base.ui.feature.game.scene.SlotListener
import com.phamthang.base.ui.feature.game.scene.SlotState
import com.phamthang.base.ui.feature.game.scene.TowChoice
import com.phamthang.base.utils.Constants
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameActivity : BaseActivity<GameViewModel, ActivityGameBinding>(), AndroidFragmentApplication.Callbacks,
    SkinListener, GameDialogHost, SkillHelpListener {

    // Không dùng @Inject: KSP của Hilt chưa thấy ActivityGameBinding khi xử lý field trong class này
    private val soundPlayer by lazy { GameSoundPlayer(applicationContext) }

    private val skinViewModel: SkinViewModel by viewModels()

    private val gameFragment: GameFragment by lazy {
        supportFragmentManager.findFragmentById(R.id.fcvGame) as GameFragment
    }
    private val slots: SlotController get() = gameFragment.slots
    private val skills: SkillController get() = gameFragment.skills

    private sealed interface Reward {
        data class Slot(val index: Int) : Reward
        data class Skin(val skin: BusSkin) : Reward
        data class SkillUse(val skill: Skill) : Reward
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
        binding.ivSkin.visibleOrGone(BusSkin.IS_CHANGEABLE)
        binding.ivSkin.tapWithSound { openSkins() }
        binding.ivSound.tapWithSound { viewModel.toggleSound() }
        binding.ivSettings.tapWithSound { showActivity(SettingActivity::class.java, null) }
        binding.ivLevelDown.visibleOrGone(BuildConfig.DEBUG)
        if (BuildConfig.DEBUG) binding.llLevel.tap { pickLevel() }
        setupReward()
        slots.listener = slotListener
        setupSkills()
        setupTowSelection()
    }

    private fun View.tapWithSound(action: () -> Unit) = clickWithBounce {
        soundPlayer.play(GameSound.TAP)
        action()
    }

    override fun playTapSound() = soundPlayer.play(GameSound.TAP)

    override fun onDialogAction(action: GameDialogAction) = when (action) {
        GameDialogAction.QUIT_LEVEL -> finish()
        else -> Unit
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

    // region Skill: sửa logic lượt dùng ở đây

    private val skillViews: Map<Skill, ItemGameSkillBinding> by lazy {
        mapOf(Skill.REFRESH to binding.skillRefresh, Skill.CLEAR to binding.skillClear, Skill.TOW_TRUCK to binding.skillTow)
    }

    private fun setupSkills() {
        setupSkill(Skill.REFRESH, R.drawable.ic_game_skill_refresh, R.string.game_skill_refresh)
        setupSkill(Skill.CLEAR, R.drawable.ic_game_skill_clear, R.string.game_skill_clear)
        setupSkill(Skill.TOW_TRUCK, R.drawable.ic_game_skill_tow, R.string.game_skill_tow)
        binding.root.doOnLayout { gameFragment.bottomInset = it.height - binding.llSkills.top }
        skills.listener = skillListener
    }

    private fun setupSkill(skill: Skill, @DrawableRes icon: Int, @StringRes name: Int) {
        val view = skillViews.getValue(skill)
        view.ivSkill.setImageResource(icon)
        view.tvSkill.setText(name)
        view.root.contentDescription = getString(name)
        view.root.tapWithSound { skills.click(skill) }
    }

    private fun isUsed(skill: Skill) = skill in (viewModel.uiState.value as? GameUiState.Success)?.usedSkills.orEmpty()

    private val skillListener = object : SkillListener {
        override fun onSkillClick(skill: Skill) {
            val state = viewModel.uiState.value as? GameUiState.Success ?: return
            // Bấm đúp vào nút thì chỉ mở một hộp thoại
            if (supportFragmentManager.fragments.any { it.isGameDialog }) return
            when {
                isUsed(skill) -> showMessage(R.string.game_skill_used)
                state.skillCount(skill) > 0 -> openHelp(skill)
                else -> showReward(Reward.SkillUse(skill), DialogReward.TYPE_SKILL)
            }
        }

        override fun onSkillUsed(skill: Skill) = viewModel.onSkillUsed(skill)

        override fun onSkillRejected(skill: Skill, error: SkillError) {
            // Xe còn ở ô chờ thì vẫn nhắc đưa về, kể cả khi đã hết lượt: đó là việc người chơi làm được ngay
            val isBusWaiting = error == SkillError.WAITING_SLOT_BUSY
            val message = error.messageRes ?: return
            showMessage(if (isUsed(skill) && !isBusWaiting) R.string.game_skill_used else message)
        }

        private val SkillError.messageRes: Int?
            @StringRes get() = when (this) {
                SkillError.GAME_ENDED -> null
                SkillError.NOTHING_TO_REFRESH -> R.string.game_skill_nothing_to_refresh
                SkillError.NO_DOCKED_BUS -> R.string.game_skill_no_docked_bus
                SkillError.ONLY_TRUCK_DOCKED -> R.string.game_skill_only_truck_docked
                SkillError.WAITING_SLOT_BUSY -> R.string.game_skill_waiting_slot_busy
                SkillError.BUS_NOT_TOWABLE -> R.string.game_skill_tow_unavailable
            }

        override fun onBusTowedOut() = showMessage(R.string.game_tow_done)

        override fun onTowedBusReturned() = hideMessage()
    }

    /** Skill cần giải thích mà chưa mở được hộp thoại, vì quảng cáo vừa đóng và màn hình chưa hiện lại. */
    private var pendingHelp: Skill? = null

    private fun openHelp(skill: Skill) {
        slots.pauseGame()
        if (supportFragmentManager.isStateSaved) pendingHelp = skill
        else SkillHelpDialog.newInstance(skill).safeShow(supportFragmentManager)
    }

    override fun onPostResume() {
        super.onPostResume()
        val skill = pendingHelp ?: return
        pendingHelp = null
        openHelp(skill)
    }

    override fun onSkillHelpConfirmed(skill: Skill) {
        if (skill == Skill.TOW_TRUCK) viewModel.startTowSelection() else skills.useSkill(skill)
    }

    private val hideMessageAction = Runnable { hideMessage() }

    /** Câu thông báo ngắn phía trên hàng skill, tự ẩn sau vài giây. */
    private fun showMessage(@StringRes message: Int) = with(binding.tvMessage) {
        removeCallbacks(hideMessageAction)
        setText(message)
        isVisible = true
        postDelayed(hideMessageAction, MESSAGE_MILLIS)
        Unit
    }

    private fun hideMessage() {
        binding.tvMessage.isVisible = false
    }

    private fun renderSkills(state: GameUiState.Success) {
        for ((skill, view) in skillViews) {
            val count = state.skillCount(skill)
            view.tvCount.text = count.toString()
            val isUsed = skill in state.usedSkills
            view.tvCount.visibleOrGone(count > 0 && !isUsed)
            view.ivAds.visibleOrGone(count == 0 && !isUsed)
            view.ivLock.visibleOrGone(isUsed)
            view.flSkill.children.filter { it !== view.ivLock }.forEach { it.alpha = if (isUsed) USED_SKILL_ALPHA else 1f }
            val scale = if (state.isAlmostLost && !isUsed) ALERT_SCALE else 1f
            // Không động vào root: root đang nảy theo cú bấm, animate chồng lên thì cú bấm bị mất
            view.flSkill.animate().scaleX(scale).scaleY(scale).start()
        }
    }

    // endregion

    // region Tow Truck: chọn xe để kéo

    private val towSelection get() = (viewModel.uiState.value as? GameUiState.Success)?.towSelection

    private fun setupTowSelection() {
        binding.towSelectView.onChoiceClick = ::onTowChoiceClick
        binding.towPanel.btnTowCancel.tapWithSound { closeTowSelection() }
        binding.towPanel.btnTow.tapWithSound {
            val busId = towSelection?.busId ?: return@tapWithSound
            skills.towBus(busId)
            closeTowSelection()
        }
    }

    private fun onTowChoiceClick(choice: TowChoice) {
        soundPlayer.play(GameSound.TAP)
        if (choice.isTowable) viewModel.selectTowBus(choice.busId) else showMessage(R.string.game_skill_only_truck_selected)
    }

    private fun closeTowSelection() {
        viewModel.endTowSelection()
        resumeIfNoDialog()
    }

    private fun renderTowSelection(selection: TowSelection?) = with(binding) {
        towSelectView.isVisible = selection != null
        towSelectView.selectedBusId = selection?.busId
        towPanel.root.isVisible = selection != null
        towPanel.btnTow.isVisible = selection?.busId != null
        towPanel.tvTowDisabled.isVisible = selection?.busId == null
        llSkills.isInvisible = selection != null
    }

    /** Đang chọn xe thì nút quay lại chỉ đóng phần chọn xe. */
    override fun onBackPressCustom() {
        if (towSelection != null) closeTowSelection() else super.onBackPressCustom()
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

    private val Fragment.isGameDialog get() = this is GameDialogFragment<*> || this is DialogReward || this is SkinDialog

    private fun resumeIfNoDialog(closing: Fragment? = null) {
        if (towSelection != null || pendingHelp != null) return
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
                is Reward.SkillUse -> {
                    // Cộng lượt trước: đóng hộp thoại mà chưa dùng thì lượt vẫn còn
                    viewModel.addSkill(reward.skill)
                    return@showReward openHelp(reward.skill)
                }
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
        val message = when (pendingReward) {
            is Reward.Skin -> R.string.game_skin_not_unlocked
            is Reward.SkillUse -> R.string.game_skill_not_received
            else -> R.string.game_dock_not_opened
        }
        toast(getString(message))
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
        collectLifecycleFlow(gameFragment.guideTarget) { target ->
            if (target == null) binding.guideView.hide()
            else binding.guideView.show(target, getString(R.string.game_guide_tap_bus, getString(target.color.nameRes)))
        }
        collectLifecycleFlow(gameFragment.towChoices) { binding.towSelectView.choices = it }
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
        tvLevel.text = getString(R.string.game_level, state.levelNumber)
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
        renderSkills(state)
        renderTowSelection(state.towSelection)
        when (val status = state.status) {
            GameStatus.Playing -> flResult.visibleOrGone(false)
            GameStatus.Won -> showWon(state.hasNextLevel)
            is GameStatus.Lost -> showLost(status.reason)
        }
    }

    private val BusColor.nameRes: Int
        @StringRes get() = when (this) {
            BusColor.YELLOW -> R.string.game_color_yellow
            BusColor.PINK -> R.string.game_color_pink
            BusColor.CYAN -> R.string.game_color_cyan
            BusColor.GREEN -> R.string.game_color_green
            BusColor.ORANGE -> R.string.game_color_orange
            BusColor.VIOLET -> R.string.game_color_violet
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

    private companion object {
        const val USED_SKILL_ALPHA = 0.57f
        const val MESSAGE_MILLIS = 3500L

        /** Skill còn dùng được phóng to khi sắp thua. */
        const val ALERT_SCALE = 1.15f
    }
}
