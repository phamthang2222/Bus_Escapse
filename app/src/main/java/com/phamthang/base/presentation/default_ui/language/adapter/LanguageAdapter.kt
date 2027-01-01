package com.phamthang.base.presentation.default_ui.language.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.phamthang.base.R
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.databinding.ItemLanguageBinding
import com.phamthang.base.presentation.default_ui.language.model.LanguageModel
import com.phamthang.base.presentation.default_ui.language.model.LanguageSubModel

/** Ngôn ngữ có nhiều vùng thì chạm để mở danh sách vùng; ngôn ngữ chỉ có một vùng thì chạm là chọn luôn. */
class LanguageAdapter(
    private val languages: List<LanguageModel>,
    private val onClickSubLanguage: (LanguageSubModel) -> Unit,
    private val onClickDropDown: () -> Unit,
    private val onClickSingleLanguage: (LanguageModel) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var recyclerView: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        this.recyclerView = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        LanguageViewHolder(ItemLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is LanguageViewHolder) holder.bind(languages[position])
    }

    override fun getItemCount(): Int = languages.size

    inner class LanguageViewHolder(private val binding: ItemLanguageBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(language: LanguageModel) = with(binding) {
            language.image?.let { imgAvatar.setImageResource(it) }
            tvTitle.text = language.languageName
            val hasRegions = language.listLanguageSubModel.isNotEmpty()
            val isExpanded = hasRegions && language.isExpand
            recyclerView.isVisible = isExpanded
            recyclerView.adapter =
                if (isExpanded) LanguageSubAdapter(language.listLanguageSubModel, ::onRegionClick) else null

            val context = root.context
            llHeader.setBackgroundResource(if (isExpanded) R.drawable.bg_language_item_expanded else 0)
            tvTitle.setTextColor(ContextCompat.getColor(context, if (isExpanded) R.color.white else R.color.game_text))
            if (hasRegions) imgState.renderArrow(isExpanded) else imgState.renderCheck(language.isCheck)
            llHeader.contentDescription = language.languageName
            llHeader.clickWithBounce { if (hasRegions) toggle(language) else selectSingle(language) }
        }

        private fun toggle(language: LanguageModel) {
            languages.forEachIndexed { index, other ->
                if (other !== language && other.isExpand) {
                    other.isExpand = false
                    notifyItemChanged(index)
                }
            }
            language.isExpand = !language.isExpand
            notifyItemChanged(languages.indexOf(language))
            onClickDropDown()
        }

        private fun selectSingle(language: LanguageModel) {
            clearSelection()
            language.isCheck = true
            notifyItemChanged(languages.indexOf(language))
            onClickSingleLanguage(language)
        }

        private fun onRegionClick(region: LanguageSubModel) {
            clearSelection()
            region.isCheck = true
            notifyItemChanged(languages.indexOfFirst { region in it.listLanguageSubModel })
            onClickSubLanguage(region)
        }
    }

    /** Hình gốc chỉ xuống; khi đóng thì xoay về phía cuối dòng, tức bên trái với tiếng Ả Rập. */
    private fun ImageView.renderArrow(isExpanded: Boolean) {
        val isRtl = recyclerView?.layoutDirection == View.LAYOUT_DIRECTION_RTL
        setImageResource(R.drawable.ic_language_dropdown)
        setColorFilter(ContextCompat.getColor(context, if (isExpanded) R.color.white else R.color.game_language_arrow))
        rotation = when {
            isExpanded -> 0f
            isRtl -> 90f
            else -> -90f
        }
    }

    private fun clearSelection() {
        languages.forEachIndexed { index, language ->
            val region = language.listLanguageSubModel.firstOrNull { it.isCheck }
            if (region == null && !language.isCheck) return@forEachIndexed
            region?.isCheck = false
            language.isCheck = false
            notifyItemChanged(index)
        }
    }
}

/** Vòng tròn rỗng, hoặc dấu tích cam khi được chọn. */
internal fun ImageView.renderCheck(isChecked: Boolean) {
    clearColorFilter()
    rotation = 0f
    setImageResource(if (isChecked) R.drawable.ic_game_check else R.drawable.ic_language_radio)
}
