package dev.tranethan.carry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import dev.tranethan.carry.game.GameScreen
import dev.tranethan.carry.game.GameViewModel
import dev.tranethan.carry.home.HomeScreen
import dev.tranethan.carry.ui.theme.CarryTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CarryTheme { CarryApp(gameViewModel) }
        }
    }

    override fun onPause() {
        gameViewModel.pause()
        super.onPause()
    }
}

@Composable
private fun CarryApp(viewModel: GameViewModel) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        val game = viewModel.game
        if (game == null) {
            HomeScreen(onQuickPlay = viewModel::startQuickPlay)
        } else {
            GameScreen(
                game = game,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onPlayAgain = viewModel::startQuickPlay,
                onLeave = viewModel::leave,
            )
        }
    }
}
