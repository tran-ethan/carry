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
import dev.tranethan.carry.calibration.CalibrationScreen
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.quickPlayScores
import dev.tranethan.carry.engine.Pattern
import dev.tranethan.carry.game.GameScreen
import dev.tranethan.carry.game.GameViewModel
import dev.tranethan.carry.history.HistoryScreen
import dev.tranethan.carry.home.HomeScreen
import dev.tranethan.carry.patterns.Insights
import dev.tranethan.carry.patterns.PatternDetailScreen
import dev.tranethan.carry.patterns.PatternsScreen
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
        val games by viewModel.endedGames.collectAsState()
        val insights by viewModel.insights.collectAsState()
        Screens(viewModel, games, insights, today)
    }
}

/** @param games newest first. Null until loaded, like [insights]. */
@Composable
private fun Screens(viewModel: GameViewModel, games: List<GameRecord>?, insights: Insights?, today: LocalDate) {
    var tab by rememberSaveable { mutableStateOf(Tab.PLAY) }
    var openPattern by rememberSaveable { mutableStateOf<String?>(null) }
    // Null until the player ticks or unticks something. Until then the slowest three are ticked.
    var pickedIds by rememberSaveable { mutableStateOf<List<String>?>(null) }
    // Null until the player starts or skips. Until then only a new player sees it.
    var showsCalibration by rememberSaveable { mutableStateOf<Boolean?>(null) }

    val quickPlay = {
        showsCalibration = false
        viewModel.startQuickPlay()
    }
    val train = { patterns: List<Pattern> ->
        openPattern = null
        pickedIds = null
        viewModel.startTraining(patterns)
    }

    val game = viewModel.game
    val results = viewModel.results
    val detail = insights?.details?.values?.find { it.score.pattern.id == openPattern }
    when {
        viewModel.isLoading -> Blank()

        game != null -> GameScreen(
            game = game,
            onPause = viewModel::pause,
            onResume = viewModel::resume,
            onLeave = {
                showsCalibration = false
                viewModel.leave()
            },
        )

        results != null -> ResultsScreen(
            results = results,
            onPlayAgain = {
                when (results.mode) {
                    GameMode.QUICK_PLAY -> quickPlay()
                    GameMode.TRAINING -> train(results.trained)
                    GameMode.CALIBRATION -> {
                        tab = Tab.PATTERNS
                        viewModel.leave()
                    }
                }
            },
            onDone = viewModel::leave,
        )

        games == null || insights == null -> Blank()

        showsCalibration ?: games.isEmpty() -> CalibrationScreen(
            questionsLeft = insights.calibrationLeft,
            onStart = {
                showsCalibration = false
                viewModel.startCalibration()
            },
            onSkip = { showsCalibration = false },
        )

        detail != null -> PatternDetailScreen(
            detail = detail,
            onTrain = { train(listOf(detail.score.pattern)) },
            onBack = { openPattern = null },
        )

        else -> {
            BackHandler(enabled = tab != Tab.PLAY) { tab = Tab.PLAY }
            Column(Modifier.fillMaxSize()) {
                val content = Modifier.weight(1f)
                when (tab) {
                    Tab.PLAY -> HomeScreen(
                        best = games.quickPlayScores().maxOrNull(),
                        insights = insights,
                        onQuickPlay = quickPlay,
                        onTrain = train,
                        onChoosePatterns = { tab = Tab.PATTERNS },
                        onCalibrate = { showsCalibration = true },
                        modifier = content,
                    )

                    Tab.PATTERNS -> PatternsScreen(
                        insights = insights,
                        picked = pickedIds.let { ids ->
                            if (ids == null) {
                                insights.slowest.map { it.pattern }
                            } else {
                                insights.report.slow.map { it.pattern }.filter { it.id in ids }
                            }
                        },
                        onPick = { patterns -> pickedIds = ArrayList(patterns.map { it.id }) },
                        onOpen = { openPattern = it.id },
                        onTrain = train,
                        onCalibrate = { showsCalibration = true },
                        modifier = content,
                    )

                    Tab.HISTORY -> HistoryScreen(games, today, content)
                }
                Tabs(tab, onSelect = { tab = it })
            }
        }
    }
}

@Composable
private fun Blank() = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
