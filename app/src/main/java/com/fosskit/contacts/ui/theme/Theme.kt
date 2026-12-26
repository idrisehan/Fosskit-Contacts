package com.fosskit.contacts.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.fosskit.contacts.data.AccentPalette
import com.fosskit.contacts.data.AppThemeMode

@Composable
fun FosskitContactsTheme(
    themeMode: AppThemeMode = AppThemeMode.OLED,
    accentPalette: AccentPalette = AccentPalette.MONOCHROME,
    content: @Composable () -> Unit
) {
    val isDark = themeMode != AppThemeMode.LIGHT
    val rawAccent = Color(accentPalette.hex)

    val primaryColor = when {
        accentPalette == AccentPalette.MONOCHROME && !isDark -> Color(0xFF111111)
        accentPalette == AccentPalette.MONOCHROME && isDark -> Color(0xFFFFFFFF)
        else -> rawAccent
    }

    val onPrimaryColor = when {
        accentPalette == AccentPalette.MONOCHROME && isDark -> Color(0xFF000000)
        accentPalette == AccentPalette.AMBER -> Color(0xFF000000)
        else -> Color(0xFFFFFFFF)
    }

    val colorScheme = when (themeMode) {
        AppThemeMode.OLED -> {
            val bg = Color(0xFF000000)
            val surfaceContainer = Color(0xFF101010)
            val containerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFF242424)
            } else {
                lerp(bg, primaryColor, 0.22f)
            }
            val onContainerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFFFFFFFF)
            } else {
                primaryColor
            }

            darkColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = containerTint,
                onPrimaryContainer = onContainerTint,
                secondary = primaryColor,
                onSecondary = onPrimaryColor,
                secondaryContainer = containerTint,
                onSecondaryContainer = onContainerTint,
                tertiary = primaryColor,
                onTertiary = onPrimaryColor,
                tertiaryContainer = containerTint,
                onTertiaryContainer = onContainerTint,
                background = bg,
                onBackground = Color(0xFFFFFFFF),
                surface = bg,
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFF161616),
                onSurfaceVariant = Color(0xFFA1A1AA),
                surfaceContainerLowest = bg,
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = Color(0xFF181818),
                surfaceContainerHighest = Color(0xFF222222),
                outline = Color(0xFF2E2E2E),
                outlineVariant = Color(0xFF1E1E1E),
                error = Color(0xFFEF4444),
                onError = Color(0xFFFFFFFF)
            )
        }

        AppThemeMode.DARK -> {
            val bg = Color(0xFF1E1E1E)
            val containerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFF333333)
            } else {
                lerp(bg, primaryColor, 0.24f)
            }
            val onContainerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFFFFFFFF)
            } else {
                primaryColor
            }

            darkColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = containerTint,
                onPrimaryContainer = onContainerTint,
                secondary = primaryColor,
                onSecondary = onPrimaryColor,
                secondaryContainer = containerTint,
                onSecondaryContainer = onContainerTint,
                tertiary = primaryColor,
                onTertiary = onPrimaryColor,
                tertiaryContainer = containerTint,
                onTertiaryContainer = onContainerTint,
                background = bg,
                onBackground = Color(0xFFF4F4F5),
                surface = bg,
                onSurface = Color(0xFFF4F4F5),
                surfaceVariant = Color(0xFF2A2A2A),
                onSurfaceVariant = Color(0xFFA1A1AA),
                surfaceContainerLowest = Color(0xFF181818),
                surfaceContainerLow = Color(0xFF222222),
                surfaceContainer = Color(0xFF262626),
                surfaceContainerHigh = Color(0xFF2E2E2E),
                surfaceContainerHighest = Color(0xFF363636),
                outline = Color(0xFF404040),
                outlineVariant = Color(0xFF303030),
                error = Color(0xFFEF4444),
                onError = Color(0xFFFFFFFF)
            )
        }

        AppThemeMode.LIGHT -> {
            val bg = Color(0xFFFFFFFF)
            val containerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFFE5E7EB)
            } else {
                lerp(bg, primaryColor, 0.14f)
            }
            val onContainerTint = if (accentPalette == AccentPalette.MONOCHROME) {
                Color(0xFF111111)
            } else {
                primaryColor
            }

            lightColorScheme(
                primary = primaryColor,
                onPrimary = onPrimaryColor,
                primaryContainer = containerTint,
                onPrimaryContainer = onContainerTint,
                secondary = primaryColor,
                onSecondary = onPrimaryColor,
                secondaryContainer = containerTint,
                onSecondaryContainer = onContainerTint,
                tertiary = primaryColor,
                onTertiary = onPrimaryColor,
                tertiaryContainer = containerTint,
                onTertiaryContainer = onContainerTint,
                background = bg,
                onBackground = Color(0xFF111111),
                surface = bg,
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFF3F4F6),
                onSurfaceVariant = Color(0xFF52525B),
                surfaceContainerLowest = bg,
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainer = Color(0xFFF4F4F5),
                surfaceContainerHigh = Color(0xFFEAEAEA),
                surfaceContainerHighest = Color(0xFFE0E0E0),
                outline = Color(0xFFD4D4D8),
                outlineVariant = Color(0xFFE4E4E7),
                error = Color(0xFFDC2626),
                onError = Color(0xFFFFFFFF)
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}