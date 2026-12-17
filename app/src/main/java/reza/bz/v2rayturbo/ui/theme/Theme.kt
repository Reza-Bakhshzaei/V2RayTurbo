package reza.bz.v2rayturbo.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import reza.bz.v2rayturbo.ui.theme.V2RayShapes

private val V2RayDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,

    primaryContainer = Color(0xFF142B78),
    onPrimaryContainer = NeonCyan,

    secondary = NeonCyan,
    onSecondary = BackgroundDark,

    secondaryContainer = Color(0xFF123C59),
    onSecondaryContainer = NeonCyan,

    tertiary = NeonPink,
    onTertiary = Color.White,

    background = BackgroundDark,
    onBackground = TextPrimary,

    surface = SurfaceDark,
    onSurface = TextPrimary,

    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,

    outline = BorderDark,
    outlineVariant = Color(0xFF303B69),

    error = ErrorRed,
    onError = Color.White
)

@Composable
fun V2RayTurboTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode){
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowInsetsControllerCompat(
                window, view
            ).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(
        colorScheme = V2RayDarkColorScheme,
        typography = V2RayTypography,
        shapes = V2RayShapes,
        content = content
    )
}