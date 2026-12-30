package com.financeflow.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.financeflow.app.R

val NewsreaderFontFamily = FontFamily(
    Font(resId = R.font.newsreader_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resId = R.font.newsreader_medium, weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(resId = R.font.newsreader_italic, weight = FontWeight.Normal, style = FontStyle.Italic)
)

val IbmPlexSansFontFamily = FontFamily(
    Font(resId = R.font.ibm_plex_sans_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resId = R.font.ibm_plex_sans_medium, weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(resId = R.font.ibm_plex_sans_semibold, weight = FontWeight.SemiBold, style = FontStyle.Normal)
)

val IbmPlexMonoFontFamily = FontFamily(
    Font(resId = R.font.ibm_plex_mono_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resId = R.font.ibm_plex_mono_medium, weight = FontWeight.Medium, style = FontStyle.Normal),
    Font(resId = R.font.ibm_plex_mono_semibold, weight = FontWeight.SemiBold, style = FontStyle.Normal)
)

object EditorialType {
    val heroH1 = TextStyle(
        fontFamily = NewsreaderFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.012).em
    )

    val screenTitleH2 = TextStyle(
        fontFamily = NewsreaderFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.012).em
    )

    val brandTitle = TextStyle(
        fontFamily = NewsreaderFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 25.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.02).em
    )

    val statFigure = TextStyle(
        fontFamily = NewsreaderFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.012).em
    )

    val sectionTitleH3 = TextStyle(
        fontFamily = NewsreaderFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.8.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.012).em
    )

    val body = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.sp
    )

    val bodyMedium = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.5.sp,
        lineHeight = 22.sp
    )

    val secondary = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val secondaryMedium = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    val button = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 18.sp
    )

    val navLabel = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )

    val eyebrow = TextStyle(
        fontFamily = IbmPlexMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.08.em
    )

    val plaque = TextStyle(
        fontFamily = IbmPlexMonoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.14.em
    )

    val mono = TextStyle(
        fontFamily = IbmPlexMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    val monoMedium = TextStyle(
        fontFamily = IbmPlexMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    val hint = TextStyle(
        fontFamily = IbmPlexSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    )
}

val FinanceFlowTypography = Typography(
    displayLarge = EditorialType.heroH1,
    headlineLarge = EditorialType.screenTitleH2,
    headlineMedium = EditorialType.sectionTitleH3,
    titleLarge = EditorialType.sectionTitleH3,
    titleMedium = EditorialType.bodyMedium,
    titleSmall = EditorialType.secondaryMedium,
    bodyLarge = EditorialType.body,
    bodyMedium = EditorialType.secondary,
    bodySmall = EditorialType.hint,
    labelLarge = EditorialType.button,
    labelMedium = EditorialType.eyebrow,
    labelSmall = EditorialType.plaque
)
