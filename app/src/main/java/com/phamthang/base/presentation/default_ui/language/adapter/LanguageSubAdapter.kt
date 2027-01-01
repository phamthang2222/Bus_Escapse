package com.phamthang.base.presentation.default_ui.language.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.databinding.ItemLanguageSubBinding
import com.phamthang.base.presentation.default_ui.language.model.LanguageSubModel

/** Các vùng của một ngôn ngữ. LanguageAdapter vẽ lại cả danh sách này sau mỗi lần chọn. */
class LanguageSubAdapter(
    private val regions: List<LanguageSubModel>,
    private val onClick: (LanguageSubModel) -> Unit
) : RecyclerView.Adapter<LanguageSubAdapter.RegionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RegionViewHolder =
        RegionViewHolder(ItemLanguageSubBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RegionViewHolder, position: Int) = holder.bind(regions[position])

    override fun getItemCount(): Int = regions.size

    inner class RegionViewHolder(private val binding: ItemLanguageSubBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(region: LanguageSubModel) = with(binding) {
            ivFlag.setImageResource(region.flag)
            tvLanguage.text = region.languageName
            root.isSelected = region.isCheck
            root.contentDescription = region.languageName
            imgState.renderCheck(region.isCheck)
            root.clickWithBounce { onClick(region) }
        }
    }
}
