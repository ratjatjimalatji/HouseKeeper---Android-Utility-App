package de.yanneckreiss.mlkittutorial.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * HouseKeeper theme: Amber Daylight.
 *
 * Light only, and dynamic (wallpaper) colour is intentionally off so the brand stays consistent.
 * Dark mode will be designed in the prototype first (progress.md 0.17).
 *
 * Provides both the Material theme (for existing screens) and the HouseKeeper tokens via
 * [HkTheme].
 */
@Composable
fun HouseKeeperTheme(content: @Composable () -> Unit) {
    val colors = AmberDaylight
    val type = AmberDaylightType

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colors.bg.toArgb()
            window.navigationBarColor = colors.surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(
        LocalHkColors provides colors,
        LocalHkType provides type,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = type.toMaterialTypography(),
            shapes = HkShapes,
            content = content,
        )
    }
}

/** Access to the HouseKeeper tokens inside [HouseKeeperTheme], e.g. `HkTheme.colors.primaryText`. */
object HkTheme {
    val colors: HkColors
        @Composable @ReadOnlyComposable
        get() = LocalHkColors.current

    val type: HkType
        @Composable @ReadOnlyComposable
        get() = LocalHkType.current

    val spacing get() = HkSpacing
    val radius get() = HkRadius
    val elevation get() = HkElevation
    val motion get() = HkMotion
}
