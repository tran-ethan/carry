package dev.tranethan.carry.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.tranethan.carry.ui.theme.CarryShapes
import dev.tranethan.carry.ui.theme.CarryType

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick, modifier.heightIn(min = 56.dp), shape = CarryShapes.key) {
        Text(text, textAlign = TextAlign.Center, style = CarryType.button)
    }
}

@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), shape = CarryShapes.key) {
        Text(text, textAlign = TextAlign.Center, style = CarryType.bodyStrong.copy(textDecoration = TextDecoration.Underline))
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick,
        modifier.heightIn(min = 56.dp),
        shape = CarryShapes.key,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Text(text, textAlign = TextAlign.Center, style = CarryType.button)
    }
}
