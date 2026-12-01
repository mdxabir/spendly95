package com.spendly.app.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Forest Palette (Default)
val DeepBlackGreen = Color(0xFF080D0A)
val DarkForestGreen = Color(0xFF151D17)
val CharcoalGreen = Color(0xFF202A22)
val ActivePillGreen = Color(0xFF2C3E30)
val BorderGreen = Color(0xFF28372B)

val SoftMintGreen = Color(0xFFBFECC9)
val VibrantGreen = Color(0xFF32D583)
val SoftWhite = Color(0xFFF1F5F0)
val MutedGrey = Color(0xFFA5AEA6)

// Light Palette
val LightBackground = Color(0xFFF4F7F4)
val LightCardSurface = Color(0xFFFFFFFF)
val LightSecondarySurface = Color(0xFFE7EFE8)
val LightActivePill = Color(0xFFD5E7D9)
val LightBorder = Color(0xFFCEDCD0)
val LightPrimaryText = Color(0xFF101912)
val LightSecondaryText = Color(0xFF566659)

// Semantic Indicators
val IncomeGreen = Color(0xFF32D583)
val ExpenseCoral = Color(0xFFF04438)
val WarningAmber = Color(0xFFFDB022)
val TransferBlue = Color(0xFF60A5FA)

fun parseHexColor(hex: String, fallback: Color = VibrantGreen): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
