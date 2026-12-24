package dev.tranethan.carry.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryTheme
import dev.tranethan.carry.ui.theme.CarryType

/** @param best null before the first complete game. */
@Composable
fun HomeScreen(best: Int?, onQuickPlay: () -> Unit, modifier: Modifier = Modifier) {
    val insets = WindowInsets.safeDrawing
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier
                .weight(1f)
                .windowInsetsPadding(
                    insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        .union(WindowInsets(top = 40.dp)),
                )
                .padding(horizontal = 20.dp),
        ) {
            Text(
                stringResource(R.string.app_name),
                Modifier.padding(vertical = 8.dp),
                style = CarryType.title.copy(fontSize = 24.sp, lineHeight = 32.sp),
            )
            Text(
                stringResource(R.string.home_title),
                Modifier.padding(top = 20.dp).semantics { heading() },
                style = CarryType.headline,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CarryShapes.sheet)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(role = Role.Button, onClick = onQuickPlay)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal))
                .heightIn(min = 112.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.quick_play), style = CarryType.heading)
                Text(
                    stringResource(R.string.quick_play_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = CarryType.small,
                )
            }
            if (best == null) {
                Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.best),
                        Modifier.alignByBaseline(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = CarryType.small,
                    )
                    Text(
                        best.toString(),
                        Modifier.alignByBaseline(),
                        style = CarryType.heading.copy(fontSize = 24.sp, lineHeight = 32.sp),
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun HomeScreenPreview() {
    CarryTheme { HomeScreen(best = 46, onQuickPlay = {}) }
}
