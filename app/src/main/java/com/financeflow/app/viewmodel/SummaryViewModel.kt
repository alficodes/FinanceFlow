package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.data.repository.FinanceRepository
import com.financeflow.app.util.CategorySummaryItem
import com.financeflow.app.util.FinanceCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

data class SummaryUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val isAllTime: Boolean = false,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val totalMinor: Long = 0L,
    val totalEntryCount: Int = 0,
    val items: List<CategorySummaryItem> = emptyList(),
    val selectedCategoryId: Long? = null
)

class SummaryViewModel(
    financeRepository: FinanceRepository,
    private val selectedMonthFlow: StateFlow<YearMonth>
) : ViewModel() {

    private val isAllTimeFlow = MutableStateFlow(false)
    private val selectedTypeFlow = MutableStateFlow(TransactionType.EXPENSE)
    private val selectedCategoryFlow = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<SummaryUiState> = combine(
        selectedMonthFlow,
        financeRepository.observeAllTransactions(),
        isAllTimeFlow,
        selectedTypeFlow,
        selectedCategoryFlow
    ) { month, allTransactions, allTime, type, selectedCatId ->
        val scoped = if (allTime) {
            allTransactions
        } else {
            FinanceCalculator.filterByMonth(allTransactions, month)
        }
        val items = FinanceCalculator.calculateCategorySummaries(scoped, type)
        val totalMinor = items.sumOf { it.totalMinor }
        val totalCount = items.sumOf { it.entryCount }
        val validSelected = selectedCatId?.takeIf { id -> items.any { it.category.id == id } }

        SummaryUiState(
            selectedMonth = month,
            isAllTime = allTime,
            selectedType = type,
            totalMinor = totalMinor,
            totalEntryCount = totalCount,
            items = items,
            selectedCategoryId = validSelected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SummaryUiState(selectedMonth = selectedMonthFlow.value)
    )

    fun setAllTime(allTime: Boolean) {
        isAllTimeFlow.value = allTime
        selectedCategoryFlow.value = null
    }

    fun setSelectedType(type: TransactionType) {
        selectedTypeFlow.value = type
        selectedCategoryFlow.value = null
    }

    fun highlightCategory(categoryId: Long?) {
        selectedCategoryFlow.value = if (selectedCategoryFlow.value == categoryId) null else categoryId
    }
}
