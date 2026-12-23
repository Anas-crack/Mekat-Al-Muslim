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

@Composable
fun MiqatTheme(
    darkTheme: Boolean,
    isRtl: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MiqatDarkColorScheme else MiqatLightColorScheme
    val extraColors = if (darkTheme) {
        MiqatExtendedColors(
            gold = GoldAccent,
            goldLight = GoldLight,
            headerDark = Color(0xFF04241B),
            headerMid = EmeraldPrimary,
            cardBorder = NightBorderSubtle,
            warmCardBg = NightEmeraldElevated,
            pillIndicator = NightEmeraldPill,
            subtleText = DarkTextSecondary
        )
    } else {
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

    val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalLayoutDirection provides dir,
        LocalMiqatColors provides extraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiqatTypography,
            content = content
        )
    }
}
