package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightNaturalColorScheme = lightColorScheme(
    primary = BotanicalGreen,
    onPrimary = Color.White,
    primaryContainer = BotanicalGreenTint,
    onPrimaryContainer = BotanicalGreen,
    secondary = MutedStone,
    onSecondary = Color.White,
    secondaryContainer = SubtleSurface,
    onSecondaryContainer = CharcoalInk,
    tertiary = StatusWarning,
    onTertiary = Color.White,
    background = WarmOffWhite,
    onBackground = CharcoalInk,
    surface = PurePaperWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = MutedStone,
    outline = StoneBorder,
    outlineVariant = StoneBorder,
    error = StatusDanger,
    onError = Color.White,
    errorContainer = StatusDangerBg,
    onErrorContainer = StatusDanger
)

val MyExamShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun MyExamStudentTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightNaturalColorScheme,
        typography = MyExamTypography,
        shapes = MyExamShapes,
        content = content
    )
}
