package com.example.assistenteperitomobile.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object AppSpacing {
    val Micro = 4.dp
    val Tight = 8.dp
    val Default = 16.dp
    val Medium = 24.dp
    val Section = 32.dp
    val Macro = 48.dp
}

@Immutable
data class PeritoSemanticColors(
    val success: Color,
    val successSoft: Color,
    val onSuccessSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val onWarningSoft: Color,
    val groupedBg: Color,
    val secondaryGroupedBg: Color,
    val labelTertiary: Color,
    val brandSoft: Color,
    val scannerSurface: Color,
    val scannerControl: Color,
    val scannerAccentGold: Color,
    val scannerSuccess: Color
)

private val LightPeritoSemanticColors = PeritoSemanticColors(
    success = AppleGreen,
    successSoft = AppleGreenSoft,
    onSuccessSoft = AppleGreenOnSoft,
    warning = AppleOrange,
    warningSoft = AppleOrangeSoft,
    onWarningSoft = AppleOrangeOnSoft,
    groupedBg = AppleGroupedBg,
    secondaryGroupedBg = AppleSecondaryGroupedBg,
    labelTertiary = AppleLabelTertiary,
    brandSoft = AppleBlueSoft,
    scannerSurface = Color(0xFF12100F),
    scannerControl = Color(0xFF2A2524),
    scannerAccentGold = Color(0xFFF5D0A9),
    scannerSuccess = Color(0xFF4ADE80)
)

private val DarkPeritoSemanticColors = PeritoSemanticColors(
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF1B4D2E),
    onSuccessSoft = Color(0xFFB4F1C5),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF422A08),
    onWarningSoft = Color(0xFFFDE68A),
    groupedBg = Color(0xFF262220),
    secondaryGroupedBg = Color(0xFF3A3431),
    labelTertiary = Color(0xFFA89C97),
    brandSoft = Color(0xFF5C1523),
    scannerSurface = Color(0xFF12100F),
    scannerControl = Color(0xFF2A2524),
    scannerAccentGold = Color(0xFFF5D0A9),
    scannerSuccess = Color(0xFF4ADE80)
)

val LocalPeritoSemanticColors = staticCompositionLocalOf { LightPeritoSemanticColors }

private val DavezAppleLightColorScheme = lightColorScheme(
    primary = DavezBordeaux,
    onPrimary = AppleWhite,
    primaryContainer = AppleBlueSoft,
    onPrimaryContainer = DavezBordeaux,
    secondary = AppleGreen,
    onSecondary = AppleWhite,
    secondaryContainer = AppleGreenSoft,
    onSecondaryContainer = AppleLabelPrimary,
    tertiary = DavezFotografiaSlate,
    onTertiary = AppleWhite,
    tertiaryContainer = DavezTravertine,
    onTertiaryContainer = AppleLabelPrimary,
    error = AppleRed,
    onError = AppleWhite,
    errorContainer = AppleRedSoft,
    onErrorContainer = AppleRedOnSoft,
    background = DavezAlabaster,
    onBackground = AppleLabelPrimary,
    surface = AppleWhite,
    onSurface = AppleLabelPrimary,
    surfaceVariant = AppleGroupedBg,
    onSurfaceVariant = AppleLabelSecondary,
    surfaceContainerLowest = AppleWhite,
    surfaceContainerLow = DavezAlabaster,
    surfaceContainer = AppleGroupedBg,
    surfaceContainerHigh = DavezTravertine,
    surfaceContainerHighest = AppleSecondaryGroupedBg,
    outline = DavezStoneBorder,
    outlineVariant = AppleSecondaryGroupedBg
)

private val DavezAppleDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE27D8C),
    onPrimary = Color(0xFF2E000A),
    primaryContainer = Color(0xFF5C1523),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF003919),
    secondaryContainer = Color(0xFF1B4D2E),
    onSecondaryContainer = Color(0xFFB4F1C5),
    tertiary = Color(0xFF90B4CE),
    onTertiary = Color(0xFF00344D),
    tertiaryContainer = Color(0xFF24485D),
    onTertiaryContainer = Color(0xFFCBE7FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF12100F),
    onBackground = Color(0xFFEDE0DC),
    surface = Color(0xFF201C1B),
    onSurface = Color(0xFFEDE0DC),
    surfaceVariant = Color(0xFF2B2624),
    onSurfaceVariant = Color(0xFFD5C8C3),
    surfaceContainerLowest = Color(0xFF0E0C0B),
    surfaceContainerLow = Color(0xFF1A1716),
    surfaceContainer = Color(0xFF262220),
    surfaceContainerHigh = Color(0xFF2F2A28),
    surfaceContainerHighest = Color(0xFF3A3431),
    outline = Color(0xFF5A514E),
    outlineVariant = Color(0xFF423B38)
)

@Composable
fun AssistentePeritoMobileTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DavezAppleDarkColorScheme else DavezAppleLightColorScheme
    val semanticColors = if (darkTheme) DarkPeritoSemanticColors else LightPeritoSemanticColors
    CompositionLocalProvider(LocalPeritoSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
