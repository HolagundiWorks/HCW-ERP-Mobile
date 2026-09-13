package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// IBM Carbon Design System Color Schemes (Gray 10 light & Gray 100 dark)
private val CarbonDarkColorScheme = darkColorScheme(
    primary = CarbonBlue60,
    onPrimary = CarbonWhite,
    secondary = CarbonTeal50,
    tertiary = CarbonPurple60,
    background = CarbonGray100,
    surface = CarbonGray90,
    surfaceVariant = CarbonGray80,
    onBackground = CarbonWhite,
    onSurface = CarbonWhite,
    outline = CarbonGray70
)

private val CarbonLightColorScheme = lightColorScheme(
    primary = CarbonBlue60,
    onPrimary = CarbonWhite,
    secondary = CarbonGray80,
    tertiary = CarbonTeal50,
    background = CarbonGray10,
    surface = CarbonWhite,
    surfaceVariant = Color(0xFFEBEBEB),
    onPrimaryContainer = CarbonBlue80,
    onBackground = CarbonGray100,
    onSurface = CarbonGray100,
    outline = CarbonGray20
)

// Carbon Design System Geometry: Square or 2dp sharp borders (no bubbly round corners)
val CarbonShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CarbonDarkColorScheme else CarbonLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = CarbonShapes,
        content = content
    )
}
