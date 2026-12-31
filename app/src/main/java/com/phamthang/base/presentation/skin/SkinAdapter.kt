package com.phamthang.base.presentation.skin

import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseAdapter
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.databinding.ItemBusSkinBinding

/** [isAdOn] tắt thì skin còn khóa mở được ngay, nên không gắn nhãn Ads. */
class SkinAdapter(private val isAdOn: Boolean, private val onClick: (SkinItem) -> Unit) :
    BaseAdapter<ItemBusSkinBinding, SkinItem>(ItemBusSkinBinding::inflate) {

    override fun areItemsTheSame(oldItem: SkinItem, newItem: SkinItem) = oldItem.skin == newItem.skin

    override fun areContentsTheSame(oldItem: SkinItem, newItem: SkinItem) = oldItem == newItem

    override fun onBindData(binding: ItemBusSkinBinding, item: SkinItem, position: Int) = with(binding) {
        val name = context.getString(item.skin.nameRes)
        tvName.text = name
        ivSkin.setImageResource(item.skin.imageRes)
        ivSkin.isSelected = item.isPreviewed
        ivUsed.isVisible = item.isSelected
        ivAds.isVisible = !item.isUnlocked && isAdOn
        root.contentDescription = if (item.isUnlocked || !isAdOn) name else context.getString(R.string.game_skin_locked, name)
        root.clickWithBounce { onClick(item) }
    }
}
