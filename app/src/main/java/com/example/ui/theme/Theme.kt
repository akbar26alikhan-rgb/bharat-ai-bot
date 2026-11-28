package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TerminalColors(
  val gain: Color,
  val gainContainer: Color,
  val loss: Color,
  val lossContainer: Color,
  val simulated: Color,
  val simulatedContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val borderSubtle: Color,
  val surfaceElevated: Color,
)

private val DarkTerminalColors =
  TerminalColors(
    gain = GainEmeraldDark,
    gainContainer = GainContainerDark,
    loss = LossCrimsonDark,
    lossContainer = LossContainerDark,
    simulated = SimulatedCyanDark,
    simulatedContainer = SimulatedContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningContainerDark,
    borderSubtle = ObsidianBorder,
    surfaceElevated = ObsidianSurfaceElevated,
  )

private val LightTerminalColors =
  TerminalColors(
    gain = GainEmeraldLight,
    gainContainer = GainContainerLight,
    loss = LossCrimsonLight,
    lossContainer = LossContainerLight,
    simulated = SimulatedCyanLight,
    simulatedContainer = SimulatedContainerLight,
    warning = WarningAmberLight,
    warningContainer = WarningContainerLight,
    borderSubtle = PaperBorder,
    surfaceElevated = PaperSurfaceElevated,
  )

val LocalTerminalColors = staticCompositionLocalOf { DarkTerminalColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = SaffronPrimaryDark,
    onPrimary = SaffronOnPrimaryDark,
    primaryContainer = SaffronContainerDark,
    onPrimaryContainer = SaffronOnContainerDark,
    secondary = CyanSecondaryDark,
    onSecondary = CyanOnSecondaryDark,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = CyanOnContainerDark,
    tertiary = GainEmeraldDark,
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianOnSurfaceMuted,
    outline = ObsidianBorder,
    error = LossCrimsonDark,
    errorContainer = LossContainerDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SaffronPrimaryLight,
    onPrimary = SaffronOnPrimaryLight,
    primaryContainer = SaffronContainerLight,
    onPrimaryContainer = SaffronOnContainerLight,
    secondary = CyanSecondaryLight,
    onSecondary = CyanOnSecondaryLight,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = CyanOnContainerLight,
    tertiary = GainEmeraldLight,
    background = PaperBackground,
    onBackground = PaperOnSurface,
    surface = PaperSurface,
    onSurface = PaperOnSurface,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = PaperOnSurfaceMuted,
    outline = PaperBorder,
    error = LossCrimsonLight,
    errorContainer = LossContainerLight,
  )

@Composable
fun BharatTradeTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val terminalColors = if (darkTheme) DarkTerminalColors else LightTerminalColors

  CompositionLocalProvider(LocalTerminalColors provides terminalColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = BharatTradeTypography,
      content = content,
    )
  }
}

object BharatTradeThemeExtras {
  val colors: TerminalColors
    @Composable get() = LocalTerminalColors.current
}
