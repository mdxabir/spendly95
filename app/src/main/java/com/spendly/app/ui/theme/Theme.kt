package com.spendly.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.spendly.app.data.preferences.ThemeMode

@Immutable
data class SpendlyColors(
    val background: Color,
    val card: Color,
    val surfaceSecondary: Color,
    val navCapsule: Color,
    val activePill: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentMint: Color,
    val accentVibrant: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
    val transfer: Color
)

private val DarkSpendlyColors = SpendlyColors(
    background = DeepBlackGreen,
    card = DarkForestGreen,
    surfaceSecondary = CharcoalGreen,
    navCapsule = CharcoalGreen,
    activePill = ActivePillGreen,
    border = BorderGreen,
    textPrimary = SoftWhite,
    textSecondary = MutedGrey,
    accentMint = SoftMintGreen,
    accentVibrant = VibrantGreen,
    income = IncomeGreen,
    expense = ExpenseCoral,
    warning = WarningAmber,
    transfer = TransferBlue
)

private val LightSpendlyColors = SpendlyColors(
    background = LightBackground,
    card = LightCardSurface,
    surfaceSecondary = LightSecondarySurface,
    navCapsule = CharcoalGreen,
    activePill = ActivePillGreen,
    border = LightBorder,
    textPrimary = LightPrimaryText,
    textSecondary = LightSecondaryText,
    accentMint = Color(0xFF1E7E4C),
    accentVibrant = Color(0xFF16A34A),
    income = Color(0xFF16A34A),
    expense = Color(0xFFDC2626),
    warning = Color(0xFFD97706),
    transfer = Color(0xFF2563EB)
)

val LocalSpendlyColors = staticCompositionLocalOf { DarkSpendlyColors }

private val DarkMaterialScheme = darkColorScheme(
    primary = VibrantGreen,
    onPrimary = DeepBlackGreen,
    secondary = SoftMintGreen,
    background = DeepBlackGreen,
    surface = DarkForestGreen,
    onBackground = SoftWhite,
    onSurface = SoftWhite,
    error = ExpenseCoral
)

private val LightMaterialScheme = lightColorScheme(
    primary = Color(0xFF16A34A),
    onPrimary = Color.White,
    secondary = Color(0xFF1E7E4C),
    background = LightBackground,
    surface = LightCardSurface,
    onBackground = LightPrimaryText,
    onSurface = LightPrimaryText,
    error = Color(0xFFDC2626)
)

@Composable
fun SpendlyTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val customColors = if (isDark) DarkSpendlyColors else LightSpendlyColors
    val materialScheme = if (isDark) DarkMaterialScheme else LightMaterialScheme

    CompositionLocalProvider(LocalSpendlyColors provides customColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
