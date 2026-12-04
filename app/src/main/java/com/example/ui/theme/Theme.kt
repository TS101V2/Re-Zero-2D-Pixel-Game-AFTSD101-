package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ReZeroColorScheme = darkColorScheme(
    primary = ParchmentGold,
    onPrimary = DeepObsidian,
    primaryContainer = RoyalCard,
    onPrimaryContainer = EmiliaSilver,
    secondary = SatellaViolet,
    onSecondary = Color.White,
    secondaryContainer = WitchMiasma,
    onSecondaryContainer = EmiliaSilver,
    tertiary = EmiliaIce,
    onTertiary = DeepObsidian,
    background = DeepObsidian,
    onBackground = EmiliaSilver,
    surface = RoyalSlate,
    onSurface = EmiliaSilver,
    surfaceVariant = RoyalCard,
    onSurfaceVariant = MutedLilac,
    outline = RoyalBorder,
    error = CrimsonBlood,
    onError = Color.White
)

private val ReZeroShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp)
)

@Composable
fun ReZeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReZeroColorScheme,
        typography = ReZeroTypography,
        shapes = ReZeroShapes,
        content = content
    )
}
