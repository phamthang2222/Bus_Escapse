package com.phamthang.base.presentation.skin

import androidx.core.view.isVisible
import com.phamthang.base.R
import com.phamthang.base.core.base.BaseAdapter
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.databinding.ItemMapSkinBinding

/** [isAdOn] tắt thì map còn khóa mở được ngay, nên không gắn nhãn Ads. */
class MapSkinAdapter(private val isAdOn: Boolean, private val onClick: (MapSkinItem) -> Unit) :
    BaseAdapter<ItemMapSkinBinding, MapSkinItem>(ItemMapSkinBinding::inflate) {

    override fun areItemsTheSame(oldItem: MapSkinItem, newItem: MapSkinItem) = oldItem.map == newItem.map

    override fun areContentsTheSame(oldItem: MapSkinItem, newItem: MapSkinItem) = oldItem == newItem

    override fun onBindData(binding: ItemMapSkinBinding, item: MapSkinItem, position: Int) = with(binding) {
        val name = context.getString(item.map.nameRes)
        tvName.text = name
        ivMap.setImageResource(item.map.imageRes)
        flMap.isSelected = item.isPreviewed
        ivUsed.isVisible = item.isSelected
        ivAds.isVisible = !item.isUnlocked && isAdOn
        root.contentDescription = if (item.isUnlocked || !isAdOn) name else context.getString(R.string.game_skin_locked, name)
        root.clickWithBounce { onClick(item) }
    }
}
