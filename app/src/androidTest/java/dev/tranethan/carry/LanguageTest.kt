package dev.tranethan.carry

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class LanguageTest {
    @get:Rule(order = 0)
    val emptyDatabase = EmptyDatabase()

    @get:Rule(order = 1)
    val arabic = AppLanguage("ar-EG")

    @get:Rule(order = 2)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun numbersInTextHaveTheSameDigitsAsTheKeypad() {
        rule.waitUntilAtLeastOneExists(hasText("Patterns"), 10_000)
        rule.onNodeWithText("Patterns").performClick()
        rule.onNodeWithText("31 patterns need more questions", substring = true).assertIsDisplayed()
    }
}

class AppLanguage(private val tag: String) : ExternalResource() {
    override fun before() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        set(LocaleList.forLanguageTags(tag))
    }

    override fun after() = set(LocaleList.getEmptyLocaleList())

    private fun set(languages: LocaleList) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSystemService(LocaleManager::class.java).applicationLocales = languages
    }
}
