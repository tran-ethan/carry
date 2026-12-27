package dev.tranethan.carry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.theme.CarryType

/** @param button stays in reach at the bottom, above the keyboard. */
@Composable
fun FormPage(
    title: String,
    onBack: () -> Unit,
    action: @Composable () -> Unit = {},
    button: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val insets = WindowInsets.safeDrawing
    val bottom = insets.only(WindowInsetsSides.Bottom)
        .add(WindowInsets(bottom = 8.dp))
        .union(WindowInsets(bottom = 28.dp))
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top).union(WindowInsets(top = 40.dp))),
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onBack, Modifier.size(48.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.weight(1f))
                action()
            }
            Text(
                title,
                Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 16.dp).semantics { heading() },
                style = CarryType.title,
            )
            content()
            if (button == null) Spacer(Modifier.windowInsetsPadding(bottom))
        }
        if (button != null) {
            Box(Modifier.windowInsetsPadding(bottom).padding(start = 20.dp, top = 8.dp, end = 20.dp)) { button() }
        }
    }
}
