package com.financeflow.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.financeflow.app.R
import com.financeflow.app.data.database.DefaultCategories
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.theme.BandBrassLine
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.BudgetStatus
import com.financeflow.app.util.CurrencyConverter
import com.financeflow.app.viewmodel.RateError
import com.financeflow.app.util.CategoryIcons
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.viewmodel.CategoryError

val ContentMaxWidth = 640.dp
val ScreenHorizontalPadding = 20.dp

@Composable
fun CenteredEditorialColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ContentMaxWidth),
            content = content
        )
    }
}

@Composable
fun FinanceFlowTopBar(
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.pageBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenHorizontalPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = EditorialType.brandTitle,
                color = colors.ink,
                maxLines = 1
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        // Signature 6dp walnut decorative band with a 1.5dp brass line along its bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(colors.topBandWalnut)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(BandBrassLine)
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    modifier: Modifier = Modifier,
    dotColor: Color = FinanceFlowTheme.colors.okFg,
    compact: Boolean = false
) {
    val colors = FinanceFlowTheme.colors
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.cardPaper)
            .border(1.dp, colors.hairline, CircleShape)
            .padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 6.dp else 9.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = if (compact) EditorialType.hint.copy(fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp)) else EditorialType.hint,
            color = colors.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlaqueBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = FinanceFlowTheme.colors.cardPaper,
    contentColor: Color = FinanceFlowTheme.colors.mutedText,
    borderColor: Color = FinanceFlowTheme.colors.hairline
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = EditorialType.plaque,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EyebrowLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = FinanceFlowTheme.colors.mutedText
) {
    Text(
        text = text.uppercase(),
        style = EditorialType.eyebrow,
        color = color,
        modifier = modifier
    )
}

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    borderColor: Color = FinanceFlowTheme.colors.hairline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .shadow(
            elevation = if (colors.isDark) 6.dp else 4.dp,
            shape = shape,
            ambientColor = colors.cardShadowSoft,
            spotColor = colors.cardShadowSoft,
            clip = false
        )
        .clip(shape)
        .background(colors.cardPaper)
        .drawBehind {
            // Subtle editorial top inner highlight edge
            drawLine(
                color = colors.cardTopHighlight,
                start = Offset(12.dp.toPx(), 1.dp.toPx()),
                end = Offset(size.width - 12.dp.toPx(), 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
        .border(1.dp, borderColor, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun InsetWell(
    modifier: Modifier = Modifier,
    isFocused: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isFocused) {
                    Modifier
                        .border(2.dp, colors.brass, RoundedCornerShape(12.dp))
                        .padding(2.dp)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(colors.cardPaper)
            .background(colors.insetWell)
            .drawBehind {
                drawLine(
                    color = if (colors.isDark) Color(0x40000000) else Color(0x143C280F),
                    start = Offset(0f, 1.dp.toPx()),
                    end = Offset(size.width, 1.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
            .border(1.dp, colors.hairline, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun EditorialPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pill: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = FinanceFlowTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val containerColor = if (pressed) colors.primaryButtonPressed else colors.primaryButtonBg

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = if (pill) CircleShape else RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = colors.primaryButtonText,
            disabledContainerColor = colors.alternateBand,
            disabledContentColor = colors.mutedText
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = EditorialType.button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EditorialSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = FinanceFlowTheme.colors.secondaryText,
    showBorder: Boolean = true
) {
    val colors = FinanceFlowTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val resolvedColor = if (pressed) colors.ink else textColor

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = if (showBorder) colors.cardPaper else Color.Transparent,
        border = if (showBorder) BorderStroke(1.dp, colors.hairline) else null,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                style = EditorialType.button,
                color = resolvedColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingTint: Color? = null
) {
    val colors = FinanceFlowTheme.colors
    val colorSpec = tween<Color>(durationMillis = 160, easing = FastOutSlowInEasing)
    val bg by animateColorAsState(if (selected) colors.ink else colors.cardPaper, colorSpec, label = "chipBg")
    val fg by animateColorAsState(if (selected) colors.pageBackground else colors.mutedText, colorSpec, label = "chipFg")
    val border by animateColorAsState(if (selected) colors.ink else colors.hairline, colorSpec, label = "chipBorder")
    val iconTint by animateColorAsState(
        if (selected) colors.pageBackground else (leadingTint ?: colors.mutedText),
        colorSpec,
        label = "chipIconTint"
    )

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = EditorialType.secondaryMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> SegmentedPillTabs(
    options: List<T>,
    selectedOption: T,
    labelProvider: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val colorSpec = tween<Color>(durationMillis = 180, easing = FastOutSlowInEasing)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.alternateBand)
            .border(1.dp, colors.hairline, CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val pillBg by animateColorAsState(if (selected) colors.cardPaper else Color.Transparent, colorSpec, label = "tabBg")
            val pillBorder by animateColorAsState(if (selected) colors.hairline else Color.Transparent, colorSpec, label = "tabBorder")
            val textColor by animateColorAsState(if (selected) colors.ink else colors.mutedText, colorSpec, label = "tabFg")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillBorder, CircleShape)
                    .clickable { onOptionSelected(option) }
                    .semantics { role = Role.Tab }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    style = EditorialType.secondaryMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = FinanceFlowTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            EyebrowLabel(text = eyebrow, color = colors.brass)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = EditorialType.sectionTitleH3,
                color = colors.ink
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = EditorialType.secondary,
                    color = colors.secondaryText
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun NumberedStepper(
    steps: List<String>,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        steps.forEachIndexed { index, label ->
            val isActive = index == activeIndex
            val isDone = index < activeIndex
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isActive -> colors.brass
                                isDone -> colors.ink
                                else -> colors.cardPaper
                            }
                        )
                        .border(
                            1.dp,
                            when {
                                isActive -> colors.brass
                                isDone -> colors.ink
                                else -> colors.hairline
                            },
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = EditorialType.monoMedium,
                        color = if (isActive || isDone) colors.pageBackground else colors.mutedText
                    )
                }
                Text(
                    text = label,
                    style = EditorialType.secondaryMedium,
                    color = if (isActive) colors.ink else colors.mutedText,
                    maxLines = 1
                )
            }
            if (index < steps.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp,
                    color = colors.hairline
                )
            }
        }
    }
}

@Composable
fun MonthSelectorRow(
    monthLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = FinanceFlowTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            PillIconButton(
                icon = Icons.Outlined.ChevronLeft,
                contentDescription = stringResource(R.string.cd_prev_month),
                onClick = onPreviousMonth
            )
            Text(
                text = monthLabel,
                style = EditorialType.sectionTitleH3,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            PillIconButton(
                icon = Icons.Outlined.ChevronRight,
                contentDescription = stringResource(R.string.cd_next_month),
                onClick = onNextMonth
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun PillIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.cardPaper)
            .border(1.dp, colors.hairline, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Money color rule: never rely on color alone.
 * Displays direction arrow icon + sign (+/−) + locale-formatted amount.
 */
@Composable
fun MoneyText(
    amountMinor: Long,
    currencySymbol: String,
    type: TransactionType? = null,
    style: TextStyle = EditorialType.bodyMedium,
    showArrow: Boolean = true,
    autoSize: androidx.compose.foundation.text.TextAutoSize? = null,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val isIncome = type == TransactionType.INCOME || (type == null && amountMinor > 0L)
    val isExpense = type == TransactionType.EXPENSE || (type == null && amountMinor < 0L)

    val tint = when {
        type == TransactionType.INCOME -> colors.okFg
        type == TransactionType.EXPENSE -> colors.dangerFg
        else -> colors.ink
    }

    val text = when (type) {
        TransactionType.INCOME -> "+ ${MoneyUtils.formatMinor(kotlin.math.abs(amountMinor), currencySymbol)}"
        TransactionType.EXPENSE -> "− ${MoneyUtils.formatMinor(kotlin.math.abs(amountMinor), currencySymbol)}"
        null -> MoneyUtils.formatSignedMinor(amountMinor, currencySymbol, forceSignForPositive = true)
    }

    val cd = when {
        isIncome -> stringResource(R.string.cd_income_arrow)
        isExpense -> stringResource(R.string.cd_expense_arrow)
        else -> ""
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (showArrow && (isIncome || isExpense)) {
            Icon(
                imageVector = if (isIncome) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                contentDescription = cd.ifEmpty { null },
                tint = tint,
                modifier = Modifier.size((style.fontSize.value * 0.72f).coerceIn(12f, 18f).dp)
            )
        }
        Text(
            text = text,
            style = style,
            color = tint,
            maxLines = 1,
            autoSize = autoSize,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BudgetProgressBar(
    fraction: Float,
    status: BudgetStatus,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    val colors = FinanceFlowTheme.colors
    val targetFillColor = when (status) {
        BudgetStatus.ON_TRACK -> colors.okFg
        BudgetStatus.NEAR_LIMIT -> colors.cautionFg
        BudgetStatus.OVER_BUDGET -> colors.dangerFg
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "budgetProgress"
    )
    val animatedFillColor by animateColorAsState(
        targetValue = targetFillColor,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "budgetProgressColor"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(colors.alternateBand)
            .drawBehind {
                val width = size.width * animatedFraction
                if (width > 0f) {
                    drawRoundRect(
                        color = animatedFillColor,
                        topLeft = Offset.Zero,
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
    )
}

@Composable
fun BudgetStatusPlaque(
    status: BudgetStatus,
    overByFormatted: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    when (status) {
        BudgetStatus.ON_TRACK -> PlaqueBadge(
            text = stringResource(R.string.dashboard_budget_on_track),
            containerColor = colors.okBg,
            contentColor = colors.okFg,
            borderColor = colors.okFg.copy(alpha = 0.25f),
            modifier = modifier
        )
        BudgetStatus.NEAR_LIMIT -> PlaqueBadge(
            text = stringResource(R.string.dashboard_budget_near_limit),
            containerColor = colors.cautionBg,
            contentColor = colors.cautionFg,
            borderColor = colors.cautionFg.copy(alpha = 0.25f),
            modifier = modifier
        )
        BudgetStatus.OVER_BUDGET -> PlaqueBadge(
            text = stringResource(R.string.dashboard_budget_over_by, overByFormatted ?: ""),
            containerColor = colors.dangerBg,
            contentColor = colors.dangerFg,
            borderColor = colors.dangerFg.copy(alpha = 0.25f),
            modifier = modifier
        )
    }
}

@Composable
fun CategoryIconTile(
    iconKey: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val colors = FinanceFlowTheme.colors
    val tint = CategoryIcons.parseColor(colorHex, fallback = colors.brass)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryIcons.iconFor(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    currencySymbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    showDate: Boolean = true,
    showDivider: Boolean = true
) {
    val colors = FinanceFlowTheme.colors
    val tx = item.transaction
    val cat = item.category

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CategoryIconTile(
                iconKey = cat.iconKey,
                colorHex = cat.colorHex,
                size = 36.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cat.name,
                    style = EditorialType.bodyMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.note.isNotBlank()) {
                    Text(
                        text = tx.note,
                        style = EditorialType.secondary,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showDate) {
                    Text(
                        text = DateUtils.formatTransactionDate(tx.dateEpochDay),
                        style = EditorialType.mono,
                        color = colors.mutedText
                    )
                }
                val activeCurrency = CurrencyOption.fromSymbol(currencySymbol)
                val originalCurrency = CurrencyOption.fromCode(tx.originalCurrencyCode)
                if (tx.originalAmountMinor != null && originalCurrency != null && originalCurrency != activeCurrency) {
                    Text(
                        text = stringResource(
                            R.string.entry_entered_as,
                            MoneyUtils.formatMinor(tx.originalAmountMinor, originalCurrency.symbol)
                        ),
                        style = EditorialType.mono,
                        color = colors.brass,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            MoneyText(
                amountMinor = tx.amountMinor,
                currencySymbol = currencySymbol,
                type = tx.type,
                style = EditorialType.bodyMedium,
                showArrow = true
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

@Composable
fun EntryCurrencySelector(
    baseCurrency: CurrencyOption,
    selectedCurrency: CurrencyOption,
    rateInput: String,
    rateError: RateError?,
    convertedPreviewMinor: Long?,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onRateChanged: (String) -> Unit,
    onResetRate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        EyebrowLabel(text = stringResource(R.string.entry_currency_label))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyOption.entries.forEach { option ->
                EditorialChip(
                    label = "\u2066${option.symbol}\u2069  ${option.name}",
                    selected = selectedCurrency == option,
                    onClick = { onSelectCurrency(option) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedCurrency != baseCurrency,
            enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            val effectiveCurrency = if (selectedCurrency != baseCurrency) selectedCurrency else CurrencyOption.entries.first { it != baseCurrency }
            val inverted = CurrencyConverter.shouldInvert(effectiveCurrency, baseCurrency)
            val quoteBase = if (inverted) baseCurrency else effectiveCurrency
            val quoteTarget = if (inverted) effectiveCurrency else baseCurrency
            val quoteBaseDisplay = "\u2066${quoteBase.symbol}\u2069 ${quoteBase.name}"
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                InsetWell(contentPadding = PaddingValues(12.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EyebrowLabel(text = stringResource(R.string.settings_exchange_rate_label))
                            TextButton(
                                onClick = onResetRate,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 32.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_reset_rate),
                                    style = EditorialType.hint,
                                    color = colors.brass
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_rate_equation, quoteBaseDisplay),
                                style = EditorialType.monoMedium,
                                color = colors.ink
                            )
                            OutlinedTextField(
                                value = rateInput,
                                onValueChange = { raw ->
                                    onRateChanged(raw.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' })
                                },
                                singleLine = true,
                                isError = rateError != null,
                                suffix = {
                                    Text(
                                        text = quoteTarget.name,
                                        style = EditorialType.mono,
                                        color = colors.mutedText
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.brass,
                                    unfocusedBorderColor = colors.hairline,
                                    focusedTextColor = colors.ink,
                                    unfocusedTextColor = colors.ink,
                                    errorBorderColor = colors.dangerFg
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rateError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    when (rateError) {
                                        RateError.INVALID -> R.string.settings_rate_error
                                        RateError.TOO_MANY_DECIMALS -> R.string.settings_rate_decimals_error
                                    }
                                ),
                                style = EditorialType.hint,
                                color = colors.dangerFg
                            )
                        } else if (convertedPreviewMinor != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.entry_currency_will_save,
                                    MoneyUtils.formatMinor(convertedPreviewMinor, baseCurrency.symbol)
                                ),
                                style = EditorialType.mono,
                                color = colors.brass
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.entry_currency_offline_hint),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricRow(
    value: String,
    label: String,
    valueColor: Color = FinanceFlowTheme.colors.ink,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = value,
                style = EditorialType.sectionTitleH3,
                color = valueColor,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = EditorialType.secondary,
                color = colors.mutedText
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        }
    }
}

@Composable
fun ExamplePromptCard(
    label: String,
    body: String,
    ctaText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    PaperCard(modifier = modifier) {
        EyebrowLabel(text = label, color = colors.brass)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = EditorialType.secondary,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(
                text = ctaText,
                style = EditorialType.button,
                color = colors.brass
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    eyebrow: String? = null,
    title: String,
    body: String,
    bullets: List<String> = emptyList(),
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    PaperCard(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp)
    ) {
        if (eyebrow != null) {
            EyebrowLabel(text = eyebrow, color = colors.brass)
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = title,
            style = EditorialType.screenTitleH2,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = EditorialType.body,
            color = colors.secondaryText
        )
        if (bullets.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bullets.forEach { bullet ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "*",
                            style = EditorialType.monoMedium,
                            color = colors.brass
                        )
                        Text(
                            text = bullet,
                            style = EditorialType.secondary,
                            color = colors.secondaryText
                        )
                    }
                }
            }
        }
        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            EditorialPrimaryButton(
                text = primaryActionLabel,
                onClick = onPrimaryAction
            )
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            EditorialSecondaryButton(
                text = secondaryActionLabel,
                onClick = onSecondaryAction
            )
        }
    }
}

@Composable
fun EditorialBottomBar(
    items: List<BottomNavItemData>,
    currentRoute: String,
    onItemClick: (BottomNavItemData) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.cardPaper)
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val colorSpec = tween<Color>(durationMillis = 160, easing = FastOutSlowInEasing)
                val pillBg by animateColorAsState(if (selected) colors.brassSoft else Color.Transparent, colorSpec, label = "navBg")
                val tint by animateColorAsState(if (selected) colors.brass else colors.mutedText, colorSpec, label = "navTint")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onItemClick(item) }
                        .semantics { role = Role.Tab }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = EditorialType.navLabel,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

data class BottomNavItemData(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun EditorialDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = FinanceFlowTheme.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PaperCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp),
            contentPadding = PaddingValues(20.dp),
            borderColor = colors.hairline
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                content = content
            )
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String = stringResource(R.string.action_cancel),
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    EditorialDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = EditorialType.sectionTitleH3,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = body,
            style = EditorialType.secondary,
            color = colors.secondaryText
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorialSecondaryButton(
                text = dismissLabel,
                onClick = onDismiss,
                showBorder = false
            )
            Spacer(modifier = Modifier.width(8.dp))
            if (isDestructive) {
                Button(
                    onClick = onConfirm,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dangerFg,
                        contentColor = colors.cardPaper
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(text = confirmLabel, style = EditorialType.button)
                }
            } else {
                EditorialPrimaryButton(
                    text = confirmLabel,
                    onClick = onConfirm
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditDialog(
    title: String,
    initialName: String = "",
    initialColorHex: String = DefaultCategories.editorialColorOptions.first(),
    initialIconKey: String = "tag",
    error: CategoryError? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, colorHex: String, iconKey: String) -> Unit
) {
    val colors = FinanceFlowTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedColor by remember(initialColorHex) { mutableStateOf(initialColorHex) }
    var selectedIcon by remember(initialIconKey) { mutableStateOf(initialIconKey) }

    EditorialDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = EditorialType.sectionTitleH3,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(14.dp))
        EyebrowLabel(text = stringResource(R.string.category_name_label))
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 32) name = it },
            singleLine = true,
            isError = error != null,
            textStyle = EditorialType.body,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.cardPaper,
                unfocusedContainerColor = colors.cardPaper,
                focusedBorderColor = colors.brass,
                unfocusedBorderColor = colors.hairline,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                errorBorderColor = colors.dangerFg,
                cursorColor = colors.brass
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (error) {
                    CategoryError.EMPTY -> stringResource(R.string.category_error_empty)
                    CategoryError.DUPLICATE -> stringResource(R.string.category_error_duplicate)
                },
                style = EditorialType.hint,
                color = colors.dangerFg
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        EyebrowLabel(text = stringResource(R.string.category_color_label))
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DefaultCategories.editorialColorOptions.forEach { hex ->
                val swatch = CategoryIcons.parseColor(hex)
                val isSelected = selectedColor.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .border(2.dp, colors.brass, CircleShape)
                                    .padding(3.dp)
                            } else {
                                Modifier.border(1.dp, colors.hairline, CircleShape)
                            }
                        )
                        .clip(CircleShape)
                        .background(swatch)
                        .clickable { selectedColor = hex }
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        EyebrowLabel(text = stringResource(R.string.category_icon_label))
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryIcons.availableKeys.forEach { key ->
                val isSelected = selectedIcon == key
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.ink else colors.cardPaper)
                        .border(1.dp, if (isSelected) colors.ink else colors.hairline, RoundedCornerShape(10.dp))
                        .clickable { selectedIcon = key },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryIcons.iconFor(key),
                        contentDescription = key,
                        tint = if (isSelected) colors.pageBackground else colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            EditorialSecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                showBorder = false
            )
            Spacer(modifier = Modifier.width(8.dp))
            EditorialPrimaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(name, selectedColor, selectedIcon) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteCategoryInUseDialog(
    category: CategoryEntity,
    transactionCount: Int,
    alternatives: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onMoveAndDelete: (targetCategoryId: Long) -> Unit
) {
    val colors = FinanceFlowTheme.colors
    var selectedTargetId by remember(alternatives) { mutableStateOf(alternatives.firstOrNull()?.id) }
    val word = if (transactionCount == 1) {
        stringResource(R.string.tx_record_singular)
    } else {
        stringResource(R.string.tx_record_plural)
    }

    EditorialDialog(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.category_in_use_title),
            style = EditorialType.sectionTitleH3,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.category_in_use_body, category.name, transactionCount, word),
            style = EditorialType.secondary,
            color = colors.secondaryText
        )
        if (alternatives.isEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.category_in_use_no_target),
                style = EditorialType.secondary,
                color = colors.dangerFg
            )
        } else {
            Spacer(modifier = Modifier.height(14.dp))
            EyebrowLabel(text = stringResource(R.string.category_move_to_label))
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                alternatives.forEach { target ->
                    EditorialChip(
                        label = target.name,
                        selected = target.id == selectedTargetId,
                        onClick = { selectedTargetId = target.id },
                        leadingIcon = CategoryIcons.iconFor(target.iconKey),
                        leadingTint = CategoryIcons.parseColor(target.colorHex)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            EditorialSecondaryButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
                showBorder = false
            )
            if (alternatives.isNotEmpty() && selectedTargetId != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onMoveAndDelete(selectedTargetId!!) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dangerFg,
                        contentColor = colors.cardPaper
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_move_and_delete),
                        style = EditorialType.button
                    )
                }
            }
        }
    }
}
