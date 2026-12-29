package dev.tranethan.carry.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

enum class Tab(@param:StringRes val label: Int) {
    PLAY(R.string.tab_play),
    CALIBRATE(R.string.tab_calibrate),
    PATTERNS(R.string.tab_patterns),
    HISTORY(R.string.tab_history),
}

@Composable
fun Tabs(tabs: List<Tab>, selected: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider()
        Row(
            Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        .add(WindowInsets(bottom = 8.dp))
                        .union(WindowInsets(bottom = 22.dp)),
                )
                .padding(start = 12.dp, top = 10.dp, end = 12.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selected
                val label = stringResource(tab.label)
                Box(
                    Modifier
                        // Equal tabs would be too narrow for the longest word on a small phone.
                        .weight(label.length + 3f)
                        .clip(CarryShapes.key)
                        .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                        .selectable(isSelected, role = Role.Tab) { onSelect(tab) }
                        .heightIn(min = 48.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LimitFontScale(1.3f) {
                        Text(
                            label,
                            style = if (isSelected) CarryType.bodyStrong else CarryType.body,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
