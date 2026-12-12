package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FolioLightColorScheme = lightColorScheme(
    primary = EditorialInk,
    onPrimary = MuseumWhite,
    primaryContainer = StudioStone,
    onPrimaryContainer = EditorialInk,
    secondary = TerracottaVermilion,
    onSecondary = MuseumWhite,
    secondaryContainer = TerracottaWash,
    onSecondaryContainer = TerracottaDark,
    tertiary = BotanicalSage,
    onTertiary = MuseumWhite,
    tertiaryContainer = BotanicalSageWash,
    onTertiaryContainer = BotanicalSageDark,
    background = GalleryAlabaster,
    onBackground = EditorialInk,
    surface = MuseumWhite,
    onSurface = EditorialInk,
    surfaceVariant = StudioStoneLow,
    onSurfaceVariant = MutedGraphite,
    surfaceContainerLowest = MuseumWhite,
    surfaceContainerLow = StudioStoneLowest,
    surfaceContainer = StudioStoneLow,
    surfaceContainerHigh = StudioStone,
    surfaceContainerHighest = StudioStoneHigh,
    outline = MutedGraphite,
    outlineVariant = HairlineSand,
    error = ErrorCrimson,
    onError = MuseumWhite,
    errorContainer = ErrorWash,
    onErrorContainer = ErrorCrimson
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FolioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FolioLightColorScheme,
        typography = FolioTypography,
        shapes = FolioShapes,
        content = content
    )
}
