package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.DateRangePreset
import com.financeflow.app.data.model.SortOrder
import com.financeflow.app.data.model.TransactionTab
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.data.repository.FinanceRepository
import com.financeflow.app.util.AmountValidationResult
import com.financeflow.app.util.DateUtils
import com.financeflow.app.util.FinanceCalculator
import com.financeflow.app.util.MoneyUtils
import com.financeflow.app.util.TransactionFilterCriteria
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class TransactionFiltersState(
    val tab: TransactionTab = TransactionTab.ALL,
    val datePreset: DateRangePreset = DateRangePreset.ALL_TIME,
    val customStartEpochDay: Long? = null,
    val customEndEpochDay: Long? = null,
    val selectedCategoryIds: Set<Long> = emptySet(),
    val minAmountMinor: Long? = null,
    val maxAmountMinor: Long? = null,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST
) {
    val hasActiveSheetFilters: Boolean
        get() = datePreset != DateRangePreset.ALL_TIME ||
            selectedCategoryIds.isNotEmpty() ||
            minAmountMinor != null ||
            maxAmountMinor != null
}

data class TransactionsUiState(
    val filters: TransactionFiltersState = TransactionFiltersState(),
    val categories: List<CategoryEntity> = emptyList(),
    val groupedTransactions: Map<Long, List<TransactionWithCategory>> = emptyMap(),
    val filteredCount: Int = 0,
    val filteredTotalMinor: Long = 0L,
    val totalIsSignedNet: Boolean = true,
    val hasAnyTransactions: Boolean = false
)

sealed interface FilterApplyResult {
    data object Applied : FilterApplyResult
    data object InvalidAmountRange : FilterApplyResult
    data object InvalidDateOrder : FilterApplyResult
}

class TransactionsViewModel(
    private val financeRepository: FinanceRepository,
    private val selectedMonthFlow: StateFlow<YearMonth>
) : ViewModel() {

    private val filtersState = MutableStateFlow(TransactionFiltersState())

    val uiState: StateFlow<TransactionsUiState> = combine(
        financeRepository.observeAllTransactions(),
        financeRepository.observeAllCategories(),
        filtersState,
        selectedMonthFlow
    ) { allTransactions, categories, filters, refMonth ->
        val typeFilter = when (filters.tab) {
            TransactionTab.ALL -> null
            TransactionTab.INCOME -> TransactionType.INCOME
            TransactionTab.EXPENSES -> TransactionType.EXPENSE
        }

        val (startDay, endDay) = DateUtils.resolveDateRange(
            preset = filters.datePreset,
            referenceMonth = refMonth,
            customStartEpochDay = filters.customStartEpochDay,
            customEndEpochDay = filters.customEndEpochDay
        )

        val criteria = TransactionFilterCriteria(
            type = typeFilter,
            startEpochDay = startDay,
            endEpochDay = endDay,
            categoryIds = filters.selectedCategoryIds,
            minAmountMinor = filters.minAmountMinor,
            maxAmountMinor = filters.maxAmountMinor,
            sortOrder = filters.sortOrder
        )

        val filtered = FinanceCalculator.filterTransactions(allTransactions, criteria)
        val totals = FinanceCalculator.calculateTotals(filtered)
        val (displayTotal, isNet) = when (filters.tab) {
            TransactionTab.ALL -> totals.netMinor to true
            TransactionTab.INCOME -> totals.incomeMinor to false
            TransactionTab.EXPENSES -> totals.expenseMinor to false
        }

        // Preserve sort order inside date-grouped map when sorting by date; keep flat single group for amount sorts.
        val grouped = when (filters.sortOrder) {
            SortOrder.NEWEST_FIRST, SortOrder.OLDEST_FIRST -> {
                filtered.groupBy { it.transaction.dateEpochDay }
            }
            SortOrder.HIGHEST_AMOUNT, SortOrder.LOWEST_AMOUNT -> {
                if (filtered.isEmpty()) emptyMap() else mapOf(-1L to filtered)
            }
        }

        TransactionsUiState(
            filters = filters,
            categories = categories,
            groupedTransactions = grouped,
            filteredCount = filtered.size,
            filteredTotalMinor = displayTotal,
            totalIsSignedNet = isNet,
            hasAnyTransactions = allTransactions.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState()
    )

    fun setTab(tab: TransactionTab) {
        filtersState.update { it.copy(tab = tab) }
    }

    fun setSortOrder(order: SortOrder) {
        filtersState.update { it.copy(sortOrder = order) }
    }

    fun applyFilters(
        datePreset: DateRangePreset,
        customStartEpochDay: Long?,
        customEndEpochDay: Long?,
        selectedCategoryIds: Set<Long>,
        minAmountText: String,
        maxAmountText: String
    ): FilterApplyResult {
        if (datePreset == DateRangePreset.CUSTOM &&
            customStartEpochDay != null &&
            customEndEpochDay != null &&
            customStartEpochDay > customEndEpochDay
        ) {
            return FilterApplyResult.InvalidDateOrder
        }

        val minMinor = parseOptionalMinor(minAmountText)
        if (minAmountText.isNotBlank() && minMinor == null) {
            return FilterApplyResult.InvalidAmountRange
        }
        val maxMinor = parseOptionalMinor(maxAmountText)
        if (maxAmountText.isNotBlank() && maxMinor == null) {
            return FilterApplyResult.InvalidAmountRange
        }
        if (minMinor != null && maxMinor != null && minMinor > maxMinor) {
            return FilterApplyResult.InvalidAmountRange
        }

        filtersState.update {
            it.copy(
                datePreset = datePreset,
                customStartEpochDay = if (datePreset == DateRangePreset.CUSTOM) customStartEpochDay else null,
                customEndEpochDay = if (datePreset == DateRangePreset.CUSTOM) customEndEpochDay else null,
                selectedCategoryIds = selectedCategoryIds,
                minAmountMinor = minMinor,
                maxAmountMinor = maxMinor
            )
        }
        return FilterApplyResult.Applied
    }

    private fun parseOptionalMinor(text: String): Long? {
        if (text.isBlank()) return null
        return when (val result = MoneyUtils.parseAmountToMinor(text)) {
            is AmountValidationResult.Valid -> result.amountMinor
            else -> null
        }
    }

    fun clearDateFilter() {
        filtersState.update {
            it.copy(
                datePreset = DateRangePreset.ALL_TIME,
                customStartEpochDay = null,
                customEndEpochDay = null
            )
        }
    }

    fun removeCategoryFilter(categoryId: Long) {
        filtersState.update {
            it.copy(selectedCategoryIds = it.selectedCategoryIds - categoryId)
        }
    }

    fun clearAmountFilter() {
        filtersState.update {
            it.copy(minAmountMinor = null, maxAmountMinor = null)
        }
    }

    fun clearAllFilters() {
        filtersState.update {
            TransactionFiltersState(
                tab = it.tab,
                sortOrder = it.sortOrder
            )
        }
    }

    fun applySummaryNavigationFilter(
        categoryId: Long,
        type: TransactionType,
        allTime: Boolean,
        yearMonth: YearMonth
    ) {
        val (start, end) = if (allTime) {
            null to null
        } else {
            DateUtils.yearMonthRange(yearMonth)
        }
        filtersState.value = TransactionFiltersState(
            tab = if (type == TransactionType.INCOME) TransactionTab.INCOME else TransactionTab.EXPENSES,
            datePreset = if (allTime) DateRangePreset.ALL_TIME else DateRangePreset.CUSTOM,
            customStartEpochDay = start,
            customEndEpochDay = end,
            selectedCategoryIds = setOf(categoryId),
            sortOrder = SortOrder.NEWEST_FIRST
        )
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            financeRepository.deleteTransaction(id)
        }
    }
}
