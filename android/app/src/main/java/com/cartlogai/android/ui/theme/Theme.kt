package com.cartlogai.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ─── Colors matching the web app's dark theme ───────────
val VioletPrimary = Color(0xFF8B5CF6)
val VioletDark = Color(0xFF6D28D9)
val FuchsiaAccent = Color(0xFFEC4899)
val SkyAccent = Color(0xFF0EA5E9)
val EmeraldSuccess = Color(0xFF10B981)
val RoseError = Color(0xFFF43F5E)

val SurfaceDark = Color(0xFF090B14)
val SurfaceCard = Color(0xFF0F1120)
val SurfaceCardLight = Color(0xFF161830)
val TextPrimary = Color(0xFFE8E8EE)
val TextSecondary = Color(0xFFA0A0B0)
val TextTertiary = Color(0xFF606070)
val BorderColor = Color(0xFF1A1C30)

private val DarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    secondary = FuchsiaAccent,
    tertiary = SkyAccent,
    background = SurfaceDark,
    surface = SurfaceCard,
    surfaceVariant = SurfaceCardLight,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = RoseError,
    onError = Color.White,
    outline = BorderColor
)

@Composable
fun CartlogAITheme(content: @Composable () -> Unit) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            headlineLarge = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            ),
            titleLarge = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp
            ),
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(
                color = TextPrimary
            ),
            bodyMedium = MaterialTheme.typography.bodyMedium.copy(
                color = TextSecondary
            ),
            labelSmall = MaterialTheme.typography.labelSmall.copy(
                color = TextTertiary,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium
            )
        ),
        content = content
    )
}
