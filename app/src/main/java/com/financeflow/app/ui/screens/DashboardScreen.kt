package com.financeflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.components.BudgetProgressBar
import com.financeflow.app.ui.components.BudgetStatusPlaque
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.ConfirmActionDialog
import com.financeflow.app.ui.components.EditorialSecondaryButton
import com.financeflow.app.ui.components.EmptyStateCard
import com.financeflow.app.ui.components.ExamplePromptCard
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.MoneyText
import com.financeflow.app.ui.components.MonthSelectorRow
import com.financeflow.app.ui.components.MonthlyTrendBarChart
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SectionHeader
import com.financeflow.app.ui.components.TransactionRow
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.BudgetStatus
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.viewmodel.DashboardUiState
import java.time.YearMonth

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    settings: AppSettings,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddEntry: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onViewAllTransactions: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    onSelectTrendMonth: (YearMonth) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    var pendingDeleteTx by remember { mutableStateOf<TransactionWithCategory?>(null) }
    val monthLabel = DateUtils.formatMonthHeader(uiState.selectedMonth, settings.monthFormat)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackground),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = 20.dp,
            bottom = 96.dp
        )
    ) {
        item(key = "hero") {
            CenteredEditorialColumn {
                EyebrowLabel(
                    text = stringResource(R.string.dashboard_eyebrow),
                    color = colors.brass
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.dashboard_headline),
                    style = EditorialType.heroH1,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.dashboard_subtitle),
                    style = EditorialType.body,
                    color = colors.secondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.honest_disclaimer),
                    style = EditorialType.hint,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        item(key = "month_selector") {
            CenteredEditorialColumn {
                MonthSelectorRow(
                    monthLabel = monthLabel,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        if (!uiState.hasAnyTransactions) {
            item(key = "empty_ledger") {
                CenteredEditorialColumn {
                    EmptyStateCard(
                        eyebrow = stringResource(R.string.dashboard_empty_eyebrow),
                        title = stringResource(R.string.dashboard_empty_title),
                        body = stringResource(R.string.dashboard_empty_body),
                        bullets = listOf(
                            stringResource(R.string.dashboard_empty_bullet_1),
                            stringResource(R.string.dashboard_empty_bullet_2),
                            stringResource(R.string.dashboard_empty_bullet_3)
                        ),
                        primaryActionLabel = stringResource(R.string.action_add_first_entry),
                        onPrimaryAction = onAddEntry
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ExamplePromptCard(
                        label = stringResource(R.string.dashboard_tip_budget_label),
                        body = stringResource(R.string.dashboard_tip_budget_body),
                        ctaText = stringResource(R.string.dashboard_tip_budget_cta),
                        onClick = onNavigateToBudgets
                    )
                }
            }
        } else {
            item(key = "stats") {
                CenteredEditorialColumn {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useTwoColumns = maxWidth >= 320.dp
                        if (useTwoColumns) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StatSummaryCard(
                                    eyebrow = stringResource(R.string.dashboard_total_income),
                                    amountMinor = uiState.totals.incomeMinor,
                                    currencySymbol = settings.currencySymbol,
                                    type = TransactionType.INCOME,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                StatSummaryCard(
                                    eyebrow = stringResource(R.string.dashboard_total_expenses),
                                    amountMinor = uiState.totals.expenseMinor,
                                    currencySymbol = settings.currencySymbol,
                                    type = TransactionType.EXPENSE,
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StatSummaryCard(
                                    eyebrow = stringResource(R.string.dashboard_total_income),
                                    amountMinor = uiState.totals.incomeMinor,
                                    currencySymbol = settings.currencySymbol,
                                    type = TransactionType.INCOME
                                )
                                StatSummaryCard(
                                    eyebrow = stringResource(R.string.dashboard_total_expenses),
                                    amountMinor = uiState.totals.expenseMinor,
                                    currencySymbol = settings.currencySymbol,
                                    type = TransactionType.EXPENSE
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    StatSummaryCard(
                        eyebrow = stringResource(R.string.dashboard_net_balance),
                        amountMinor = uiState.totals.netMinor,
                        currencySymbol = settings.currencySymbol,
                        type = null
                    )
                    if (!uiState.hasTransactionsInMonth) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.dashboard_no_records_month, monthLabel),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            item(key = "budget_card") {
                CenteredEditorialColumn {
                    DashboardBudgetCard(
                        uiState = uiState,
                        currencySymbol = settings.currencySymbol,
                        onNavigateToBudgets = onNavigateToBudgets
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            item(key = "trend_chart") {
                CenteredEditorialColumn {
                    PaperCard {
                        Text(
                            text = stringResource(R.string.dashboard_trend_title),
                            style = EditorialType.sectionTitleH3,
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.dashboard_trend_subtitle),
                            style = EditorialType.secondary,
                            color = colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        MonthlyTrendBarChart(
                            points = uiState.trendPoints,
                            currencySymbol = settings.currencySymbol,
                            selectedMonth = uiState.selectedTrendMonth,
                            onSelectMonth = onSelectTrendMonth
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            item(key = "recent_transactions") {
                CenteredEditorialColumn {
                    SectionHeader(
                        eyebrow = stringResource(R.string.dashboard_recent_eyebrow),
                        title = stringResource(R.string.dashboard_recent_title),
                        trailing = {
                            TextButton(
                                onClick = onViewAllTransactions,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.action_view_all),
                                    style = EditorialType.button,
                                    color = colors.brass
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PaperCard(
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        uiState.recentTransactions.forEachIndexed { index, item ->
                            TransactionRow(
                                item = item,
                                currencySymbol = settings.currencySymbol,
                                onClick = { onEditTransaction(item.transaction.id) },
                                onLongClick = { pendingDeleteTx = item },
                                showDate = true,
                                showDivider = index < uiState.recentTransactions.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteTx?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.dialog_delete_tx_title),
            body = stringResource(R.string.dialog_delete_tx_body),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                onDeleteTransaction(target.transaction.id)
                pendingDeleteTx = null
            },
            onDismiss = { pendingDeleteTx = null }
        )
    }
}

@Composable
private fun StatSummaryCard(
    eyebrow: String,
    amountMinor: Long,
    currencySymbol: String,
    type: TransactionType?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = FinanceFlowTheme.colors
    PaperCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = if (compact) 12.dp else 16.dp, vertical = 16.dp)
    ) {
        EyebrowLabel(text = eyebrow, color = colors.mutedText)
        Spacer(modifier = Modifier.height(8.dp))
        MoneyText(
            amountMinor = amountMinor,
            currencySymbol = currencySymbol,
            type = type,
            style = EditorialType.statFigure,
            showArrow = type != null || amountMinor != 0L,
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(
                minFontSize = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp),
                maxFontSize = EditorialType.statFigure.fontSize
            )
        )
    }
}

@Composable
private fun DashboardBudgetCard(
    uiState: DashboardUiState,
    currencySymbol: String,
    onNavigateToBudgets: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val summary = uiState.budgetSummary

    PaperCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            EyebrowLabel(
                text = stringResource(R.string.dashboard_budget_eyebrow),
                color = colors.mutedText
            )
            if (summary != null) {
                BudgetStatusPlaque(
                    status = summary.status,
                    overByFormatted = MoneyUtils.formatMinor(summary.overByMinor, currencySymbol)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (summary == null) {
            Text(
                text = stringResource(R.string.dashboard_no_budget),
                style = EditorialType.body,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(12.dp))
            EditorialSecondaryButton(
                text = stringResource(R.string.action_add_budget),
                onClick = onNavigateToBudgets,
                textColor = colors.brass
            )
        } else {
            val remainingLabel = if (summary.status == BudgetStatus.OVER_BUDGET) {
                stringResource(R.string.dashboard_budget_over_label)
            } else {
                stringResource(R.string.dashboard_budget_remaining_label)
            }
            val remainingValue = if (summary.status == BudgetStatus.OVER_BUDGET) {
                summary.overByMinor
            } else {
                summary.remainingMinor
            }
            val remainingColor = when (summary.status) {
                BudgetStatus.ON_TRACK -> colors.okFg
                BudgetStatus.NEAR_LIMIT -> colors.cautionFg
                BudgetStatus.OVER_BUDGET -> colors.dangerFg
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.dashboard_budget_limit_label),
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )
                    Text(
                        text = MoneyUtils.formatMinor(summary.limitMinor, currencySymbol),
                        style = EditorialType.secondaryMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.dashboard_budget_spent_label),
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )
                    Text(
                        text = MoneyUtils.formatMinor(summary.spentMinor, currencySymbol),
                        style = EditorialType.secondaryMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(
                        text = remainingLabel,
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )
                    Text(
                        text = MoneyUtils.formatMinor(remainingValue, currencySymbol),
                        style = EditorialType.secondaryMedium,
                        color = remainingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            BudgetProgressBar(
                fraction = summary.progressFraction,
                status = summary.status
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.budgets_used_percent,
                        DateUtils.formatPercentTenths(summary.percentTenths)
                    ),
                    style = EditorialType.mono,
                    color = colors.mutedText
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onNavigateToBudgets,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_edit_budget),
                        style = EditorialType.button,
                        color = colors.brass
                    )
                }
            }
        }
    }
}
