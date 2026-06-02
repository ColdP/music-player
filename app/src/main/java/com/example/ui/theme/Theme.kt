package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

@Composable
fun MyApplicationTheme(
    accentName: String = "Sleek",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (accentName) {
        "Indigo" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary = IndigoDarkPrimary,
                    secondary = IndigoDarkSecondary,
                    background = IndigoDarkBackground,
                    surface = IndigoDarkBackground
                )
            } else {
                lightColorScheme(
                    primary = IndigoLightPrimary,
                    secondary = IndigoLightSecondary,
                    background = IndigoLightBackground,
                    surface = IndigoLightBackground
                )
            }
        }
        "Sunset" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary = SunsetDarkPrimary,
                    secondary = SunsetDarkSecondary,
                    background = SunsetDarkBackground,
                    surface = SunsetDarkBackground
                )
            } else {
                lightColorScheme(
                    primary = SunsetLightPrimary,
                    secondary = SunsetLightSecondary,
                    background = SunsetLightBackground,
                    surface = SunsetLightBackground
                )
            }
        }
        "Emerald" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary = EmeraldDarkPrimary,
                    secondary = EmeraldDarkSecondary,
                    background = EmeraldDarkBackground,
                    surface = EmeraldDarkBackground
                )
            } else {
                lightColorScheme(
                    primary = EmeraldLightPrimary,
                    secondary = EmeraldLightSecondary,
                    background = EmeraldLightBackground,
                    surface = EmeraldLightBackground
                )
            }
        }
        "Lavender" -> {
            if (darkTheme) {
                darkColorScheme(
                    primary = LavenderDarkPrimary,
                    secondary = LavenderDarkSecondary,
                    background = LavenderDarkBackground,
                    surface = LavenderDarkBackground
                )
            } else {
                lightColorScheme(
                    primary = LavenderLightPrimary,
                    secondary = LavenderLightSecondary,
                    background = LavenderLightBackground,
                    surface = LavenderLightBackground
                )
            }
        }
        "Sleek" -> {
            darkColorScheme(
                primary = SleekPrimary,
                onPrimary = SleekOnPrimary,
                primaryContainer = SleekPrimaryContainer,
                onPrimaryContainer = SleekOnPrimaryContainer,
                secondary = SleekSecondary,
                onSecondary = SleekOnSecondary,
                secondaryContainer = SleekSecondaryContainer,
                onSecondaryContainer = SleekOnSecondaryContainer,
                background = SleekBackground,
                onBackground = SleekOnBackground,
                surface = SleekSurface,
                onSurface = SleekOnSurface,
                surfaceVariant = SleekSurfaceVariant,
                onSurfaceVariant = SleekOnSurfaceVariant,
                outline = SleekOutline
            )
        }
        else -> { // Default Teal Theme
            if (darkTheme) {
                darkColorScheme(
                    primary = TealDarkPrimary,
                    secondary = TealDarkSecondary,
                    background = TealDarkBackground,
                    surface = TealDarkBackground
                )
            } else {
                lightColorScheme(
                    primary = TealLightPrimary,
                    secondary = TealLightSecondary,
                    background = TealLightBackground,
                    surface = TealLightBackground
                )
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
