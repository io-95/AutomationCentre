package io.github.io95.automationcentre.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.AppDesign

/** The eight colour roles of the styleguide in the wiki. */
private class Palette(
    val background: Color,
    val text: Color,
    val textSecondary: Color,
    val taupe: Color,
    val taupeOutline: Color,
    val surface: Color,
    val accent: Color,
    val onAccent: Color,
)

private val LightColors = Palette(
    background = Color(0xFFFAF7F4),
    text = Color(0xFF2B2420),
    textSecondary = Color(0xFF5C5049),
    taupe = Color(0xFFE3DAD2),
    taupeOutline = Color(0xFF8B7D72),
    surface = Color(0xFFEFE8E2),
    accent = Color(0xFFA4532A),
    onAccent = Color(0xFFFFFFFF),
).applyTo(lightColorScheme())

private val DarkColors = Palette(
    background = Color(0xFF1B1816),
    text = Color(0xFFEDE6E0),
    textSecondary = Color(0xFFC9BCB1),
    taupe = Color(0xFF483F39),
    taupeOutline = Color(0xFF9C8E83),
    surface = Color(0xFF2E2825),
    accent = Color(0xFFF2A877),
    onAccent = Color(0xFF3A1A08),
).applyTo(darkColorScheme())

/** Mapped so that Material components pick the right colour by default. */
private fun Palette.applyTo(base: ColorScheme) = base.copy(
    background = background,
    onBackground = text,
    surface = background,
    onSurface = text,
    onSurfaceVariant = textSecondary,
    outline = taupeOutline,
    // Cards, app bar
    surfaceVariant = taupe,
    surfaceContainerHighest = taupe,
    outlineVariant = taupe,
    secondaryContainer = taupe,
    onSecondaryContainer = text,
    // Dialogs, status card
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    // Buttons, switches, FAB, section titles
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = accent,
    onPrimaryContainer = onAccent,
    secondary = accent,
    onSecondary = onAccent,
    tertiary = accent,
    onTertiary = onAccent,
)

/** Type scale, dialog, FAB and button shapes of the styleguide are the Material defaults, only cards differ. */
private val AppShapes = Shapes(medium = RoundedCornerShape(16.dp))

@Composable
fun AppDesign.isDark(): Boolean = when (this) {
    AppDesign.SYSTEM -> isSystemInDarkTheme()
    AppDesign.LIGHT -> false
    AppDesign.DARK -> true
}

@Composable
fun AppTheme(design: AppDesign = AppDesign.SYSTEM, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (design.isDark()) DarkColors else LightColors,
        shapes = AppShapes,
        content = content,
    )
}

/** App bar and list items fade to new colors on their own, which looks patchy next to the rest when the design changes. */
@Composable
fun SwitchColorsAtOnce(content: @Composable () -> Unit) = key(MaterialTheme.colorScheme) { content() }
