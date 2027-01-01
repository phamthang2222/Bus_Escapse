package com.phamthang.base.presentation.profile

import android.media.AudioManager
import android.view.inputmethod.EditorInfo
import androidx.core.view.isInvisible
import androidx.core.widget.doAfterTextChanged
import com.phamthang.base.R
import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.extension.collectLifecycleFlow
import com.phamthang.base.core.extension.hideKeyboard
import com.phamthang.base.core.extension.toast
import com.phamthang.base.core.util.Constants
import com.phamthang.base.databinding.ActivityEditProfileBinding
import com.phamthang.base.engine.sound.GameSound
import com.phamthang.base.engine.sound.GameSoundPlayer
import dagger.hilt.android.AndroidEntryPoint

/** Sửa tên, ảnh đại diện và huy hiệu. Bấm Confirm mới lưu; thoát ra thì bỏ phần đang sửa. */
@AndroidEntryPoint
class EditProfileActivity : BaseActivity<EditProfileViewModel, ActivityEditProfileBinding>() {

    // Không dùng @Inject: KSP của Hilt chưa thấy ActivityEditProfileBinding khi xử lý field trong class này
    private val soundPlayer by lazy { GameSoundPlayer(applicationContext) }

    // Đọc một lần khi vào màn để nhãn Ads và cú bấm luôn khớp nhau
    private val isAdOn by lazy { AdsHelper.isRewardOn(this, Constants.RemoteKeys.rewarded_profile) }

    private val itemAdapter by lazy { ProfileItemAdapter(isAdOn, ::onItemClick) }

    private var isWaitingForAd = false

    override fun createViewModel(): Class<EditProfileViewModel> = EditProfileViewModel::class.java

    override fun getViewDataBinding(): ActivityEditProfileBinding = ActivityEditProfileBinding.inflate(layoutInflater)

    override fun initView() {
        volumeControlStream = AudioManager.STREAM_MUSIC
        soundPlayer.isEnabled = sharePrefApp.isGameSoundOn
        if (isAdOn) AdsHelper.loadReward(this, Constants.AdsKey.rewarded_items, Constants.RemoteKeys.rewarded_items)
        binding.rcvArt.adapter = itemAdapter
        // Không nháy ảnh khi một ô đổi trạng thái
        binding.rcvArt.itemAnimator = null
        binding.etName.doAfterTextChanged { viewModel.setName(it?.toString().orEmpty()) }
        binding.etName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) closeKeyboard()
            actionId == EditorInfo.IME_ACTION_DONE
        }
        binding.tvTabAvatar.clickWithBounce { onTabClick(ProfileTab.AVATAR) }
        binding.tvTabBadge.clickWithBounce { onTabClick(ProfileTab.BADGE) }
        binding.btnConfirm.clickWithBounce {
            soundPlayer.play(GameSound.TAP)
            closeKeyboard()
            viewModel.confirm()
        }
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state is EditProfileUiState.Success) render(state)
        }
        collectLifecycleFlow(viewModel.events) { event ->
            when (event) {
                is EditProfileEvent.Unlocked -> soundPlayer.play(GameSound.SKIN_UNLOCK)
                EditProfileEvent.Saved -> finish()
            }
        }
    }

    private fun render(state: EditProfileUiState.Success) = with(binding) {
        ivAvatar.setImageResource(state.avatar.imageRes)
        ivBadge.setImageResource(state.badge.imageRes)
        if (etName.text.toString() != state.name) {
            etName.setText(state.name)
            etName.setSelection(etName.length())
        }
        llName.isActivated = state.hasNameError
        ivNameIcon.setImageResource(if (state.hasNameError) R.drawable.ic_profile_alert else R.drawable.ic_profile_user)
        tvNameError.isInvisible = !state.hasNameError
        tvTabAvatar.isSelected = state.tab == ProfileTab.AVATAR
        tvTabBadge.isSelected = state.tab == ProfileTab.BADGE
        itemAdapter.submitList(state.items)
        renderConfirm(state.canConfirm)
    }

    private fun renderConfirm(canConfirm: Boolean) = with(binding.btnConfirm) {
        isEnabled = canConfirm
        val outline = if (canConfirm) R.color.game_text_outline_action else R.color.game_text_outline_tile
        val shadow = if (canConfirm) R.color.game_text_shadow_action else R.color.game_text_outline_tile
        setStroke(getColor(outline), resources.getDimension(R.dimen.game_action_stroke))
        setShadow(getColor(shadow), resources.getDimension(R.dimen.game_action_shadow))
    }

    private fun onTabClick(tab: ProfileTab) {
        soundPlayer.play(GameSound.TAP)
        closeKeyboard()
        viewModel.openTab(tab)
    }

    // region Mở khóa ảnh đại diện và huy hiệu: sửa logic ở đây

    private fun onItemClick(item: ProfileItem) {
        soundPlayer.play(GameSound.TAP)
        closeKeyboard()
        when {
            item.isUnlocked -> viewModel.select(item.choice)
            isAdOn -> watchAd(item.choice)
            else -> viewModel.unlock(item.choice)
        }
    }

    /** Xem hết quảng cáo thì mở khóa vĩnh viễn và chọn luôn; bỏ dở thì món đó vẫn khóa. */
    private fun watchAd(choice: ProfileChoice) {
        if (isWaitingForAd) return
        isWaitingForAd = true
        viewModel.setPending(choice)
        AdsHelper.showReward(
            activity = this,
            adsKey = Constants.AdsKey.rewarded_items,
            remoteKey = Constants.RemoteKeys.rewarded_items,
            isReloadAfterShow = true,
            onNotEarned = {
                isWaitingForAd = false
                viewModel.setPending(null)
                toast(getString(R.string.profile_not_unlocked))
            }
        ) {
            isWaitingForAd = false
            viewModel.unlock(choice)
        }
    }

    // endregion

    private fun closeKeyboard() {
        binding.etName.hideKeyboard()
        binding.etName.clearFocus()
    }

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
