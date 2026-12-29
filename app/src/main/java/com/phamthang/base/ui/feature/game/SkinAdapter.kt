package com.phamthang.base.ui.feature.game

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.phamthang.base.R
import com.phamthang.base.base.BaseAdapter
import com.phamthang.base.databinding.ItemSkinBinding
import com.phamthang.base.domain.game.BusSkin
import com.phamthang.base.extention.visibleOrGone

class SkinAdapter(private val onClick: (SkinItem) -> Unit) :
    BaseAdapter<ItemSkinBinding, SkinItem>(ItemSkinBinding::inflate) {

    override fun areItemsTheSame(oldItem: SkinItem, newItem: SkinItem) = oldItem.skin == newItem.skin

    override fun areContentsTheSame(oldItem: SkinItem, newItem: SkinItem) = oldItem == newItem

    override fun onItemClickListener(item: SkinItem) = onClick(item)

    override fun onBindData(binding: ItemSkinBinding, item: SkinItem, position: Int) = with(binding) {
        val name = context.getString(item.skin.nameRes)
        tvName.text = name
        ivSkin.setImageResource(item.skin.imageRes)
        ivSkin.alpha = if (item.isUnlocked) 1f else LOCKED_ALPHA
        root.isSelected = item.isSelected
        root.contentDescription = if (item.isUnlocked) name else context.getString(R.string.game_skin_locked, name)
        ivSelected.visibleOrGone(item.isSelected)
        tvAds.visibleOrGone(!item.isUnlocked)
    }

    private companion object {
        const val LOCKED_ALPHA = 0.55f
    }
}

@get:StringRes
private val BusSkin.nameRes: Int
    get() = when (this) {
        BusSkin.CLASSIC -> R.string.skin_classic
        BusSkin.SURF -> R.string.skin_surf
        BusSkin.ICE_CREAM -> R.string.skin_ice_cream
        BusSkin.FIRE_TRUCK -> R.string.skin_fire_truck
        BusSkin.SUPERCAR -> R.string.skin_supercar
        BusSkin.FORMULA -> R.string.skin_formula
        BusSkin.DRIFT -> R.string.skin_drift
        BusSkin.TANK -> R.string.skin_tank
        BusSkin.ARTILLERY -> R.string.skin_artillery
        BusSkin.ARMORED -> R.string.skin_armored
        BusSkin.CAT -> R.string.skin_cat
        BusSkin.MONSTER -> R.string.skin_monster
    }

@get:DrawableRes
private val BusSkin.imageRes: Int
    get() = when (this) {
        BusSkin.CLASSIC -> R.drawable.img_skin_classic
        BusSkin.SURF -> R.drawable.img_skin_surf
        BusSkin.ICE_CREAM -> R.drawable.img_skin_ice_cream
        BusSkin.FIRE_TRUCK -> R.drawable.img_skin_fire_truck
        BusSkin.SUPERCAR -> R.drawable.img_skin_supercar
        BusSkin.FORMULA -> R.drawable.img_skin_formula
        BusSkin.DRIFT -> R.drawable.img_skin_drift
        BusSkin.TANK -> R.drawable.img_skin_tank
        BusSkin.ARTILLERY -> R.drawable.img_skin_artillery
        BusSkin.ARMORED -> R.drawable.img_skin_armored
        BusSkin.CAT -> R.drawable.img_skin_cat
        BusSkin.MONSTER -> R.drawable.img_skin_monster
    }
