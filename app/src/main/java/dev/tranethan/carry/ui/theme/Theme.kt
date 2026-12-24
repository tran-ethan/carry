package dev.tranethan.carry.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LocalCarryColors = staticCompositionLocalOf { LightCarryColors }

object CarryTheme {
    val colors: CarryColors
        @Composable @ReadOnlyComposable get() = LocalCarryColors.current
}

object CarryShapes {
    val rod = RoundedCornerShape(3.dp)
    val key = RoundedCornerShape(12.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

@Composable
fun CarryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalCarryColors provides if (darkTheme) DarkCarryColors else LightCarryColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = CarryTypography,
            content = content,
        )
    }
}
