package com.phamthang.base.ui.feature.game.dialog

import android.util.TypedValue
import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.base.BaseAdapter
import com.phamthang.base.databinding.ItemGameLevelBinding
import com.phamthang.base.extention.clickWithBounce
import com.phamthang.base.ui.feature.game.LevelItem
import com.phamthang.base.ui.feature.game.LevelState

class LevelAdapter(private val onClick: (LevelItem) -> Unit) :
    BaseAdapter<ItemGameLevelBinding, LevelItem>(ItemGameLevelBinding::inflate) {

    override fun areItemsTheSame(oldItem: LevelItem, newItem: LevelItem) = oldItem.number == newItem.number

    override fun areContentsTheSame(oldItem: LevelItem, newItem: LevelItem) = oldItem == newItem

    override fun onBindData(binding: ItemGameLevelBinding, item: LevelItem, position: Int) = with(binding) {
        val isLocked = item.state == LevelState.LOCKED
        tvLevel.text = item.number.toString()
        tvLevel.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (isLocked) LOCKED_TEXT_SP else OPEN_TEXT_SP)
        llLevel.setBackgroundResource(
            when (item.state) {
                LevelState.CURRENT -> R.drawable.bg_game_red
                LevelState.LOCKED -> R.drawable.bg_game_grey
                LevelState.COMPLETE, LevelState.OPEN -> R.drawable.bg_game_blue
            }
        )
        ivLock.isVisible = isLocked
        ivDone.isVisible = item.state == LevelState.COMPLETE
        root.contentDescription =
            context.getString(if (isLocked) R.string.game_level_locked else R.string.game_level, item.number)
        root.clickWithBounce { onClick(item) }
    }

    private companion object {
        const val OPEN_TEXT_SP = 25f
        const val LOCKED_TEXT_SP = 19f
    }
}
