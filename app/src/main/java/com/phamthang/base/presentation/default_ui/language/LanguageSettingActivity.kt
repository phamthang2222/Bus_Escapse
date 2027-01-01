package com.phamthang.base.presentation.default_ui.language

import androidx.core.content.edit
import com.phamthang.base.core.ads.AdsHelper
import com.phamthang.base.core.base.BaseActivity
import com.phamthang.base.core.extension.clickWithBounce
import com.phamthang.base.core.util.Constants
import com.phamthang.base.core.util.SystemUtil
import com.phamthang.base.databinding.ActivityLanguageSettingBinding
import com.phamthang.base.presentation.default_ui.language.adapter.LanguageAdapter
import com.phamthang.base.presentation.default_ui.language.model.LanguageModel
import com.phamthang.base.presentation.default_ui.language.model.LanguageSubModel
import com.phamthang.base.presentation.home.HomeActivity

/** Đổi ngôn ngữ từ Setting. Ngôn ngữ đang dùng nằm đầu danh sách. */
class LanguageSettingActivity : BaseActivity<LanguageViewModel, ActivityLanguageSettingBinding>() {

    /** Ngôn ngữ đang chọn: LanguageModel hoặc LanguageSubModel. */
    private var model: Any? = null

    override fun createViewModel(): Class<LanguageViewModel> = LanguageViewModel::class.java

    override fun getViewDataBinding(): ActivityLanguageSettingBinding =
        ActivityLanguageSettingBinding.inflate(layoutInflater)

    override fun initView() {
        binding.rclLanguage.adapter = LanguageAdapter(
            languages = listWithCurrentFirst(),
            onClickSubLanguage = { model = it },
            onClickDropDown = {},
            onClickSingleLanguage = { model = it }
        )
        binding.ivDone.clickWithBounce { applyLanguage() }
        AdsHelper.loadBannerAds(this, this, binding.bannerContainerView, Constants.AdsKey.banner_setting)
    }

    override fun bindViewModel() {

    }

    override fun onBackPressCustom() {
        finish()
    }

    private fun listWithCurrentFirst(): List<LanguageModel> {
        val languages = DataProject.listLanguage()
        val currentName = SystemUtil.getPreLanguageName(this)
        val current = languages.firstOrNull { language ->
            val region = language.listLanguageSubModel.firstOrNull { it.languageName == currentName }
            when {
                region != null -> {
                    region.isCheck = true
                    language.isExpand = true
                    model = region
                    true
                }

                language.listLanguageSubModel.isEmpty() && language.languageName == currentName -> {
                    language.isCheck = true
                    model = language
                    true
                }

                else -> false
            }
        } ?: return languages
        return listOf(current) + (languages - current)
    }

    private fun applyLanguage() {
        when (val chosen = model) {
            is LanguageSubModel -> SystemUtil.setLanguage(this, chosen.isoLanguage, chosen.languageName)
            is LanguageModel -> SystemUtil.setLanguage(this, chosen.isoLanguage, chosen.languageName)
            // Chưa chọn gì thì chỉ quay lại Setting
            else -> return finish()
        }
        getSharedPreferences("MY_PRE", MODE_PRIVATE).edit { putBoolean("openLanguage", true) }
        SystemUtil.setLocale(this)
        showActivity(HomeActivity::class.java, null)
        finishAffinity()
    }
}
