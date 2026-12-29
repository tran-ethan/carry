package dev.tranethan.carry.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.R
import dev.tranethan.carry.ui.theme.CarryTheme

private val tickShape = RoundedCornerShape(7.dp)

@Composable
fun Tick(isPicked: Boolean) {
    val colors = CarryTheme.colors
    Box(
        Modifier.size(26.dp).then(
            if (isPicked) {
                Modifier.background(colors.pick, tickShape)
            } else {
                Modifier.border(2.dp, MaterialTheme.colorScheme.outline, tickShape)
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (isPicked) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = colors.onPick)
        }
    }
}
