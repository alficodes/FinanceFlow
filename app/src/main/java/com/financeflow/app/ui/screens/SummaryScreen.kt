package com.financeflow.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.components.CategoryDonutChart
import com.financeflow.app.ui.components.CategoryIconTile
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.EditorialChip
import com.financeflow.app.ui.components.EmptyStateCard
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.MetricRow
import com.financeflow.app.ui.components.MonthSelectorRow
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SegmentedPillTabs
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.viewmodel.SummaryUiState
import java.time.YearMonth

@Composable
fun SummaryScreen(
    uiState: SummaryUiState,
    settings: AppSettings,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleAllTime: (Boolean) -> Unit,
    onSelectType: (TransactionType) -> Unit,
    onHighlightCategory: (Long?) -> Unit,
    onOpenCategoryTransactions: (categoryId: Long, type: TransactionType, allTime: Boolean, yearMonth: YearMonth) -> Unit,
    onAddEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val monthLabel = DateUtils.formatMonthHeader(uiState.selectedMonth, settings.monthFormat)
    val totalFormatted = MoneyUtils.formatMinor(uiState.totalMinor, settings.currencySymbol)
    val totalLabel = stringResource(
        if (uiState.selectedType == TransactionType.EXPENSE) {
            R.string.summary_total_expenses
        } else {
            R.string.summary_total_income
        }
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackground),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = 20.dp,
            bottom = 48.dp
        )
    ) {
        item(key = "header") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.summary_eyebrow),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.summary_title),
                    style = EditorialType.screenTitleH2,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.summary_subtitle),
                    style = EditorialType.secondary,
                    color = colors.secondaryText
                )
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.isAllTime) {
                        MonthSelectorRow(
                            monthLabel = monthLabel,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.summary_all_time),
                            style = EditorialType.sectionTitleH3,
                            color = colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    EditorialChip(
                        label = stringResource(R.string.summary_all_time),
                        selected = uiState.isAllTime,
                        onClick = { onToggleAllTime(!uiState.isAllTime) }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                SegmentedPillTabs(
                    options = listOf(TransactionType.EXPENSE, TransactionType.INCOME),
                    selectedOption = uiState.selectedType,
                    labelProvider = { type ->
                        if (type == TransactionType.EXPENSE) {
                            stringResource(R.string.tx_tab_expenses)
                        } else {
                            stringResource(R.string.tx_tab_income)
                        }
                    },
                    onOptionSelected = onSelectType
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        if (uiState.items.isEmpty()) {
            item(key = "empty") {
                CenteredEditorialColumn {
                    EmptyStateCard(
                        title = stringResource(
                            if (uiState.selectedType == TransactionType.EXPENSE) {
                                R.string.summary_empty_expense_title
                            } else {
                                R.string.summary_empty_income_title
                            }
                        ),
                        body = stringResource(R.string.summary_empty_body),
                        primaryActionLabel = stringResource(R.string.action_add_entry),
                        onPrimaryAction = onAddEntry
                    )
                }
            }
        } else {
            item(key = "total_and_donut") {
                CenteredEditorialColumn {
                    PaperCard(contentPadding = PaddingValues(18.dp)) {
                        MetricRow(
                            value = totalFormatted,
                            label = totalLabel,
                            valueColor = if (uiState.selectedType == TransactionType.INCOME) {
                                colors.okFg
                            } else {
                                colors.dangerFg
                            }
                        )
                        MetricRow(
                            value = uiState.totalEntryCount.toString(),
                            label = if (uiState.totalEntryCount == 1) {
                                stringResource(R.string.tx_record_singular)
                            } else {
                                stringResource(R.string.tx_record_plural)
                            },
                            showDivider = false
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CategoryDonutChart(
                            items = uiState.items,
                            centerAmountText = MoneyUtils.formatCompactMinor(
                                uiState.totalMinor,
                                settings.currencySymbol
                            ),
                            centerLabel = totalLabel,
                            selectedCategoryId = uiState.selectedCategoryId,
                            onSelectCategory = onHighlightCategory
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.summary_tap_category_hint),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            item(key = "breakdown_list") {
                CenteredEditorialColumn {
                    PaperCard(
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        uiState.items.forEachIndexed { index, item ->
                            val sliceColor = colors.chartPalette[index % colors.chartPalette.size]
                            val effectiveColor = if (item.shareFraction < 0.05f) {
                                sliceColor.copy(alpha = 0.70f)
                            } else {
                                sliceColor
                            }
                            val entryText = if (item.entryCount == 1) {
                                stringResource(R.string.summary_entries_singular, 1)
                            } else {
                                stringResource(R.string.summary_entries_plural, item.entryCount)
                            }
                            val isHighlighted = uiState.selectedCategoryId == item.category.id

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isHighlighted) colors.brassSoft else colors.cardPaper)
                                    .clickable {
                                        onOpenCategoryTransactions(
                                            item.category.id,
                                            uiState.selectedType,
                                            uiState.isAllTime,
                                            uiState.selectedMonth
                                        )
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CategoryIconTile(
                                        iconKey = item.category.iconKey,
                                        colorHex = item.category.colorHex
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(effectiveColor)
                                            )
                                            Text(
                                                text = item.category.name,
                                                style = EditorialType.bodyMedium,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$entryText · ${DateUtils.formatPercentTenths(item.percentTenths)}%",
                                            style = EditorialType.mono,
                                            color = colors.mutedText
                                        )
                                    }
                                    Text(
                                        text = MoneyUtils.formatMinor(item.totalMinor, settings.currencySymbol),
                                        style = EditorialType.bodyMedium,
                                        color = colors.ink
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val animatedShare by animateFloatAsState(
                                    targetValue = item.shareFraction.coerceIn(0f, 1f),
                                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                                    label = "summaryShare"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(colors.alternateBand)
                                        .drawBehind {
                                            val w = size.width * animatedShare
                                            if (w > 0f) {
                                                drawRoundRect(
                                                    color = effectiveColor,
                                                    topLeft = Offset.Zero,
                                                    size = Size(w, size.height),
                                                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                                                )
                                            }
                                        }
                                )
                            }
                            if (index < uiState.items.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                            }
                        }
                    }
                }
            }
        }
    }
}
