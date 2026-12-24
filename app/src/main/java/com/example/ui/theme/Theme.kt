package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerSemanticColors(
  val earning: Color,
  val earningContainer: Color,
  val paying: Color,
  val payingContainer: Color,
  val caution: Color,
  val champagne: Color,
  val heroStart: Color,
  val heroEnd: Color,
)

private val LightSemanticColors = LedgerSemanticColors(
  earning = EarningGreenLight,
  earningContainer = EarningSurfaceLight,
  paying = PayingCoralLight,
  payingContainer = PayingSurfaceLight,
  caution = CautionAmberLight,
  champagne = ChampagneGold,
  heroStart = EmeraldDeep,
  heroEnd = EmeraldPrimary,
)

private val DarkSemanticColors = LedgerSemanticColors(
  earning = EarningGreenDark,
  earningContainer = EarningSurfaceDark,
  paying = PayingCoralDark,
  payingContainer = PayingSurfaceDark,
  caution = CautionAmberDark,
  champagne = ChampagneGoldLight,
  heroStart = Color(0xFF0A241E),
  heroEnd = Color(0xFF143D32),
)

val LocalLedgerColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
  primary = MintYieldDark,
  onPrimary = Color(0xFF032118),
  primaryContainer = MintContainerDark,
  onPrimaryContainer = Color(0xFFA7F3D0),
  secondary = ChampagneGoldLight,
  onSecondary = Color(0xFF2B2106),
  secondaryContainer = ChampagneContainerDark,
  onSecondaryContainer = Color(0xFFFDE6A2),
  tertiary = PayingCoralDark,
  onTertiary = Color(0xFF3E0510),
  background = ObsidianBg,
  onBackground = InkPrimaryDark,
  surface = SlateCardDark,
  onSurface = InkPrimaryDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = InkSecondaryDark,
  surfaceContainerLowest = ObsidianBg,
  surfaceContainerLow = Color(0xFF0E171B),
  surfaceContainer = SlateCardDark,
  surfaceContainerHigh = SlateElevatedDark,
  surfaceContainerHighest = SurfaceVariantDark,
  outline = OutlineDark,
  outlineVariant = OutlineSubtleDark,
  error = PayingCoralDark,
  onError = Color(0xFF3B0810),
  errorContainer = PayingSurfaceDark,
  onErrorContainer = Color(0xFFFFBAC2),
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = Color.White,
  primaryContainer = MintContainerLight,
  onPrimaryContainer = EmeraldDeep,
  secondary = ChampagneGold,
  onSecondary = Color.White,
  secondaryContainer = ChampagneContainerLight,
  onSecondaryContainer = Color(0xFF47350A),
  tertiary = PayingCoralLight,
  onTertiary = Color.White,
  background = AlabasterBg,
  onBackground = InkPrimaryLight,
  surface = PureCardLight,
  onSurface = InkPrimaryLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = InkSecondaryLight,
  surfaceContainerLowest = PureCardLight,
  surfaceContainerLow = Color(0xFFF8FAF9),
  surfaceContainer = SoftTintLight,
  surfaceContainerHigh = SurfaceVariantLight,
  surfaceContainerHighest = Color(0xFFDCE4E1),
  outline = OutlineLight,
  outlineVariant = OutlineSubtleLight,
  error = PayingCoralLight,
  onError = Color.White,
  errorContainer = PayingSurfaceLight,
  onErrorContainer = Color(0xFF6B1420),
)

val CardLedgerShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

object CardLedgerThemeExtras {
  val colors: LedgerSemanticColors
    @Composable get() = LocalLedgerColors.current
}

@Composable
fun CardLedgerTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

  CompositionLocalProvider(LocalLedgerColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CardLedgerTypography,
      shapes = CardLedgerShapes,
      content = content,
    )
  }
}
