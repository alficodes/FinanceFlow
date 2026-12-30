package com.financeflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financeflow.app.R
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.CurrencyOption
import com.financeflow.app.ui.components.BudgetProgressBar
import com.financeflow.app.ui.components.BudgetStatusPlaque
import com.financeflow.app.ui.components.CategoryIconTile
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.ConfirmActionDialog
import com.financeflow.app.ui.components.EditorialChip
import com.financeflow.app.ui.components.EditorialDialog
import com.financeflow.app.ui.components.EditorialPrimaryButton
import com.financeflow.app.ui.components.EditorialSecondaryButton
import com.financeflow.app.ui.components.EmptyStateCard
import com.financeflow.app.ui.components.EntryCurrencySelector
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.MonthSelectorRow
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SectionHeader
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.AmountValidationResult
import com.financeflow.app.util.BudgetStatus
import com.financeflow.app.util.CategoryIcons
import com.financeflow.app.util.CurrencyConverter
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.RateValidationResult
import com.financeflow.app.viewmodel.BudgetsMessage
import com.financeflow.app.viewmodel.BudgetsUiState
import com.financeflow.app.viewmodel.CategoryBudgetItem
import com.financeflow.app.viewmodel.RateError

@Composable
fun BudgetsScreen(
    uiState: BudgetsUiState,
    settings: AppSettings,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveOverallBudget: (Long) -> Unit,
    onDeleteOverallBudget: () -> Unit,
    onSaveCategoryBudget: (categoryId: Long, limitMinor: Long) -> Unit,
    onDeleteCategoryBudget: (categoryId: Long) -> Unit,
    onCopyFromLastMonth: (overwrite: Boolean) -> Unit,
    onDismissCopyOverwrite: () -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    val monthLabel = DateUtils.formatMonthHeader(uiState.selectedMonth, settings.monthFormat)
    val prevMonthLabel = DateUtils.formatMonthHeader(uiState.selectedMonth.minusMonths(1), settings.monthFormat)

    var overallDialogVisible by remember { mutableStateOf(false) }
    var deleteOverallDialogVisible by remember { mutableStateOf(false) }
    var addCategoryBudgetVisible by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategoryBudgetItem?>(null) }
    var deletingCategoryBudget by remember { mutableStateOf<CategoryBudgetItem?>(null) }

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
                Text(
                    text = stringResource(R.string.budgets_title),
                    style = EditorialType.screenTitleH2,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.budgets_subtitle),
                    style = EditorialType.secondary,
                    color = colors.secondaryText
                )
                Spacer(modifier = Modifier.height(18.dp))

                MonthSelectorRow(
                    monthLabel = monthLabel,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
                Spacer(modifier = Modifier.height(12.dp))

                EditorialChip(
                    label = stringResource(R.string.action_copy_last_month),
                    selected = false,
                    onClick = { onCopyFromLastMonth(false) },
                    leadingIcon = Icons.Outlined.ContentCopy,
                    leadingTint = colors.brass
                )

                uiState.message?.let { msg ->
                    Spacer(modifier = Modifier.height(12.dp))
                    val bannerText = when (msg) {
                        is BudgetsMessage.CopiedFromPrevious -> stringResource(
                            R.string.budgets_copied_message,
                            DateUtils.formatMonthHeader(msg.previousMonth, settings.monthFormat)
                        )
                        is BudgetsMessage.NoPreviousBudget -> stringResource(
                            R.string.budgets_no_last_month,
                            DateUtils.formatMonthHeader(msg.previousMonth, settings.monthFormat)
                        )
                    }
                    val isInfo = msg is BudgetsMessage.CopiedFromPrevious
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isInfo) colors.okBg else colors.cautionBg)
                            .border(
                                1.dp,
                                (if (isInfo) colors.okFg else colors.cautionFg).copy(alpha = 0.25f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = bannerText,
                            style = EditorialType.hint,
                            color = if (isInfo) colors.okFg else colors.cautionFg,
                            modifier = Modifier.weight(1f)
                        )
                        EditorialSecondaryButton(
                            text = stringResource(R.string.cd_close),
                            onClick = onConsumeMessage,
                            showBorder = false,
                            textColor = if (isInfo) colors.okFg else colors.cautionFg
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        if (!uiState.hasAnyBudget && uiState.unbudgetedSpending.isEmpty()) {
            item(key = "empty_budgets") {
                CenteredEditorialColumn {
                    EmptyStateCard(
                        eyebrow = stringResource(R.string.budgets_overall_eyebrow),
                        title = stringResource(R.string.budgets_empty_title, monthLabel),
                        body = stringResource(R.string.budgets_empty_body),
                        primaryActionLabel = stringResource(R.string.action_add_budget),
                        onPrimaryAction = { overallDialogVisible = true },
                        secondaryActionLabel = stringResource(R.string.action_add_category_budget),
                        onSecondaryAction = { addCategoryBudgetVisible = true }
                    )
                }
            }
        } else {
            item(key = "overall_budget") {
                CenteredEditorialColumn {
                    PaperCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EyebrowLabel(
                                text = stringResource(R.string.budgets_overall_eyebrow),
                                color = colors.brass
                            )
                            uiState.overallBudget?.let { overall ->
                                BudgetStatusPlaque(
                                    status = overall.status,
                                    overByFormatted = MoneyUtils.formatMinor(
                                        overall.overByMinor,
                                        settings.currencySymbol
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val overall = uiState.overallBudget
                        if (overall == null) {
                            Text(
                                text = stringResource(R.string.dashboard_no_budget),
                                style = EditorialType.body,
                                color = colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            EditorialPrimaryButton(
                                text = stringResource(R.string.action_add_budget),
                                onClick = { overallDialogVisible = true }
                            )
                        } else {
                            val remainingColor = when (overall.status) {
                                BudgetStatus.ON_TRACK -> colors.okFg
                                BudgetStatus.NEAR_LIMIT -> colors.cautionFg
                                BudgetStatus.OVER_BUDGET -> colors.dangerFg
                            }
                            Text(
                                text = MoneyUtils.formatMinor(overall.limitMinor, settings.currencySymbol),
                                style = EditorialType.screenTitleH2,
                                color = colors.ink
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.dashboard_budget_spent_label),
                                        style = EditorialType.hint,
                                        color = colors.mutedText
                                    )
                                    Text(
                                        text = MoneyUtils.formatMinor(overall.spentMinor, settings.currencySymbol),
                                        style = EditorialType.secondaryMedium,
                                        color = colors.ink
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(
                                            if (overall.status == BudgetStatus.OVER_BUDGET) {
                                                R.string.dashboard_budget_over_label
                                            } else {
                                                R.string.dashboard_budget_remaining_label
                                            }
                                        ),
                                        style = EditorialType.hint,
                                        color = colors.mutedText
                                    )
                                    Text(
                                        text = MoneyUtils.formatMinor(
                                            if (overall.status == BudgetStatus.OVER_BUDGET) {
                                                overall.overByMinor
                                            } else {
                                                overall.remainingMinor
                                            },
                                            settings.currencySymbol
                                        ),
                                        style = EditorialType.secondaryMedium,
                                        color = remainingColor
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            BudgetProgressBar(
                                fraction = overall.progressFraction,
                                status = overall.status,
                                height = 6.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.budgets_used_percent,
                                    DateUtils.formatPercentTenths(overall.percentTenths)
                                ),
                                style = EditorialType.mono,
                                color = colors.mutedText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EditorialSecondaryButton(
                                    text = stringResource(R.string.action_edit_budget),
                                    onClick = { overallDialogVisible = true },
                                    textColor = colors.brass
                                )
                                EditorialSecondaryButton(
                                    text = stringResource(R.string.budgets_delete_overall_action),
                                    onClick = { deleteOverallDialogVisible = true },
                                    textColor = colors.dangerFg,
                                    showBorder = false
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.budgets_formula_helper),
                        style = EditorialType.hint,
                        color = colors.mutedText
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            item(key = "cat_section_header") {
                CenteredEditorialColumn {
                    SectionHeader(
                        eyebrow = stringResource(R.string.budgets_category_eyebrow),
                        title = stringResource(R.string.budgets_category_section),
                        trailing = {
                            if (uiState.unassignedExpenseCategories.isNotEmpty()) {
                                EditorialChip(
                                    label = stringResource(R.string.action_add_category_budget),
                                    selected = false,
                                    onClick = { addCategoryBudgetVisible = true },
                                    leadingIcon = Icons.Outlined.Add,
                                    leadingTint = colors.brass
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            items(
                items = uiState.categoryBudgets,
                key = { "cb_${it.category.id}" }
            ) { item ->
                CenteredEditorialColumn {
                    CategoryBudgetCard(
                        item = item,
                        currencySymbol = settings.currencySymbol,
                        onEdit = { editingCategoryBudget = item },
                        onDelete = { deletingCategoryBudget = item }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (uiState.unbudgetedSpending.isNotEmpty()) {
                item(key = "unbudgeted_header") {
                    CenteredEditorialColumn {
                        Spacer(modifier = Modifier.height(16.dp))
                        SectionHeader(
                            eyebrow = stringResource(R.string.dashboard_total_expenses),
                            title = stringResource(R.string.budgets_unbudgeted_section),
                            subtitle = stringResource(R.string.budgets_unbudgeted_subtitle)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        PaperCard(
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            uiState.unbudgetedSpending.forEachIndexed { index, unb ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CategoryIconTile(
                                        iconKey = unb.category.iconKey,
                                        colorHex = unb.category.colorHex
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = unb.category.name,
                                            style = EditorialType.bodyMedium,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (unb.entryCount == 1) {
                                                stringResource(R.string.summary_entries_singular, 1)
                                            } else {
                                                stringResource(R.string.summary_entries_plural, unb.entryCount)
                                            },
                                            style = EditorialType.hint,
                                            color = colors.mutedText
                                        )
                                    }
                                    Text(
                                        text = MoneyUtils.formatMinor(unb.spentMinor, settings.currencySymbol),
                                        style = EditorialType.bodyMedium,
                                        color = colors.dangerFg
                                    )
                                }
                                if (index < uiState.unbudgetedSpending.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (overallDialogVisible) {
        BudgetAmountDialog(
            title = stringResource(R.string.budgets_dialog_overall_title),
            currencySymbol = settings.currencySymbol,
            initialAmountMinor = uiState.overallBudget?.limitMinor,
            overallLimitForWarning = null,
            onDismiss = { overallDialogVisible = false },
            onSave = { minor ->
                onSaveOverallBudget(minor)
                overallDialogVisible = false
            }
        )
    }

    if (deleteOverallDialogVisible) {
        ConfirmActionDialog(
            title = stringResource(R.string.budgets_delete_overall_title),
            body = stringResource(R.string.budgets_delete_overall_body, monthLabel),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                onDeleteOverallBudget()
                deleteOverallDialogVisible = false
            },
            onDismiss = { deleteOverallDialogVisible = false }
        )
    }

    if (addCategoryBudgetVisible) {
        CategoryBudgetPickerDialog(
            categories = uiState.unassignedExpenseCategories,
            currencySymbol = settings.currencySymbol,
            overallLimitMinor = uiState.overallBudget?.limitMinor,
            onDismiss = { addCategoryBudgetVisible = false },
            onSave = { catId, limitMinor ->
                onSaveCategoryBudget(catId, limitMinor)
                addCategoryBudgetVisible = false
            }
        )
    }

    editingCategoryBudget?.let { target ->
        BudgetAmountDialog(
            title = "${stringResource(R.string.budgets_dialog_category_edit_title)}: ${target.category.name}",
            currencySymbol = settings.currencySymbol,
            initialAmountMinor = target.summary.limitMinor,
            overallLimitForWarning = uiState.overallBudget?.limitMinor,
            onDismiss = { editingCategoryBudget = null },
            onSave = { minor ->
                onSaveCategoryBudget(target.category.id, minor)
                editingCategoryBudget = null
            }
        )
    }

    deletingCategoryBudget?.let { target ->
        ConfirmActionDialog(
            title = stringResource(R.string.budgets_delete_category_title),
            body = stringResource(R.string.budgets_delete_category_body, target.category.name, monthLabel),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                onDeleteCategoryBudget(target.category.id)
                deletingCategoryBudget = null
            },
            onDismiss = { deletingCategoryBudget = null }
        )
    }

    if (uiState.copyOverwritePromptVisible) {
        ConfirmActionDialog(
            title = stringResource(R.string.budgets_copy_overwrite_title),
            body = stringResource(R.string.budgets_copy_overwrite_body, monthLabel, prevMonthLabel),
            confirmLabel = stringResource(R.string.action_replace),
            onConfirm = { onCopyFromLastMonth(true) },
            onDismiss = onDismissCopyOverwrite
        )
    }
}

@Composable
private fun CategoryBudgetCard(
    item: CategoryBudgetItem,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val summary = item.summary
    val statusColor = when (summary.status) {
        BudgetStatus.ON_TRACK -> colors.okFg
        BudgetStatus.NEAR_LIMIT -> colors.cautionFg
        BudgetStatus.OVER_BUDGET -> colors.dangerFg
    }

    PaperCard(contentPadding = PaddingValues(16.dp)) {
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
                Text(
                    text = item.category.name,
                    style = EditorialType.bodyMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${MoneyUtils.formatMinor(summary.spentMinor, currencySymbol)} / ${MoneyUtils.formatMinor(summary.limitMinor, currencySymbol)}",
                    style = EditorialType.mono,
                    color = colors.mutedText
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.cd_edit),
                    tint = colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = colors.dangerFg,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        BudgetProgressBar(fraction = summary.progressFraction, status = summary.status)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (summary.status == BudgetStatus.OVER_BUDGET) {
                    "${stringResource(R.string.dashboard_budget_over_label)} ${MoneyUtils.formatMinor(summary.overByMinor, currencySymbol)}"
                } else {
                    "${stringResource(R.string.dashboard_budget_remaining_label)} ${MoneyUtils.formatMinor(summary.remainingMinor, currencySymbol)}"
                },
                style = EditorialType.hint,
                color = statusColor
            )
            Text(
                text = stringResource(
                    R.string.budgets_used_percent,
                    DateUtils.formatPercentTenths(summary.percentTenths)
                ),
                style = EditorialType.mono,
                color = colors.mutedText
            )
        }
        if (item.isAboveOverallLimit) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.budgets_above_overall_warning),
                style = EditorialType.hint,
                color = colors.warningFg
            )
        }
    }
}

@Composable
private fun BudgetAmountDialog(
    title: String,
    currencySymbol: String,
    initialAmountMinor: Long?,
    overallLimitForWarning: Long?,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val baseCurrency = CurrencyOption.fromSymbol(currencySymbol)
    var entryCurrency by remember(baseCurrency) { mutableStateOf(baseCurrency) }
    var rateInput by remember(baseCurrency, entryCurrency) {
        mutableStateOf(
            CurrencyConverter.formatRate(
                CurrencyConverter.defaultQuote(entryCurrency, baseCurrency).rate
            )
        )
    }
    var rateError by remember(baseCurrency, entryCurrency) { mutableStateOf<RateError?>(null) }
    var input by remember(initialAmountMinor) {
        mutableStateOf(initialAmountMinor?.let { MoneyUtils.formatMinorForInput(it) }.orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val invalidErr = stringResource(R.string.error_amount_invalid)
    val decimalErr = stringResource(R.string.error_amount_decimals)
    val tooLargeErr = stringResource(R.string.error_amount_too_large)

    val parsedAmount = (MoneyUtils.parseAmountToMinor(input) as? AmountValidationResult.Valid)?.amountMinor
    val needsConversion = entryCurrency != baseCurrency
    val inverted = CurrencyConverter.shouldInvert(entryCurrency, baseCurrency)
    val parsedRate = if (needsConversion) {
        (CurrencyConverter.parseRate(rateInput) as? RateValidationResult.Valid)?.rate
    } else {
        java.math.BigDecimal.ONE
    }
    val convertedMinor = if (needsConversion && parsedAmount != null && parsedRate != null) {
        CurrencyConverter.convertMinor(parsedAmount, parsedRate, isInverted = inverted, minMinor = 1L)
    } else {
        null
    }
    val effectiveMinor = if (needsConversion) convertedMinor else parsedAmount
    val showWarning = overallLimitForWarning != null && effectiveMinor != null && effectiveMinor > overallLimitForWarning

    EditorialDialog(onDismissRequest = onDismiss) {
        Text(
            text = title,
            style = EditorialType.sectionTitleH3,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(14.dp))
        EyebrowLabel(text = stringResource(R.string.entry_amount_label))
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                errorText = null
            },
            prefix = { Text("\u2066${entryCurrency.symbol}\u2069", style = EditorialType.bodyMedium, color = colors.brass) },
            singleLine = true,
            isError = errorText != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.brass,
                unfocusedBorderColor = colors.hairline,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                errorBorderColor = colors.dangerFg
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (errorText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = errorText!!, style = EditorialType.hint, color = colors.dangerFg)
        }
        Spacer(modifier = Modifier.height(12.dp))
        EntryCurrencySelector(
            baseCurrency = baseCurrency,
            selectedCurrency = entryCurrency,
            rateInput = rateInput,
            rateError = rateError,
            convertedPreviewMinor = convertedMinor,
            onSelectCurrency = { entryCurrency = it },
            onRateChanged = {
                rateInput = it
                rateError = null
            },
            onResetRate = {
                rateInput = CurrencyConverter.formatRate(
                    CurrencyConverter.defaultQuote(entryCurrency, baseCurrency).rate
                )
                rateError = null
            }
        )
        if (showWarning) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.budgets_above_overall_warning),
                style = EditorialType.hint,
                color = colors.warningFg
            )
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
                onClick = {
                    when (val result = MoneyUtils.parseAmountToMinor(input)) {
                        is AmountValidationResult.Valid -> {
                            if (needsConversion) {
                                when (val rateResult = CurrencyConverter.parseRate(rateInput)) {
                                    is RateValidationResult.Valid -> onSave(
                                        CurrencyConverter.convertMinor(
                                            result.amountMinor,
                                            rateResult.rate,
                                            isInverted = inverted,
                                            minMinor = 1L
                                        )
                                    )
                                    RateValidationResult.Invalid -> rateError = RateError.INVALID
                                    RateValidationResult.TooManyDecimals -> rateError = RateError.TOO_MANY_DECIMALS
                                }
                            } else {
                                onSave(result.amountMinor)
                            }
                        }
                        AmountValidationResult.EmptyOrInvalid -> errorText = invalidErr
                        AmountValidationResult.TooManyDecimals -> errorText = decimalErr
                        AmountValidationResult.TooLarge -> errorText = tooLargeErr
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBudgetPickerDialog(
    categories: List<CategoryEntity>,
    currencySymbol: String,
    overallLimitMinor: Long?,
    onDismiss: () -> Unit,
    onSave: (categoryId: Long, limitMinor: Long) -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val baseCurrency = CurrencyOption.fromSymbol(currencySymbol)
    var entryCurrency by remember(baseCurrency) { mutableStateOf(baseCurrency) }
    var rateInput by remember(baseCurrency, entryCurrency) {
        mutableStateOf(
            CurrencyConverter.formatRate(
                CurrencyConverter.defaultQuote(entryCurrency, baseCurrency).rate
            )
        )
    }
    var rateError by remember(baseCurrency, entryCurrency) { mutableStateOf<RateError?>(null) }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }
    var input by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val invalidErr = stringResource(R.string.error_amount_invalid)
    val decimalErr = stringResource(R.string.error_amount_decimals)
    val tooLargeErr = stringResource(R.string.error_amount_too_large)
    val catErr = stringResource(R.string.error_category_required)

    val parsedAmount = (MoneyUtils.parseAmountToMinor(input) as? AmountValidationResult.Valid)?.amountMinor
    val needsConversion = entryCurrency != baseCurrency
    val inverted = CurrencyConverter.shouldInvert(entryCurrency, baseCurrency)
    val parsedRate = if (needsConversion) {
        (CurrencyConverter.parseRate(rateInput) as? RateValidationResult.Valid)?.rate
    } else {
        java.math.BigDecimal.ONE
    }
    val convertedMinor = if (needsConversion && parsedAmount != null && parsedRate != null) {
        CurrencyConverter.convertMinor(parsedAmount, parsedRate, isInverted = inverted, minMinor = 1L)
    } else {
        null
    }
    val effectiveMinor = if (needsConversion) convertedMinor else parsedAmount
    val showWarning = overallLimitMinor != null && effectiveMinor != null && effectiveMinor > overallLimitMinor

    EditorialDialog(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(R.string.budgets_dialog_category_title),
            style = EditorialType.sectionTitleH3,
            color = colors.ink
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (categories.isEmpty()) {
            Text(
                text = stringResource(R.string.budgets_all_categories_assigned),
                style = EditorialType.secondary,
                color = colors.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                EditorialPrimaryButton(
                    text = stringResource(R.string.cd_close),
                    onClick = onDismiss
                )
            }
        } else {
            EyebrowLabel(text = stringResource(R.string.entry_category_label))
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    EditorialChip(
                        label = cat.name,
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = cat.id
                            errorText = null
                        },
                        leadingIcon = CategoryIcons.iconFor(cat.iconKey),
                        leadingTint = CategoryIcons.parseColor(cat.colorHex)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            EyebrowLabel(text = stringResource(R.string.entry_amount_label))
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                    errorText = null
                },
                prefix = { Text("\u2066${entryCurrency.symbol}\u2069", style = EditorialType.bodyMedium, color = colors.brass) },
                singleLine = true,
                isError = errorText != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brass,
                    unfocusedBorderColor = colors.hairline,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    errorBorderColor = colors.dangerFg
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (errorText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = errorText!!, style = EditorialType.hint, color = colors.dangerFg)
            }
            Spacer(modifier = Modifier.height(12.dp))
            EntryCurrencySelector(
                baseCurrency = baseCurrency,
                selectedCurrency = entryCurrency,
                rateInput = rateInput,
                rateError = rateError,
                convertedPreviewMinor = convertedMinor,
                onSelectCurrency = { entryCurrency = it },
                onRateChanged = {
                    rateInput = it
                    rateError = null
                },
                onResetRate = {
                    rateInput = CurrencyConverter.formatRate(
                        CurrencyConverter.defaultQuote(entryCurrency, baseCurrency).rate
                    )
                    rateError = null
                }
            )
            if (showWarning) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.budgets_above_overall_warning),
                    style = EditorialType.hint,
                    color = colors.warningFg
                )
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
                    onClick = {
                        val catId = selectedCategoryId
                        if (catId == null) {
                            errorText = catErr
                            return@EditorialPrimaryButton
                        }
                        when (val result = MoneyUtils.parseAmountToMinor(input)) {
                            is AmountValidationResult.Valid -> {
                                if (needsConversion) {
                                    when (val rateResult = CurrencyConverter.parseRate(rateInput)) {
                                        is RateValidationResult.Valid -> onSave(
                                            catId,
                                            CurrencyConverter.convertMinor(
                                                result.amountMinor,
                                                rateResult.rate,
                                                isInverted = inverted,
                                                minMinor = 1L
                                            )
                                        )
                                        RateValidationResult.Invalid -> rateError = RateError.INVALID
                                        RateValidationResult.TooManyDecimals -> rateError = RateError.TOO_MANY_DECIMALS
                                    }
                                } else {
                                    onSave(catId, result.amountMinor)
                                }
                            }
                            AmountValidationResult.EmptyOrInvalid -> errorText = invalidErr
                            AmountValidationResult.TooManyDecimals -> errorText = decimalErr
                            AmountValidationResult.TooLarge -> errorText = tooLargeErr
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
