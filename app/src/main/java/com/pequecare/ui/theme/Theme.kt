package com.pequecare.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = PediatricTeal,
    onPrimary = Color.White,
    primaryContainer = PediatricTealLight,
    onPrimaryContainer = Color(0xFF0E3D38),
    secondary = RosePrimary,
    onSecondary = Color.White,
    secondaryContainer = RoseContainer,
    onSecondaryContainer = Color(0xFF521821),
    tertiary = PastelLavender,
    onTertiary = Color.White,
    tertiaryContainer = PastelLavenderContainer,
    onTertiaryContainer = Color(0xFF291D54),
    background = SlateLight,
    onBackground = SlateDark,
    surface = SurfaceCard,
    onSurface = SlateDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SlateMedium,
    outline = Color(0xFFC8D7D3),
    outlineVariant = HairlineLight,
    error = Color(0xFFC93B4B),
    onError = Color.White,
    errorContainer = Color(0xFFFDE7EA),
    onErrorContainer = Color(0xFF5E121B)
)

private val DarkColorScheme = darkColorScheme(
    primary = PediatricTealDark,
    onPrimary = Color(0xFF0A332E),
    primaryContainer = Color(0xFF174A44),
    onPrimaryContainer = PediatricTealLight,
    secondary = DarkRosePrimary,
    onSecondary = Color(0xFF4B161F),
    secondaryContainer = Color(0xFF59252D),
    onSecondaryContainer = RoseContainer,
    tertiary = DarkLavender,
    onTertiary = Color(0xFF251A4D),
    tertiaryContainer = Color(0xFF392E69),
    onTertiaryContainer = PastelLavenderContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF3A4D49),
    outlineVariant = HairlineDark,
    error = Color(0xFFF28B95),
    onError = Color(0xFF4F0E16),
    errorContainer = Color(0xFF691E28),
    onErrorContainer = Color(0xFFFDE7EA)
)

@Composable
fun PequeCareTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
