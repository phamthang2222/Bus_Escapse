package com.phamthang.base.ui.feature.game.dialog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import com.phamthang.base.BuildConfig
import com.phamthang.base.databinding.DialogGameLevelsBinding
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.ui.feature.game.GameUiState
import com.phamthang.base.ui.feature.game.GameViewModel
import com.phamthang.base.ui.feature.game.LevelItem
import com.phamthang.base.ui.feature.game.LevelState
import com.phamthang.base.ui.feature.game.levelItems

/** Danh sách màn. Chạm vào màn đã mở để chơi màn đó. */
class LevelsDialog : GameDialogFragment<DialogGameLevelsBinding>() {

    private val viewModel: GameViewModel by activityViewModels()
    private val adapter = LevelAdapter(::onLevelClick)
    private var pages: List<List<LevelItem>> = emptyList()
    private var page = NO_PAGE

    override fun getViewBinding(inflater: LayoutInflater, container: ViewGroup?): DialogGameLevelsBinding =
        DialogGameLevelsBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.rcvLevel.adapter = adapter
        // Không nháy ô khi đổi trang
        binding.rcvLevel.itemAnimator = null
        collectLifecycleFlow(viewModel.uiState) { state ->
            if (state !is GameUiState.Success) return@collectLifecycleFlow
            pages = levelItems(state.levelCount, state.levelNumber, state.unlockedLevel).chunked(PAGE_SIZE)
            showPage(if (page == NO_PAGE) (state.levelNumber - 1) / PAGE_SIZE else page)
        }
    }

    override fun bindView() = with(binding) {
        ivPrevious.tapWithSound { showPage(page - 1) }
        ivNext.tapWithSound { showPage(page + 1) }
        ivClose.closeOnTap()
    }

    private fun showPage(index: Int) {
        page = index.coerceIn(pages.indices)
        adapter.submitList(pages[page])
        binding.flPages.isVisible = pages.size > 1
        binding.ivPrevious.isInvisible = page == 0
        binding.ivNext.isInvisible = page == pages.lastIndex
    }

    private fun onLevelClick(item: LevelItem) {
        // Bản debug cho nhảy tới màn còn khóa để thử nhanh
        if (item.state == LevelState.LOCKED && !BuildConfig.DEBUG) return
        playTapSound()
        if (item.state != LevelState.CURRENT) viewModel.openLevel(item.number)
        dismissDialog()
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val NO_PAGE = -1
    }
}
