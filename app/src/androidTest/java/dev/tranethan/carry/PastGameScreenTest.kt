package dev.tranethan.carry

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tranethan.carry.data.GameMode
import dev.tranethan.carry.data.GameRecord
import dev.tranethan.carry.data.GameState
import dev.tranethan.carry.engine.Attempt
import dev.tranethan.carry.engine.Operation
import dev.tranethan.carry.engine.Problem
import dev.tranethan.carry.history.PastGameScreen
import dev.tranethan.carry.ui.theme.CarryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PastGameScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun everythingCanBeReachedOnASmallScreenWithLargeText() {
        var backs = 0
        val attempts = (1..20).map { Attempt(Problem(1_000 + it, Operation.ADDITION, 50), 500, 1_000L + 100 * it) }
        val game = GameRecord(
            mode = GameMode.QUICK_PLAY,
            startedAt = System.currentTimeMillis(),
            durationMillis = 120_000,
            playedMillis = 120_000,
            score = 20,
            state = GameState.COMPLETE,
        )
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                CarryTheme {
                    Box(Modifier.size(360.dp, 640.dp)) {
                        PastGameScreen(game, attempts, LocalDate.now(), onDelete = {}, onBack = { backs++ })
                    }
                }
            }
        }
        rule.onNodeWithText("Today").assertIsDisplayed()
        rule.onNodeWithContentDescription("Back to history").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, backs)
        rule.onNodeWithText("Delete game").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        rule.onNode(hasText("1001 + 50 = 1051") and hasText("1.1\u00A0s")).performScrollTo().assertIsDisplayed()
    }
}
