package com.phamthang.base.presentation.skin

import android.media.AudioManager
import androidx.activity.viewModels
import androidx.annotation.StringRes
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
import com.phamthang.base.engine.sound.GameSound
import com.phamthang.base.engine.sound.GameSoundPlayer
import dagger.hilt.android.AndroidEntryPoint

/**
 * Chọn skin cho xe và map cho sân chơi, mỗi phần một thẻ. Chạm vào một skin xe thì phần trên hiện cả bốn loại
 * xe của skin đó; chạm vào một map thì phần trên hiện sân chơi của map đó.
 */
@AndroidEntryPoint
class BusSkinsActivity : BaseActivity<SkinViewModel, ActivityBusSkinsBinding>() {

    // Không dùng @Inject: KSP của Hilt chưa thấy ActivityBusSkinsBinding khi xử lý field trong class này
    private val soundPlayer by lazy { GameSoundPlayer(applicationContext) }

    private val mapViewModel: MapSkinViewModel by viewModels()

    // Bật tắt từ Remote Config; đọc một lần khi vào màn để nhãn Ads và cú bấm luôn khớp nhau
    private val isSkinAdOn by lazy { AdsHelper.isRewardOn(this, Constants.RemoteKeys.rewarded_skin) }
    private val isMapAdOn by lazy { AdsHelper.isRewardOn(this, Constants.RemoteKeys.rewarded_map) }

    private val skinAdapter by lazy {
        SkinAdapter(isSkinAdOn) { item ->
            soundPlayer.play(GameSound.TAP)
            viewModel.preview(item.skin)
        }
    }

    private val mapAdapter by lazy {
        MapSkinAdapter(isMapAdOn) { item ->
            soundPlayer.play(GameSound.TAP)
            mapViewModel.preview(item.map)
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

    private var isMapTab = false
    private var isWaitingForAd = false

    override fun createViewModel(): Class<SkinViewModel> = SkinViewModel::class.java

    override fun getViewDataBinding(): ActivityBusSkinsBinding = ActivityBusSkinsBinding.inflate(layoutInflater)

    override fun initView() {
        volumeControlStream = AudioManager.STREAM_MUSIC
        soundPlayer.isEnabled = sharePrefApp.isGameSoundOn
        if (isSkinAdOn || isMapAdOn) AdsHelper.loadReward(this, Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        binding.rcvSkin.adapter = skinAdapter
        binding.rcvMap.adapter = mapAdapter
        // Không nháy ảnh khi một ô đổi trạng thái
        binding.rcvSkin.itemAnimator = null
        binding.rcvMap.itemAnimator = null
        for ((size, view) in fleetViews) view.tvSeats.text = getString(R.string.game_skins_seats, size.seats)
        binding.tvTabBuses.clickWithBounce { onTabClick(isMap = false) }
        binding.tvTabMaps.clickWithBounce { onTabClick(isMap = true) }
        binding.llAction.clickWithBounce { onActionClick() }
        renderTab()
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state is SkinUiState.Success) skinAdapter.submitList(state.items)
            renderPreview()
        }
        collectLifecycleFlow(mapViewModel.uiState) { state ->
            if (state is MapSkinUiState.Success) mapAdapter.submitList(state.items)
            renderPreview()
        }
        collectLifecycleFlow(viewModel.events) { event ->
            soundPlayer.play(
                when (event) {
                    is SkinEvent.Unlocked -> GameSound.SKIN_UNLOCK
                    is SkinEvent.Selected -> GameSound.SKIN_SELECT
                }
            )
        }
        collectLifecycleFlow(mapViewModel.events) { event ->
            soundPlayer.play(
                when (event) {
                    is MapSkinEvent.Unlocked -> GameSound.SKIN_UNLOCK
                    is MapSkinEvent.Selected -> GameSound.SKIN_SELECT
                }
            )
        }
    }

    private fun onTabClick(isMap: Boolean) {
        if (isMapTab == isMap) return
        soundPlayer.play(GameSound.TAP)
        isMapTab = isMap
        renderTab()
        renderPreview()
        binding.nsvContent.scrollTo(0, 0)
    }

    private fun renderTab() = with(binding) {
        tvTabBuses.isSelected = !isMapTab
        tvTabMaps.isSelected = isMapTab
        tvTitle.setText(if (isMapTab) R.string.game_maps_title else R.string.game_skins_title)
        tvChoose.setText(if (isMapTab) R.string.game_maps_choose else R.string.game_skins_choose)
        ivHero.isVisible = !isMapTab
        llFleet.isVisible = !isMapTab
        rcvSkin.isVisible = !isMapTab
        rcvMap.isVisible = isMapTab
    }

    /** Vẽ phần trên và nút bấm theo thẻ đang mở. */
    private fun renderPreview() {
        if (isMapTab) {
            (mapViewModel.uiState.value as? MapSkinUiState.Success)?.let { renderMap(it.previewed) }
        } else {
            (viewModel.uiState.value as? SkinUiState.Success)?.let { renderSkin(it.previewed) }
        }
    }

    private fun renderSkin(item: SkinItem) = with(binding) {
        ivHeader.setImageResource(R.drawable.bg_bus_skins)
        tvSkinName.setText(item.skin.nameRes)
        ivHero.setImageResource(item.skin.heroRes)
        for ((size, view) in fleetViews) view.ivBus.setImageResource(item.skin.fleetRes(size))
        renderAction(item.isSelected, needsAd = !item.isUnlocked && isSkinAdOn)
    }

    private fun renderMap(item: MapSkinItem) = with(binding) {
        ivHeader.setImageResource(item.map.heroRes)
        tvSkinName.setText(item.map.nameRes)
        renderAction(item.isSelected, needsAd = !item.isUnlocked && isMapAdOn)
    }

    private fun renderAction(isUsed: Boolean, needsAd: Boolean) = with(binding) {
        ivActionAds.isVisible = needsAd
        tvAction.setText(
            when {
                needsAd -> R.string.game_watch_ad
                isUsed -> R.string.game_skin_in_use
                else -> R.string.game_skin_use
            }
        )
        llAction.isEnabled = !isUsed
        val outline = if (isUsed) R.color.game_text_outline_tile else R.color.game_text_outline_action
        val shadow = if (isUsed) R.color.game_text_outline_tile else R.color.game_text_shadow_action
        tvAction.setStroke(getColor(outline), resources.getDimension(R.dimen.game_action_stroke))
        tvAction.setShadow(getColor(shadow), resources.getDimension(R.dimen.game_action_shadow))
    }

    // region Skin xe và map: sửa logic mở khóa ở đây

    private fun onActionClick() {
        soundPlayer.play(GameSound.TAP)
        if (isMapTab) onMapActionClick() else onSkinActionClick()
    }

    private fun onSkinActionClick() {
        val item = (viewModel.uiState.value as? SkinUiState.Success)?.previewed ?: return
        val skin = item.skin
        when {
            item.isUnlocked -> viewModel.selectSkin(skin)
            isSkinAdOn -> watchAd(R.string.game_skin_not_unlocked) { viewModel.unlockSkin(skin) }
            else -> viewModel.unlockSkin(skin)
        }
    }

    private fun onMapActionClick() {
        val item = (mapViewModel.uiState.value as? MapSkinUiState.Success)?.previewed ?: return
        val map = item.map
        when {
            item.isUnlocked -> mapViewModel.selectMap(map)
            isMapAdOn -> watchAd(R.string.game_map_not_unlocked) { mapViewModel.unlockMap(map) }
            else -> mapViewModel.unlockMap(map)
        }
    }

    /** Xem hết quảng cáo thì gọi [onEarned], tức mở khóa vĩnh viễn và dùng luôn; bỏ dở thì báo [notEarned]. */
    private fun watchAd(@StringRes notEarned: Int, onEarned: () -> Unit) {
        if (isWaitingForAd) return
        isWaitingForAd = true
        AdsHelper.showReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = {
                isWaitingForAd = false
                toast(getString(notEarned))
            }
        ) {
            isWaitingForAd = false
            onEarned()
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
