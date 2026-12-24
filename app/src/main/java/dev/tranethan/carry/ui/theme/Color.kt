package dev.tranethan.carry.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class CarryColors(
    val pace: Color,
    val slow: Color,
    val slowText: Color,
    val gain: Color,
    val pick: Color,
    val onPick: Color,
)

private class Neutrals(
    val ground: Color,
    val surface: Color,
    val surfaceSunk: Color,
    val ink: Color,
    val inkMuted: Color,
    val line: Color,
    val hairline: Color,
    val onAction: Color,
)

private val LightNeutrals = Neutrals(
    ground = Color(0xFFF7F8F9),
    surface = Color(0xFFFFFFFF),
    surfaceSunk = Color(0xFFE9EBEE),
    ink = Color(0xFF1D2126),
    inkMuted = Color(0xFF5A626C),
    line = Color(0xFF7E8792),
    hairline = Color(0xFFE1E4E8),
    onAction = Color(0xFFFFFFFF),
)

private val DarkNeutrals = Neutrals(
    ground = Color(0xFF15171A),
    surface = Color(0xFF1F2226),
    surfaceSunk = Color(0xFF2B2F35),
    ink = Color(0xFFECEEF0),
    inkMuted = Color(0xFFA9B0B9),
    line = Color(0xFF7F8893),
    hairline = Color(0xFF31363C),
    onAction = Color(0xFF15171A),
)

internal val LightCarryColors = CarryColors(
    pace = Color(0xFFC5CBD2),
    slow = Color(0xFF4A6FA5),
    slowText = Color(0xFF3F6296),
    gain = LightNeutrals.ink,
    pick = LightNeutrals.ink,
    onPick = LightNeutrals.onAction,
)

internal val DarkCarryColors = CarryColors(
    pace = Color(0xFF565E68),
    slow = Color(0xFF8FB0DE),
    slowText = Color(0xFF8FB0DE),
    gain = DarkNeutrals.ink,
    pick = DarkNeutrals.ink,
    onPick = DarkNeutrals.onAction,
)

// Every accent role is set, or Material fills the gaps with purple and red.
private fun ColorScheme.with(neutrals: Neutrals) = copy(
    primary = neutrals.ink,
    onPrimary = neutrals.onAction,
    primaryContainer = neutrals.surfaceSunk,
    onPrimaryContainer = neutrals.ink,
    inversePrimary = neutrals.surfaceSunk,
    secondary = neutrals.ink,
    onSecondary = neutrals.onAction,
    secondaryContainer = neutrals.surfaceSunk,
    onSecondaryContainer = neutrals.ink,
    tertiary = neutrals.ink,
    onTertiary = neutrals.onAction,
    tertiaryContainer = neutrals.surfaceSunk,
    onTertiaryContainer = neutrals.ink,
    background = neutrals.ground,
    onBackground = neutrals.ink,
    surface = neutrals.surface,
    onSurface = neutrals.ink,
    surfaceVariant = neutrals.surfaceSunk,
    onSurfaceVariant = neutrals.inkMuted,
    surfaceTint = neutrals.surface,
    inverseSurface = neutrals.ink,
    inverseOnSurface = neutrals.ground,
    error = neutrals.ink,
    onError = neutrals.onAction,
    errorContainer = neutrals.surfaceSunk,
    onErrorContainer = neutrals.ink,
    outline = neutrals.line,
    outlineVariant = neutrals.hairline,
    surfaceBright = neutrals.surface,
    surfaceDim = neutrals.surfaceSunk,
    surfaceContainerLowest = neutrals.surface,
    surfaceContainerLow = neutrals.surface,
    surfaceContainer = neutrals.surface,
    surfaceContainerHigh = neutrals.surface,
    surfaceContainerHighest = neutrals.surfaceSunk,
)

internal val LightColorScheme = lightColorScheme().with(LightNeutrals)
internal val DarkColorScheme = darkColorScheme().with(DarkNeutrals)
