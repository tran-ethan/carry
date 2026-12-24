package dev.tranethan.carry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.quickPlayScores
import dev.tranethan.carry.game.GameScreen
import dev.tranethan.carry.game.GameViewModel
import dev.tranethan.carry.history.HistoryScreen
import dev.tranethan.carry.home.HomeScreen
import dev.tranethan.carry.results.ResultsScreen
import dev.tranethan.carry.ui.Tab
import dev.tranethan.carry.ui.Tabs
import dev.tranethan.carry.ui.theme.CarryTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels {
        viewModelFactory {
            initializer { GameViewModel((this[APPLICATION_KEY] as CarryApplication).games) }
        }
    }
    private var today by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CarryTheme { CarryApp(gameViewModel, today) }
        }
    }

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
    }

    override fun onPause() {
        gameViewModel.pause()
        super.onPause()
    }
}

@Composable
private fun CarryApp(viewModel: GameViewModel, today: LocalDate) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        val endedGames by viewModel.endedGames.collectAsState()
        val games = endedGames
        val game = viewModel.game
        val results = viewModel.results
        when {
            viewModel.isLoading || games == null ->
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))

            game != null -> GameScreen(
                game = game,
                onPause = viewModel::pause,
                onResume = viewModel::resume,
                onLeave = viewModel::leave,
            )

            results != null -> ResultsScreen(
                results = results,
                onPlayAgain = viewModel::startQuickPlay,
                onDone = viewModel::leave,
            )

            else -> TabScreen(games, today, onQuickPlay = viewModel::startQuickPlay)
        }
    }
}

@Composable
private fun TabScreen(games: List<GameRecord>, today: LocalDate, onQuickPlay: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.PLAY) }
    BackHandler(enabled = tab != Tab.PLAY) { tab = Tab.PLAY }

    Column(Modifier.fillMaxSize()) {
        val content = Modifier.weight(1f)
        when (tab) {
            Tab.PLAY -> HomeScreen(games.quickPlayScores().maxOrNull(), onQuickPlay, content)
            Tab.HISTORY -> HistoryScreen(games, today, content)
        }
        Tabs(tab, onSelect = { tab = it })
    }
}
