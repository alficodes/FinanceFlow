package com.financeflow.app.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import com.financeflow.app.data.model.ThemeMode

val LocalFinanceFlowColors = staticCompositionLocalOf { LightFinanceFlowColors }

object FinanceFlowTheme {
    val colors: FinanceFlowColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFinanceFlowColors.current
}

private fun FinanceFlowColors.toMaterialColorScheme() = if (isDark) {
    darkColorScheme(
        primary = primaryButtonBg,
        onPrimary = primaryButtonText,
        primaryContainer = brassSoft,
        onPrimaryContainer = brass,
        secondary = brass,
        onSecondary = primaryButtonText,
        secondaryContainer = alternateBand,
        onSecondaryContainer = ink,
        tertiary = infoFg,
        onTertiary = infoBg,
        background = pageBackground,
        onBackground = ink,
        surface = cardPaper,
        onSurface = ink,
        surfaceVariant = alternateBand,
        onSurfaceVariant = secondaryText,
        surfaceContainerLowest = pageBackground,
        surfaceContainerLow = cardPaper,
        surfaceContainer = cardPaper,
        surfaceContainerHigh = alternateBand,
        surfaceContainerHighest = alternateBand,
        outline = hairline,
        outlineVariant = hairline,
        error = dangerFg,
        onError = dangerBg,
        errorContainer = dangerBg,
        onErrorContainer = dangerFg
    )
} else {
    lightColorScheme(
        primary = primaryButtonBg,
        onPrimary = primaryButtonText,
        primaryContainer = brassSoft,
        onPrimaryContainer = brass,
        secondary = brass,
        onSecondary = primaryButtonText,
        secondaryContainer = alternateBand,
        onSecondaryContainer = ink,
        tertiary = infoFg,
        onTertiary = infoBg,
        background = pageBackground,
        onBackground = ink,
        surface = cardPaper,
        onSurface = ink,
        surfaceVariant = alternateBand,
        onSurfaceVariant = secondaryText,
        surfaceContainerLowest = pageBackground,
        surfaceContainerLow = cardPaper,
        surfaceContainer = cardPaper,
        surfaceContainerHigh = alternateBand,
        surfaceContainerHighest = alternateBand,
        outline = hairline,
        outlineVariant = hairline,
        error = dangerFg,
        onError = dangerBg,
        errorContainer = dangerBg,
        onErrorContainer = dangerFg
    )
}

@Composable
fun FinanceFlowAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val target = if (useDark) DarkFinanceFlowColors else LightFinanceFlowColors
    val spec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 220, easing = FastOutSlowInEasing)

    // Smooth, subtle crossfade when switching themes interactively;
    // cold start begins directly at the cached theme with zero delay.
    val pageBackground by animateColorAsState(target.pageBackground, spec, label = "pageBg")
    val alternateBand by animateColorAsState(target.alternateBand, spec, label = "altBand")
    val cardPaper by animateColorAsState(target.cardPaper, spec, label = "cardPaper")
    val ink by animateColorAsState(target.ink, spec, label = "ink")
    val secondaryText by animateColorAsState(target.secondaryText, spec, label = "secText")
    val mutedText by animateColorAsState(target.mutedText, spec, label = "mutedText")
    val hairline by animateColorAsState(target.hairline, spec, label = "hairline")
    val brass by animateColorAsState(target.brass, spec, label = "brass")

    val colors = target.copy(
        pageBackground = pageBackground,
        alternateBand = alternateBand,
        cardPaper = cardPaper,
        ink = ink,
        secondaryText = secondaryText,
        mutedText = mutedText,
        hairline = hairline,
        brass = brass
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            window.setBackgroundDrawable(target.pageBackground.toArgb().toDrawable())
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalFinanceFlowColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = FinanceFlowTypography,
            content = content
        )
    }
}
