package com.financeflow.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Shared signature brass rule on the 6dp walnut band under the top app bar
val BandBrassLine = Color(0xFFC8A15A)

@Immutable
data class FinanceFlowColors(
    val isDark: Boolean,
    val pageBackground: Color,
    val alternateBand: Color,
    val cardPaper: Color,
    val ink: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val hairline: Color,
    val brass: Color,
    val brassSoft: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val primaryButtonPressed: Color,
    val insetWell: Color,
    val topBandWalnut: Color,
    val cardTopHighlight: Color,
    val cardShadowSoft: Color,
    val okFg: Color,
    val okBg: Color,
    val cautionFg: Color,
    val cautionBg: Color,
    val warningFg: Color,
    val warningBg: Color,
    val dangerFg: Color,
    val dangerBg: Color,
    val infoFg: Color,
    val infoBg: Color,
    val chartPalette: List<Color>
)

val LightFinanceFlowColors = FinanceFlowColors(
    isDark = false,
    pageBackground = Color(0xFFF6F1E7),
    alternateBand = Color(0xFFEDE6D8),
    cardPaper = Color(0xFFFDFAF4),
    ink = Color(0xFF191612),
    secondaryText = Color(0xFF52493D),
    mutedText = Color(0xFF6B6153),
    hairline = Color(0xFFD4C8B4),
    brass = Color(0xFF8A5A12),
    brassSoft = Color(0x1A8A5A12),
    primaryButtonBg = Color(0xFF191612),
    primaryButtonText = Color(0xFFFDFAF4),
    primaryButtonPressed = Color(0xFF2E2820),
    insetWell = Color(0x0F6B5A40),
    topBandWalnut = Color(0xFF4A3625),
    cardTopHighlight = Color(0xB3FDFAF4),
    cardShadowSoft = Color(0x1A3C280F),
    okFg = Color(0xFF1F702B),
    okBg = Color(0xFFD4EFD0),
    cautionFg = Color(0xFF8F5400),
    cautionBg = Color(0xFFFBE5BD),
    warningFg = Color(0xFFA3420F),
    warningBg = Color(0xFFF8DCC8),
    dangerFg = Color(0xFFA8261B),
    dangerBg = Color(0xFFF6D6D1),
    infoFg = Color(0xFF7430A3),
    infoBg = Color(0xFFECD7F8),
    chartPalette = listOf(
        Color(0xFF8A5A12), // Brass accent
        Color(0xFF1F702B), // OK green
        Color(0xFF7430A3), // Info purple
        Color(0xFF8F5400), // Caution amber
        Color(0xFFA3420F), // Warning orange
        Color(0xFFA8261B), // Danger red
        Color(0xFF6B6153)  // Muted text color
    )
)

val DarkFinanceFlowColors = FinanceFlowColors(
    isDark = true,
    pageBackground = Color(0xFF171411),
    alternateBand = Color(0xFF3A2A1D),
    cardPaper = Color(0xFF211C17),
    ink = Color(0xFFF3EADB),
    secondaryText = Color(0xFFC2B6A2),
    mutedText = Color(0xFFA3967F),
    hairline = Color(0xFF3D342A),
    brass = Color(0xFFE5B869),
    brassSoft = Color(0x1FE5B869),
    primaryButtonBg = Color(0xFFF3E2BD),
    primaryButtonText = Color(0xFF191612),
    primaryButtonPressed = Color(0xFFF8EAD0),
    insetWell = Color(0x38000000),
    topBandWalnut = Color(0xFF2E2117),
    cardTopHighlight = Color(0x0AFFF0D2),
    cardShadowSoft = Color(0x66000000),
    okFg = Color(0xFF8FD39A),
    okBg = Color(0xFF1F3A24),
    cautionFg = Color(0xFFEFBD6B),
    cautionBg = Color(0xFF43311A),
    warningFg = Color(0xFFEE9A62),
    warningBg = Color(0xFF432717),
    dangerFg = Color(0xFFEF8A7C),
    dangerBg = Color(0xFF45201B),
    infoFg = Color(0xFFD9A9F3),
    infoBg = Color(0xFF3B2547),
    chartPalette = listOf(
        Color(0xFFE5B869), // Brass accent
        Color(0xFF8FD39A), // OK green
        Color(0xFFD9A9F3), // Info purple
        Color(0xFFEFBD6B), // Caution amber
        Color(0xFFEE9A62), // Warning orange
        Color(0xFFEF8A7C), // Danger red
        Color(0xFFA3967F)  // Muted text color
    )
)
