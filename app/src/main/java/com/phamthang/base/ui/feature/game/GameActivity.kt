package com.phamthang.base.ui.feature.game

import com.badlogic.gdx.backends.android.AndroidFragmentApplication
import com.phamthang.base.R
import com.phamthang.base.base.BaseActivity
import com.phamthang.base.databinding.ActivityGameBinding
import com.phamthang.base.extention.collectLifecycleFlow
import com.phamthang.base.extention.tap
import com.phamthang.base.extention.visibleOrGone
import com.phamthang.base.domain.game.GameEngine
import com.phamthang.base.domain.game.GameStatus
import com.phamthang.base.domain.game.LoseReason
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameActivity : BaseActivity<GameViewModel, ActivityGameBinding>(), AndroidFragmentApplication.Callbacks {

    override fun createViewModel(): Class<GameViewModel> = GameViewModel::class.java

    override fun getViewDataBinding(): ActivityGameBinding = ActivityGameBinding.inflate(layoutInflater)

    override fun initView() {
        binding.ivRestart.tap { viewModel.restart() }
        binding.tvSpeed.tap { viewModel.toggleSpeed() }
    }

    override fun bindViewModel() {
        collectLifecycleFlow(viewModel.uiState) { state ->
            when (state) {
                GameUiState.Loading -> binding.flResult.visibleOrGone(false)
                GameUiState.Error -> showResult(
                    title = getString(R.string.game_lost_title),
                    message = getString(R.string.game_load_error),
                    button = getString(R.string.game_try_again)
                ) { viewModel.loadCurrentLevel() }
                is GameUiState.Success -> render(state)
            }
        }
    }

    /** libGDX gọi khi sân chơi muốn đóng. */
    override fun exit() = finish()

    private fun render(state: GameUiState.Success) = with(binding) {
        tvLevel.text = getString(R.string.game_level, state.levelNumber)
        tvPassengers.text = getString(R.string.game_passengers_left, state.passengersLeft)
        tvSpeed.text = getString(if (state.isFast) R.string.game_speed_fast else R.string.game_speed_normal)
        llLives.contentDescription = getString(R.string.game_lives_left, state.livesLeft)
        listOf(ivHeart1, ivHeart2, ivHeart3).forEachIndexed { index, heart ->
            heart.setImageResource(if (index < state.livesLeft) R.drawable.ic_game_heart_on else R.drawable.ic_game_heart_off)
        }
        when (val status = state.status) {
            GameStatus.Playing -> flResult.visibleOrGone(false)
            GameStatus.Won -> showWon(state.hasNextLevel)
            is GameStatus.Lost -> showLost(status.reason)
        }
    }

    private fun showWon(hasNextLevel: Boolean) = showResult(
        title = getString(R.string.game_won_title),
        message = getString(if (hasNextLevel) R.string.game_won_message else R.string.game_won_all_message),
        button = getString(if (hasNextLevel) R.string.game_next_level else R.string.game_play_from_start)
    ) { viewModel.nextLevel() }

    private fun showLost(reason: LoseReason) = showResult(
        title = getString(R.string.game_lost_title),
        message = when (reason) {
            LoseReason.TOO_MANY_CRASHES -> getString(R.string.game_lost_crash, GameEngine.MAX_CRASHES)
            LoseReason.DOCKS_STUCK -> getString(R.string.game_lost_stuck)
        },
        button = getString(R.string.game_try_again)
    ) { viewModel.restart() }

    private fun showResult(title: String, message: String, button: String, action: () -> Unit) = with(binding) {
        tvResultTitle.text = title
        tvResultMessage.text = message
        btnResult.text = button
        btnResult.tap { action() }
        flResult.visibleOrGone(true)
    }
}
