package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoxMeshLightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = SunbeamYellow,
    onPrimaryContainer = InkBlack,
    secondary = VoltLime,
    onSecondary = InkBlack,
    secondaryContainer = VoltLimeSoft,
    onSecondaryContainer = InkBlack,
    tertiary = ElectricSky,
    onTertiary = InkBlack,
    background = PaperCanvas,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SoftCream,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperCanvas,
    surfaceContainerLow = SoftCream,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = MistSurface,
    surfaceContainerHighest = HairlineLight,
    outline = InkBlack,
    outlineVariant = HairlineLight,
    error = SignalCoral,
    onError = PureWhite,
    errorContainer = SignalCoralSoft,
    onErrorContainer = SignalCoral,
)

val VoxMeshShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun VoxMeshTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VoxMeshLightColorScheme,
        typography = VoxMeshTypography,
        shapes = VoxMeshShapes,
        content = content,
    )
}
