package com.muslimtimekeeper.app.ui.compose.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

enum class SeasonalTheme {
    DEFAULT,
    RAMADAN,
    EID
}

val LocalSeasonalTheme = staticCompositionLocalOf { SeasonalTheme.DEFAULT }

@Immutable
data class MiqatExtendedColors(
    val gold: Color,
    val goldLight: Color,
    val headerDark: Color,
    val headerMid: Color,
    val cardBorder: Color,
    val warmCardBg: Color,
    val pillIndicator: Color,
    val subtleText: Color
)

val LocalMiqatColors = staticCompositionLocalOf {
    MiqatExtendedColors(
        gold = GoldAccent,
        goldLight = GoldLight,
        headerDark = EmeraldHeaderDark,
        headerMid = EmeraldPrimary,
        cardBorder = LightBorderSubtle,
        warmCardBg = WarmCreamCard,
        pillIndicator = EmeraldLightContainer,
        subtleText = LightTextSecondary
    )
}

private val MiqatLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = EmeraldHeaderDark,
    secondary = GoldAccent,
    onSecondary = EmeraldHeaderDark,
    secondaryContainer = GoldLight,
    onSecondaryContainer = EmeraldHeaderDark,
    background = CreamBackground,
    onBackground = LightTextPrimary,
    surface = PureWhiteSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = WarmCreamCard,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderSubtle
)

private val MiqatDarkColorScheme = darkColorScheme(
    primary = NightEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = NightEmeraldPill,
    onPrimaryContainer = GoldLight,
    secondary = GoldAccent,
    onSecondary = NightEmeraldBg,
    secondaryContainer = NightEmeraldElevated,
    onSecondaryContainer = GoldLight,
    background = NightEmeraldBg,
    onBackground = DarkTextPrimary,
    surface = NightEmeraldSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = NightEmeraldElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = NightBorderSubtle
)

private val MiqatRamadanColorScheme = darkColorScheme(
    primary = RamadanGold,
    onPrimary = RamadanBgTop,
    primaryContainer = RamadanCardElevated,
    onPrimaryContainer = RamadanGoldLight,
    secondary = RamadanGoldLight,
    onSecondary = RamadanBgTop,
    secondaryContainer = RamadanCardDark,
    onSecondaryContainer = RamadanGoldLight,
    background = RamadanBgTop,
    onBackground = RamadanTextPrimary,
    surface = RamadanCardDark,
    onSurface = RamadanTextPrimary,
    surfaceVariant = RamadanCardElevated,
    onSurfaceVariant = RamadanTextSecondary,
    outline = RamadanGold.copy(alpha = 0.55f)
)

private val MiqatEidColorScheme = lightColorScheme(
    primary = EidMintPrimary,
    onPrimary = Color.White,
    primaryContainer = EidMintLight,
    onPrimaryContainer = EidTextPrimary,
    secondary = EidCoralPrimary,
    onSecondary = Color.White,
    secondaryContainer = EidCoralLight,
    onSecondaryContainer = EidTextPrimary,
    background = EidCreamBg,
    onBackground = EidTextPrimary,
    surface = EidCardWhite,
    onSurface = EidTextPrimary,
    surfaceVariant = EidCoralLight,
    onSurfaceVariant = EidTextSecondary,
    outline = EidBorderSoft
)

@Composable
fun MiqatTheme(
    darkTheme: Boolean,
    isRtl: Boolean = true,
    seasonalTheme: SeasonalTheme = SeasonalTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val isRamadan = seasonalTheme == SeasonalTheme.RAMADAN
    val isEid = seasonalTheme == SeasonalTheme.EID
    val colorScheme = when {
        isRamadan -> MiqatRamadanColorScheme
        isEid -> MiqatEidColorScheme
        darkTheme -> MiqatDarkColorScheme
        else -> MiqatLightColorScheme
    }
    val extraColors = when {
        isRamadan -> MiqatExtendedColors(
            gold = RamadanGold,
            goldLight = RamadanGoldLight,
            headerDark = RamadanBgTop,
            headerMid = RamadanCardElevated,
            cardBorder = RamadanGold.copy(alpha = 0.52f),
            warmCardBg = RamadanCardElevated,
            pillIndicator = RamadanGold.copy(alpha = 0.24f),
            subtleText = RamadanTextSecondary
        )
        isEid -> MiqatExtendedColors(
            gold = EidCoralPrimary,
            goldLight = EidPeachPastel,
            headerDark = EidMintPrimary,
            headerMid = EidSkyPastel,
            cardBorder = EidBorderSoft,
            warmCardBg = EidCoralLight,
            pillIndicator = EidMintLight,
            subtleText = EidTextSecondary
        )
        darkTheme -> MiqatExtendedColors(
            gold = GoldAccent,
            goldLight = GoldLight,
            headerDark = Color(0xFF04241B),
            headerMid = EmeraldPrimary,
            cardBorder = NightBorderSubtle,
            warmCardBg = NightEmeraldElevated,
            pillIndicator = NightEmeraldPill,
            subtleText = DarkTextSecondary
        )
        else -> MiqatExtendedColors(
            gold = GoldAccent,
            goldLight = GoldLight,
            headerDark = EmeraldHeaderDark,
            headerMid = EmeraldPrimary,
            cardBorder = LightBorderSubtle,
            warmCardBg = WarmCreamCard,
            pillIndicator = EmeraldLightContainer,
            subtleText = LightTextSecondary
        )
    }

    val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides dir,
        LocalMiqatColors provides extraColors,
        LocalSeasonalTheme provides seasonalTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiqatTypography,
            content = content
        )
    }
}
