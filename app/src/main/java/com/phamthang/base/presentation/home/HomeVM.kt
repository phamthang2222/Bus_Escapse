package com.phamthang.base.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phamthang.base.domain.game.GameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class HomeVM @Inject constructor(
    private val gameRepository: GameRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Gọi mỗi lần Home hiện ra, vì người chơi có thể vừa qua màn. */
    fun loadLevel() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Success(gameRepository.getCurrentLevel().getOrDefault(FIRST_LEVEL))
        }
    }

    private companion object {
        const val FIRST_LEVEL = 1
    }
}
