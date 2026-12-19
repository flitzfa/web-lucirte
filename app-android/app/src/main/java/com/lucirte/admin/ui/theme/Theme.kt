package com.lucirte.admin.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme =
    darkColorScheme(
        primary = RosewoodPrimary,
        secondary = ChampagneAccent,
        tertiary = RosewoodDark,
        background = InkEspresso,
        surface = Color(0xFF261D21),
        onPrimary = Color.White,
        onSecondary = InkEspresso,
        onTertiary = Color.White,
        onBackground = PorcelainBackground,
        onSurface = PorcelainBackground,
        surfaceVariant = Color(0xFF33262B),
        onSurfaceVariant = PetalSurfaceVariant,
        outline = SoftInkPlum
    )

private val LightColorScheme =
    lightColorScheme(
        primary = RosewoodPrimary,
        secondary = ChampagneAccent,
        tertiary = RosewoodDark,
        background = PorcelainBackground,
        surface = Color.White,
        onPrimary = Color.White,
        onSecondary = InkEspresso,
        onTertiary = Color.White,
        onBackground = InkEspresso,
        onSurface = InkEspresso,
        surfaceVariant = PetalSurfaceVariant,
        onSurfaceVariant = SoftInkPlum,
        outline = LineDivider
    )

@Composable
fun LucirteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Colores dinámicos apagados: la identidad rosewood / champagne / porcelana de Lucirte siempre se ve.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
