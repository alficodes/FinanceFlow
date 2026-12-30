package com.financeflow.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.CategorySummaryItem
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.MonthlyTrendPoint
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

/**
 * Grouped bar chart showing last 6 months of income (OK green) and expenses (danger red).
 * Rounded 4dp top corners, hairline baseline and horizontal grid lines, zero height for empty months.
 */
@Composable
fun MonthlyTrendBarChart(
    points: List<MonthlyTrendPoint>,
    currencySymbol: String,
    selectedMonth: YearMonth?,
    onSelectMonth: (YearMonth) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val maxMinor = points.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) } ?: 0L
    val chartMax = if (maxMinor > 0L) maxMinor else 100L
    val barSpec = tween<Float>(durationMillis = 340, easing = FastOutSlowInEasing)
    val animatedIncomeRatios = points.mapIndexed { index, point ->
        key(index) {
            val target = if (point.incomeMinor > 0L) {
                (point.incomeMinor.toDouble() / chartMax.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            val ratio by animateFloatAsState(targetValue = target, animationSpec = barSpec, label = "incBar$index")
            ratio
        }
    }
    val animatedExpenseRatios = points.mapIndexed { index, point ->
        key(index) {
            val target = if (point.expenseMinor > 0L) {
                (point.expenseMinor.toDouble() / chartMax.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            val ratio by animateFloatAsState(targetValue = target, animationSpec = barSpec, label = "expBar$index")
            ratio
        }
    }

    Column(modifier = modifier.fillMaxWidth().animateContentSize(tween(200, easing = FastOutSlowInEasing))) {
        // Legend dots
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(color = colors.okFg, label = stringResource(R.string.dashboard_trend_legend_income))
            LegendDot(color = colors.dangerFg, label = stringResource(R.string.dashboard_trend_legend_expense))
        }
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Y-axis mono max/mid/zero labels
            Column(
                modifier = Modifier
                    .widthIn(min = 44.dp, max = 96.dp)
                    .height(160.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (maxMinor > 0L) MoneyUtils.formatCompactMinor(chartMax, currencySymbol) else MoneyUtils.formatCompactMinor(0L, currencySymbol),
                    style = EditorialType.mono,
                    color = colors.mutedText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                Text(
                    text = if (maxMinor > 0L) MoneyUtils.formatCompactMinor(chartMax / 2L, currencySymbol) else "",
                    style = EditorialType.mono,
                    color = colors.mutedText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                Text(
                    text = MoneyUtils.formatCompactMinor(0L, currencySymbol),
                    style = EditorialType.mono,
                    color = colors.mutedText,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isEmpty()) return@detectTapGestures
                                val groupWidth = size.width.toFloat() / points.size.toFloat()
                                val index = (offset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                                onSelectMonth(points[index].yearMonth)
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height
                    val baselineY = height - 1.dp.toPx()
                    val drawableHeight = baselineY - 6.dp.toPx()
                    val strokePx = 1.dp.toPx()

                    // Horizontal hairline grid lines (top, mid, baseline)
                    drawLine(
                        color = colors.hairline.copy(alpha = 0.65f),
                        start = Offset(0f, 6.dp.toPx()),
                        end = Offset(width, 6.dp.toPx()),
                        strokeWidth = strokePx
                    )
                    drawLine(
                        color = colors.hairline.copy(alpha = 0.65f),
                        start = Offset(0f, 6.dp.toPx() + drawableHeight / 2f),
                        end = Offset(width, 6.dp.toPx() + drawableHeight / 2f),
                        strokeWidth = strokePx
                    )
                    drawLine(
                        color = colors.hairline,
                        start = Offset(0f, baselineY),
                        end = Offset(width, baselineY),
                        strokeWidth = strokePx
                    )

                    if (points.isEmpty()) return@Canvas

                    val groupWidth = width / points.size.toFloat()
                    val barGap = 4.dp.toPx()
                    val barWidth = ((groupWidth * 0.62f - barGap) / 2f).coerceIn(4.dp.toPx(), 16.dp.toPx())
                    val topCorner = 4.dp.toPx()

                    points.forEachIndexed { index, point ->
                        val groupStart = index * groupWidth
                        val centerX = groupStart + groupWidth / 2f
                        val isSelected = selectedMonth == point.yearMonth

                        if (isSelected) {
                            drawRoundRect(
                                color = colors.brassSoft,
                                topLeft = Offset(groupStart + 2.dp.toPx(), 0f),
                                size = Size(groupWidth - 4.dp.toPx(), height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }

                        // Income bar (zero height if no income)
                        val incRatio = animatedIncomeRatios[index]
                        if (incRatio > 0f) {
                            val barHeight = (drawableHeight * incRatio).coerceAtLeast(2.dp.toPx())
                            drawTopRoundedBar(
                                color = colors.okFg,
                                left = centerX - barGap / 2f - barWidth,
                                bottom = baselineY,
                                width = barWidth,
                                height = barHeight,
                                radius = min(topCorner, barHeight)
                            )
                        }

                        // Expense bar (zero height if no expense)
                        val expRatio = animatedExpenseRatios[index]
                        if (expRatio > 0f) {
                            val barHeight = (drawableHeight * expRatio).coerceAtLeast(2.dp.toPx())
                            drawTopRoundedBar(
                                color = colors.dangerFg,
                                left = centerX + barGap / 2f,
                                bottom = baselineY,
                                width = barWidth,
                                height = barHeight,
                                radius = min(topCorner, barHeight)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                // Mono month labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    points.forEach { point ->
                        val isSelected = selectedMonth == point.yearMonth
                        Text(
                            text = point.label,
                            style = if (isSelected) EditorialType.monoMedium else EditorialType.mono,
                            color = if (isSelected) colors.brass else colors.mutedText,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        val activePoint = points.firstOrNull { it.yearMonth == selectedMonth }
        AnimatedContent(
            targetState = activePoint,
            transitionSpec = {
                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(120, easing = FastOutSlowInEasing))
            },
            label = "trendTooltip"
        ) { targetPoint ->
            if (targetPoint != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.pageBackground)
                        .border(1.dp, colors.hairline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EyebrowLabel(
                            text = "${targetPoint.yearMonth.month.name.take(3)} ${targetPoint.yearMonth.year}",
                            color = colors.brass
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.dashboard_trend_legend_income),
                                    style = EditorialType.hint,
                                    color = colors.mutedText
                                )
                                MoneyText(
                                    amountMinor = targetPoint.incomeMinor,
                                    currencySymbol = currencySymbol,
                                    type = TransactionType.INCOME,
                                    style = EditorialType.secondaryMedium,
                                    showArrow = true
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.dashboard_trend_legend_expense),
                                    style = EditorialType.hint,
                                    color = colors.mutedText
                                )
                                MoneyText(
                                    amountMinor = targetPoint.expenseMinor,
                                    currencySymbol = currencySymbol,
                                    type = TransactionType.EXPENSE,
                                    style = EditorialType.secondaryMedium,
                                    showArrow = true
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.dashboard_trend_tap_hint),
                    style = EditorialType.hint,
                    color = colors.mutedText
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTopRoundedBar(
    color: Color,
    left: Float,
    bottom: Float,
    width: Float,
    height: Float,
    radius: Float
) {
    val top = bottom - height
    val r = min(radius, width / 2f)
    val path = Path().apply {
        moveTo(left, bottom)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        lineTo(left + width - r, top)
        quadraticTo(left + width, top, left + width, top + r)
        lineTo(left + width, bottom)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = FinanceFlowTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = EditorialType.hint,
            color = colors.secondaryText
        )
    }
}

/**
 * Editorial donut chart in the BriefReady chart palette with small-slice alpha reduction (70%).
 * Center displays the total in Newsreader serif.
 */
@Composable
fun CategoryDonutChart(
    items: List<CategorySummaryItem>,
    centerAmountText: String,
    centerLabel: String,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val palette = colors.chartPalette
    val inPreview = LocalInspectionMode.current
    val sweepProgress = remember(items.map { it.category.id to it.totalMinor }) {
        Animatable(if (inPreview) 1f else 0f)
    }
    LaunchedEffect(sweepProgress) {
        if (!inPreview) {
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(204.dp)
                .pointerInput(items) {
                    detectTapGestures { offset ->
                        if (items.isEmpty()) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val strokePx = 26.dp.toPx()
                        val outerR = min(cx, cy)
                        val innerR = outerR - strokePx - 12.dp.toPx()
                        if (dist < innerR || dist > outerR + 8.dp.toPx()) {
                            onSelectCategory(null)
                            return@detectTapGestures
                        }
                        var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                        angleDeg = (angleDeg + 90f + 360f) % 360f
                        var cumulative = 0f
                        for (item in items) {
                            val sweep = item.shareFraction * 360f
                            if (angleDeg >= cumulative && angleDeg <= cumulative + sweep) {
                                onSelectCategory(item.category.id)
                                return@detectTapGestures
                            }
                            cumulative += sweep
                        }
                    }
                }
        ) {
            val strokeWidth = 26.dp.toPx()
            val arcRect = Rect(
                left = strokeWidth / 2f,
                top = strokeWidth / 2f,
                right = size.width - strokeWidth / 2f,
                bottom = size.height - strokeWidth / 2f
            )

            // Faint baseline ring
            drawArc(
                color = colors.alternateBand,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(width = strokeWidth)
            )

            var startAngle = -90f
            val gapDeg = if (items.size > 1) 1.5f else 0f
            val maxRevealAngle = 360f * sweepProgress.value

            items.forEachIndexed { index, item ->
                val sliceAngle = item.shareFraction * 360f
                val sliceStartOffset = startAngle + 90f
                val visibleSlice = (maxRevealAngle - sliceStartOffset).coerceIn(0f, sliceAngle)
                if (visibleSlice > 0.5f) {
                    val baseColor = palette[index % palette.size]
                    val isSmall = item.shareFraction < 0.05f
                    val isHighlighted = selectedCategoryId == null || selectedCategoryId == item.category.id
                    val finalAlpha = when {
                        !isHighlighted -> 0.28f
                        isSmall -> 0.70f
                        else -> 1f
                    }
                    val sweep = (visibleSlice - gapDeg).coerceAtLeast(1f)
                    val effectiveStroke = if (selectedCategoryId == item.category.id) {
                        strokeWidth + 4.dp.toPx()
                    } else {
                        strokeWidth
                    }

                    drawArc(
                        color = baseColor.copy(alpha = finalAlpha),
                        startAngle = startAngle + gapDeg / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcRect.topLeft,
                        size = arcRect.size,
                        style = Stroke(width = effectiveStroke, cap = StrokeCap.Butt)
                    )
                }
                startAngle += sliceAngle
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 42.dp)
        ) {
            Text(
                text = centerAmountText,
                style = EditorialType.statFigure,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = centerLabel,
                style = EditorialType.hint,
                color = colors.mutedText,
                maxLines = 1
            )
        }
    }
}
