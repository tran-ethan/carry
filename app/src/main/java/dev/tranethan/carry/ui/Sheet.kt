package dev.tranethan.carry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.ui.theme.CarryShapes

/** The top and the sheet scroll as one page. The buttons stay in reach at the bottom. */
@Composable
fun SheetPage(
    topMargin: Dp,
    bottomMargin: Dp,
    top: @Composable ColumnScope.() -> Unit,
    sheet: @Composable ColumnScope.() -> Unit,
    buttons: (@Composable () -> Unit)? = null,
) {
    val insets = WindowInsets.safeDrawing
    val bottom = insets.only(WindowInsetsSides.Bottom)
        .add(WindowInsets(bottom = 8.dp))
        .union(WindowInsets(bottom = bottomMargin))
    val ground = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    Column(
        Modifier
            .fillMaxSize()
            .background(surface)
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)),
    ) {
        // Outside the scrolling page, which would otherwise slide under the clock.
        Spacer(Modifier.fillMaxWidth().background(ground).windowInsetsTopHeight(insets))
        Column(
            Modifier
                .weight(1f)
                .consumeWindowInsets(insets.only(WindowInsetsSides.Top))
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(ground)
                    .windowInsetsPadding(
                        insets.only(WindowInsetsSides.Top)
                            .add(WindowInsets(top = 8.dp))
                            .union(WindowInsets(top = topMargin)),
                    ),
                content = top,
            )
            Column(
                Modifier.fillMaxWidth().background(ground).background(surface, CarryShapes.sheet).padding(20.dp),
                content = sheet,
            )
            if (buttons == null) Spacer(Modifier.windowInsetsPadding(bottom))
        }
        if (buttons != null) {
            Column(
                Modifier.windowInsetsPadding(bottom).padding(start = 20.dp, top = 8.dp, end = 20.dp),
            ) { buttons() }
        }
    }
}
