package com.financeflow.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.AppSettings
import com.financeflow.app.data.model.DateRangePreset
import com.financeflow.app.data.model.SortOrder
import com.financeflow.app.data.model.TransactionTab
import com.financeflow.app.ui.components.CenteredEditorialColumn
import com.financeflow.app.ui.components.ConfirmActionDialog
import com.financeflow.app.ui.components.EditorialChip
import com.financeflow.app.ui.components.EditorialPrimaryButton
import com.financeflow.app.ui.components.EditorialSecondaryButton
import com.financeflow.app.ui.components.EmptyStateCard
import com.financeflow.app.ui.components.EyebrowLabel
import com.financeflow.app.ui.components.InsetWell
import com.financeflow.app.ui.components.PaperCard
import com.financeflow.app.ui.components.ScreenHorizontalPadding
import com.financeflow.app.ui.components.SegmentedPillTabs
import com.financeflow.app.ui.components.TransactionRow
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.util.CategoryIcons
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.viewmodel.FilterApplyResult
import com.financeflow.app.viewmodel.TransactionsUiState
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    settings: AppSettings,
    onTabSelected: (TransactionTab) -> Unit,
    onSortOrderSelected: (SortOrder) -> Unit,
    onApplyFilters: (
        datePreset: DateRangePreset,
        customStartEpochDay: Long?,
        customEndEpochDay: Long?,
        selectedCategoryIds: Set<Long>,
        minAmountText: String,
        maxAmountText: String
    ) -> FilterApplyResult,
    onClearDateFilter: () -> Unit,
    onRemoveCategoryFilter: (Long) -> Unit,
    onClearAmountFilter: () -> Unit,
    onClearAllFilters: () -> Unit,
    onAddEntry: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceFlowTheme.colors
    var filterSheetOpen by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var pendingDeleteTx by remember { mutableStateOf<TransactionWithCategory?>(null) }

    val recordWord = if (uiState.filteredCount == 1) {
        stringResource(R.string.tx_record_singular)
    } else {
        stringResource(R.string.tx_record_plural)
    }
    val totalFormatted = if (uiState.totalIsSignedNet) {
        MoneyUtils.formatSignedMinor(
            uiState.filteredTotalMinor,
            settings.currencySymbol,
            forceSignForPositive = false
        )
    } else {
        MoneyUtils.formatMinor(uiState.filteredTotalMinor, settings.currencySymbol)
    }

    val today = remember { LocalDate.now() }
    val todayLabel = stringResource(R.string.date_today)
    val yesterdayLabel = stringResource(R.string.date_yesterday)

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
        item(key = "header") {
            CenteredEditorialColumn {
                Text(
                    text = stringResource(R.string.tx_title),
                    style = EditorialType.screenTitleH2,
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.tx_count_summary,
                        uiState.filteredCount,
                        recordWord,
                        totalFormatted
                    ),
                    style = EditorialType.secondary,
                    color = colors.secondaryText
                )
                Spacer(modifier = Modifier.height(18.dp))

                SegmentedPillTabs(
                    options = listOf(
                        TransactionTab.ALL,
                        TransactionTab.INCOME,
                        TransactionTab.EXPENSES
                    ),
                    selectedOption = uiState.filters.tab,
                    labelProvider = { tab ->
                        when (tab) {
                            TransactionTab.ALL -> stringResource(R.string.tx_tab_all)
                            TransactionTab.INCOME -> stringResource(R.string.tx_tab_income)
                            TransactionTab.EXPENSES -> stringResource(R.string.tx_tab_expenses)
                        }
                    },
                    onOptionSelected = onTabSelected
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EditorialChip(
                        label = stringResource(R.string.tx_filters_button),
                        selected = uiState.filters.hasActiveSheetFilters,
                        onClick = { filterSheetOpen = true },
                        leadingIcon = Icons.Outlined.FilterList,
                        leadingTint = colors.brass
                    )

                    Box {
                        EditorialChip(
                            label = sortOrderLabel(uiState.filters.sortOrder),
                            selected = false,
                            onClick = { sortMenuExpanded = true },
                            leadingIcon = Icons.AutoMirrored.Outlined.Sort,
                            leadingTint = colors.mutedText
                        )
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = colors.cardPaper
                        ) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = sortOrderLabel(order),
                                            style = EditorialType.secondaryMedium,
                                            color = if (order == uiState.filters.sortOrder) {
                                                colors.brass
                                            } else {
                                                colors.ink
                                            }
                                        )
                                    },
                                    onClick = {
                                        onSortOrderSelected(order)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Active removable filter chips
                if (uiState.filters.hasActiveSheetFilters) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.filters.datePreset != DateRangePreset.ALL_TIME) {
                            val label = if (uiState.filters.datePreset == DateRangePreset.CUSTOM) {
                                val s = uiState.filters.customStartEpochDay?.let { DateUtils.formatTransactionDate(it) } ?: "…"
                                val e = uiState.filters.customEndEpochDay?.let { DateUtils.formatTransactionDate(it) } ?: "…"
                                "$s – $e"
                            } else {
                                presetLabel(uiState.filters.datePreset)
                            }
                            RemovableFilterChip(label = label, onRemove = onClearDateFilter)
                        }

                        uiState.filters.selectedCategoryIds.forEach { catId ->
                            val catName = uiState.categories.firstOrNull { it.id == catId }?.name
                            if (catName != null) {
                                RemovableFilterChip(
                                    label = catName,
                                    onRemove = { onRemoveCategoryFilter(catId) }
                                )
                            }
                        }

                        if (uiState.filters.minAmountMinor != null || uiState.filters.maxAmountMinor != null) {
                            val minStr = uiState.filters.minAmountMinor?.let {
                                MoneyUtils.formatMinor(it, settings.currencySymbol)
                            } ?: "0"
                            val maxStr = uiState.filters.maxAmountMinor?.let {
                                MoneyUtils.formatMinor(it, settings.currencySymbol)
                            } ?: "∞"
                            RemovableFilterChip(
                                label = "$minStr – $maxStr",
                                onRemove = onClearAmountFilter
                            )
                        }

                        TextButton(
                            onClick = onClearAllFilters,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear_all),
                                style = EditorialType.button,
                                color = colors.brass
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (uiState.groupedTransactions.isEmpty()) {
            item(key = "empty") {
                CenteredEditorialColumn {
                    when {
                        !uiState.hasAnyTransactions -> EmptyStateCard(
                            title = stringResource(R.string.tx_empty_no_data_title),
                            body = stringResource(R.string.tx_empty_no_data_body),
                            primaryActionLabel = stringResource(R.string.action_add_first_entry),
                            onPrimaryAction = onAddEntry
                        )
                        uiState.filters.hasActiveSheetFilters -> EmptyStateCard(
                            title = stringResource(R.string.tx_empty_filtered_title),
                            body = stringResource(R.string.tx_empty_filtered_body),
                            primaryActionLabel = stringResource(R.string.action_clear_filters),
                            onPrimaryAction = onClearAllFilters
                        )
                        uiState.filters.tab == TransactionTab.INCOME -> EmptyStateCard(
                            title = stringResource(R.string.tx_empty_income_title),
                            body = stringResource(R.string.tx_empty_income_body),
                            primaryActionLabel = stringResource(R.string.action_add_entry),
                            onPrimaryAction = onAddEntry
                        )
                        uiState.filters.tab == TransactionTab.EXPENSES -> EmptyStateCard(
                            title = stringResource(R.string.tx_empty_expense_title),
                            body = stringResource(R.string.tx_empty_expense_body),
                            primaryActionLabel = stringResource(R.string.action_add_entry),
                            onPrimaryAction = onAddEntry
                        )
                        else -> EmptyStateCard(
                            title = stringResource(R.string.tx_empty_filtered_title),
                            body = stringResource(R.string.tx_empty_filtered_body),
                            primaryActionLabel = stringResource(R.string.action_clear_filters),
                            onPrimaryAction = onClearAllFilters
                        )
                    }
                }
            }
        } else {
            uiState.groupedTransactions.forEach { (epochDayKey, entries) ->
                if (epochDayKey >= 0L) {
                    item(key = "date_$epochDayKey") {
                        CenteredEditorialColumn {
                            Spacer(modifier = Modifier.height(6.dp))
                            EyebrowLabel(
                                text = DateUtils.formatDateGroupHeader(
                                    epochDayKey,
                                    today,
                                    todayLabel,
                                    yesterdayLabel
                                ),
                                color = colors.mutedText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(thickness = 1.dp, color = colors.hairline)
                        }
                    }
                }

                itemsIndexed(
                    items = entries,
                    key = { _, item -> "tx_${item.transaction.id}" }
                ) { index, item ->
                    CenteredEditorialColumn {
                        SwipeableTransactionItem(
                            item = item,
                            currencySymbol = settings.currencySymbol,
                            showDate = epochDayKey < 0L,
                            showDivider = index < entries.lastIndex,
                            onEdit = { onEditTransaction(item.transaction.id) },
                            onRequestDelete = { pendingDeleteTx = item }
                        )
                    }
                }
                item(key = "gap_$epochDayKey") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }

    if (filterSheetOpen) {
        FilterBottomSheet(
            uiState = uiState,
            currencySymbol = settings.currencySymbol,
            onDismiss = { filterSheetOpen = false },
            onApply = { preset, start, end, cats, minText, maxText ->
                val result = onApplyFilters(preset, start, end, cats, minText, maxText)
                if (result is FilterApplyResult.Applied) {
                    filterSheetOpen = false
                }
                result
            },
            onReset = {
                onClearAllFilters()
                filterSheetOpen = false
            }
        )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionItem(
    item: TransactionWithCategory,
    currencySymbol: String,
    showDate: Boolean,
    showDivider: Boolean,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onRequestDelete()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.dangerBg)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = colors.dangerFg
                )
            }
        }
    ) {
        Box(modifier = Modifier.background(colors.pageBackground)) {
            TransactionRow(
                item = item,
                currencySymbol = currencySymbol,
                onClick = onEdit,
                onLongClick = onRequestDelete,
                showDate = showDate,
                showDivider = showDivider
            )
        }
    }
}

@Composable
private fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.brassSoft)
            .border(1.dp, colors.brass.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onRemove)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = EditorialType.hint,
            color = colors.brass,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_clear_filter),
            tint = colors.brass,
            modifier = Modifier.size(14.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterBottomSheet(
    uiState: TransactionsUiState,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onApply: (
        datePreset: DateRangePreset,
        customStartEpochDay: Long?,
        customEndEpochDay: Long?,
        selectedCategoryIds: Set<Long>,
        minAmountText: String,
        maxAmountText: String
    ) -> FilterApplyResult,
    onReset: () -> Unit
) {
    val colors = FinanceFlowTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draftPreset by remember(uiState.filters) { mutableStateOf(uiState.filters.datePreset) }
    var draftStart by remember(uiState.filters) { mutableStateOf(uiState.filters.customStartEpochDay) }
    var draftEnd by remember(uiState.filters) { mutableStateOf(uiState.filters.customEndEpochDay) }
    var draftCategories by remember(uiState.filters) { mutableStateOf(uiState.filters.selectedCategoryIds) }
    var draftMin by remember(uiState.filters) {
        mutableStateOf(uiState.filters.minAmountMinor?.let { MoneyUtils.formatMinorForInput(it) }.orEmpty())
    }
    var draftMax by remember(uiState.filters) {
        mutableStateOf(uiState.filters.maxAmountMinor?.let { MoneyUtils.formatMinorForInput(it) }.orEmpty())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var datePickerTarget by remember { mutableStateOf<String?>(null) } // "start" or "end"

    val invalidAmountErr = stringResource(R.string.filter_error_range)
    val invalidDateErr = stringResource(R.string.filter_error_date_order)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardPaper,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.filter_sheet_title),
                style = EditorialType.sectionTitleH3,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(16.dp))

            EyebrowLabel(text = stringResource(R.string.filter_date_range), color = colors.brass)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangePreset.entries.forEach { preset ->
                    EditorialChip(
                        label = presetLabel(preset),
                        selected = draftPreset == preset,
                        onClick = {
                            draftPreset = preset
                            errorMessage = null
                        }
                    )
                }
            }

            if (draftPreset == DateRangePreset.CUSTOM) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.filter_from_date),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        InsetWell(
                            modifier = Modifier.clickable { datePickerTarget = "start" },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = draftStart?.let { DateUtils.formatTransactionDate(it) } ?: "—",
                                style = EditorialType.mono,
                                color = colors.ink
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.filter_to_date),
                            style = EditorialType.hint,
                            color = colors.mutedText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        InsetWell(
                            modifier = Modifier.clickable { datePickerTarget = "end" },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = draftEnd?.let { DateUtils.formatTransactionDate(it) } ?: "—",
                                style = EditorialType.mono,
                                color = colors.ink
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            EyebrowLabel(text = stringResource(R.string.filter_categories), color = colors.brass)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.categories.forEach { cat: CategoryEntity ->
                    val isSelected = cat.id in draftCategories
                    EditorialChip(
                        label = cat.name,
                        selected = isSelected,
                        onClick = {
                            draftCategories = if (isSelected) {
                                draftCategories - cat.id
                            } else {
                                draftCategories + cat.id
                            }
                        },
                        leadingIcon = CategoryIcons.iconFor(cat.iconKey),
                        leadingTint = CategoryIcons.parseColor(cat.colorHex)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            EyebrowLabel(text = stringResource(R.string.filter_amount_range), color = colors.brass)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draftMin,
                    onValueChange = {
                        draftMin = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.filter_min_amount), style = EditorialType.hint) },
                    prefix = { Text(currencySymbol, style = EditorialType.secondary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brass,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draftMax,
                    onValueChange = {
                        draftMax = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.filter_max_amount), style = EditorialType.hint) },
                    prefix = { Text(currencySymbol, style = EditorialType.secondary) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brass,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    style = EditorialType.hint,
                    color = colors.dangerFg
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialSecondaryButton(
                    text = stringResource(R.string.action_reset),
                    onClick = onReset,
                    modifier = Modifier.weight(1f)
                )
                EditorialPrimaryButton(
                    text = stringResource(R.string.action_apply),
                    onClick = {
                        when (onApply(draftPreset, draftStart, draftEnd, draftCategories, draftMin, draftMax)) {
                            FilterApplyResult.Applied -> Unit
                            FilterApplyResult.InvalidAmountRange -> errorMessage = invalidAmountErr
                            FilterApplyResult.InvalidDateOrder -> errorMessage = invalidDateErr
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (datePickerTarget != null) {
        val initialDay = when (datePickerTarget) {
            "start" -> draftStart ?: LocalDate.now().withDayOfMonth(1).toEpochDay()
            else -> draftEnd ?: LocalDate.now().toEpochDay()
        }
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(initialDay)
        )
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            colors = DatePickerDefaults.colors(containerColor = colors.cardPaper),
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { millis ->
                            val picked = DateUtils.utcMillisToEpochDay(millis)
                            if (datePickerTarget == "start") draftStart = picked else draftEnd = picked
                            errorMessage = null
                        }
                        datePickerTarget = null
                    }
                ) {
                    Text(stringResource(R.string.action_apply), color = colors.brass)
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = colors.mutedText)
                }
            }
        ) {
            DatePicker(state = dpState)
        }
    }
}

@Composable
private fun sortOrderLabel(order: SortOrder): String = when (order) {
    SortOrder.NEWEST_FIRST -> stringResource(R.string.tx_sort_newest)
    SortOrder.OLDEST_FIRST -> stringResource(R.string.tx_sort_oldest)
    SortOrder.HIGHEST_AMOUNT -> stringResource(R.string.tx_sort_highest)
    SortOrder.LOWEST_AMOUNT -> stringResource(R.string.tx_sort_lowest)
}

@Composable
private fun presetLabel(preset: DateRangePreset): String = when (preset) {
    DateRangePreset.ALL_TIME -> stringResource(R.string.filter_preset_all)
    DateRangePreset.THIS_MONTH -> stringResource(R.string.filter_preset_this_month)
    DateRangePreset.LAST_MONTH -> stringResource(R.string.filter_preset_last_month)
    DateRangePreset.LAST_3_MONTHS -> stringResource(R.string.filter_preset_last_3_months)
    DateRangePreset.THIS_YEAR -> stringResource(R.string.filter_preset_this_year)
    DateRangePreset.CUSTOM -> stringResource(R.string.filter_preset_custom)
}
