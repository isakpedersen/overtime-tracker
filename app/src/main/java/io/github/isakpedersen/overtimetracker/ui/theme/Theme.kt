package io.github.isakpedersen.overtimetracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentContainer,
    onPrimaryContainer = Accent,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnBackground,
    onSurfaceVariant = Muted,
    // Bottom sheets, dialogs and time input fields.
    surfaceContainerLow = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Outline,
    outline = Outline,
    error = Stop,
)

/** The app is dark only, with a single amber accent, so it ignores system theme and dynamic color. */
@Composable
fun OvertidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = Typography,
        content = content,
    )
}
