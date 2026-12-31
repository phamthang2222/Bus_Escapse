package com.phamthang.base.presentation.skin

import android.media.AudioManager
import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.core.extension.toast
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.ActivityBusSkinsBinding
import com.phamthang.base.databinding.ItemFleetBusBinding
import com.phamthang.base.domain.game.bus.BusSize
import com.phamthang.base.domain.skin.BusSkin
import com.phamthang.base.engine.sound.GameSound
import com.phamthang.base.engine.sound.GameSoundPlayer
import dagger.hilt.android.AndroidEntryPoint

/** Chọn skin cho xe. Chạm vào một skin thì phần trên hiện cả bốn loại xe của skin đó. */
@AndroidEntryPoint
class BusSkinsActivity : BaseActivity<SkinViewModel, ActivityBusSkinsBinding>() {

    // Không dùng @Inject: KSP của Hilt chưa thấy ActivityBusSkinsBinding khi xử lý field trong class này
    private val soundPlayer by lazy { GameSoundPlayer(applicationContext) }

    // Bật tắt từ Remote Config; đọc một lần khi vào màn để nhãn Ads và cú bấm luôn khớp nhau
    private val isAdOn by lazy { AdsHelper.isRewardOn(this, Constants.RemoteKeys.rewarded_skin) }

    private val adapter by lazy {
        SkinAdapter(isAdOn) { item ->
            soundPlayer.play(GameSound.TAP)
            viewModel.preview(item.skin)
        }
    }

    private val fleetViews: Map<BusSize, ItemFleetBusBinding> by lazy {
        mapOf(
            BusSize.MINI to binding.fleet4,
            BusSize.SMALL to binding.fleet6,
            BusSize.BIG to binding.fleet10,
            BusSize.TRUCK to binding.fleet30
        )
    }

    private var isWaitingForAd = false

    override fun createViewModel(): Class<SkinViewModel> = SkinViewModel::class.java

    override fun getViewDataBinding(): ActivityBusSkinsBinding = ActivityBusSkinsBinding.inflate(layoutInflater)

    override fun initView() {
        volumeControlStream = AudioManager.STREAM_MUSIC
        soundPlayer.isEnabled = sharePrefApp.isGameSoundOn
        if (isAdOn) AdsHelper.loadReward(this, Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        binding.rcvSkin.adapter = adapter
        // Không nháy ảnh khi một ô đổi trạng thái
        binding.rcvSkin.itemAnimator = null
        for ((size, view) in fleetViews) view.tvSeats.text = getString(R.string.game_skins_seats, size.seats)
        binding.llAction.clickWithBounce { onActionClick() }
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state is SkinUiState.Success) render(state)
        }
        collectLifecycleFlow(viewModel.events) { event ->
            soundPlayer.play(
                when (event) {
                    is SkinEvent.Unlocked -> GameSound.SKIN_UNLOCK
                    is SkinEvent.Selected -> GameSound.SKIN_SELECT
                }
            )
        }
    }

    private fun render(state: SkinUiState.Success) = with(binding) {
        val item = state.previewed
        adapter.submitList(state.items)
        tvSkinName.setText(item.skin.nameRes)
        ivHero.setImageResource(item.skin.heroRes)
        for ((size, view) in fleetViews) view.ivBus.setImageResource(item.skin.fleetRes(size))
        renderAction(item)
    }

    private fun renderAction(item: SkinItem) = with(binding) {
        ivActionAds.isVisible = !item.isUnlocked && isAdOn
        tvAction.setText(
            when {
                !item.isUnlocked && isAdOn -> R.string.game_watch_ad
                item.isSelected -> R.string.game_skin_in_use
                else -> R.string.game_skin_use
            }
        )
        llAction.isEnabled = !item.isSelected
        val outline = if (item.isSelected) R.color.game_text_outline_tile else R.color.game_text_outline_action
        val shadow = if (item.isSelected) R.color.game_text_outline_tile else R.color.game_text_shadow_action
        tvAction.setStroke(getColor(outline), resources.getDimension(R.dimen.game_action_stroke))
        tvAction.setShadow(getColor(shadow), resources.getDimension(R.dimen.game_action_shadow))
    }

    // region Skin xe: sửa logic mở khóa ở đây

    private fun onActionClick() {
        val item = (viewModel.uiState.value as? SkinUiState.Success)?.previewed ?: return
        soundPlayer.play(GameSound.TAP)
        when {
            item.isUnlocked -> viewModel.selectSkin(item.skin)
            isAdOn -> unlockWithAd(item.skin)
            else -> viewModel.unlockSkin(item.skin)
        }
    }

    /** Xem hết quảng cáo thì mở khóa vĩnh viễn và dùng luôn skin đó. */
    private fun unlockWithAd(skin: BusSkin) {
        if (isWaitingForAd) return
        isWaitingForAd = true
        AdsHelper.showReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = {
                isWaitingForAd = false
                toast(getString(R.string.game_skin_not_unlocked))
            }
        ) {
            isWaitingForAd = false
            viewModel.unlockSkin(skin)
        }
    }

    // endregion

    override fun onResume() {
        super.onResume()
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
}
