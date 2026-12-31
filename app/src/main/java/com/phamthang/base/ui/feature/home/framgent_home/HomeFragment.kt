package com.phamthang.base.ui.feature.home.framgent_home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.fragment.app.activityViewModels
import com.phamthang.base.R
import com.phamthang.base.base.BaseFragment
import com.phamthang.base.base.CommonVM
import com.phamthang.base.databinding.FragmentHomeBinding
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.tap
import com.phamthang.base.ui.default_ui.setting.SettingActivity
import com.phamthang.base.ui.feature.game.GameActivity
import com.phamthang.base.ui.feature.home.HomeUiState
import com.phamthang.base.ui.feature.home.HomeVM

class HomeFragment : BaseFragment<CommonVM, FragmentHomeBinding>() {

    // Lấy ViewModel từ HomeActivity vì fragment này không có @AndroidEntryPoint
    private val homeViewModel: HomeVM by activityViewModels()

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java

    override fun getViewDataBinging(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentHomeBinding = FragmentHomeBinding.inflate(inflater, container, false)

    override fun initView() {
        binding.btnPlay.tap { showActivity(GameActivity::class.java, null) }
        binding.ivSettings.tap { showActivity(SettingActivity::class.java, null) }
    }

    override fun bindViewModel() {
        collectLifecycleFlow(homeViewModel.uiState) { state ->
            binding.tvLevel.isInvisible = state !is HomeUiState.Success
            if (state is HomeUiState.Success) binding.tvLevel.text = getString(R.string.game_level, state.levelNumber)
        }
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.loadLevel()
    }
}
