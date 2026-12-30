package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.repository.FinanceRepository
import com.financeflow.app.util.BudgetSummary
import com.financeflow.app.util.FinanceCalculator
import com.financeflow.app.util.FinancialTotals
import com.financeflow.app.util.MonthlyTrendPoint
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class DashboardUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val totals: FinancialTotals = FinancialTotals(0L, 0L),
    val budgetSummary: BudgetSummary? = null,
    val trendPoints: List<MonthlyTrendPoint> = emptyList(),
    val selectedTrendMonth: YearMonth? = null,
    val recentTransactions: List<TransactionWithCategory> = emptyList(),
    val hasAnyTransactions: Boolean = false,
    val hasTransactionsInMonth: Boolean = false,
    val hasSampleData: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val financeRepository: FinanceRepository,
    private val selectedMonthFlow: StateFlow<YearMonth>
) : ViewModel() {

    private val selectedTrendMonth = MutableStateFlow<YearMonth?>(null)

    private val monthBudgetFlow = selectedMonthFlow.flatMapLatest { month ->
        financeRepository.observeMonthlyBudget(month)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        selectedMonthFlow,
        financeRepository.observeAllTransactions(),
        monthBudgetFlow,
        financeRepository.observeHasSampleData(),
        selectedTrendMonth
    ) { month, allTransactions, monthlyBudget, hasSample, tappedMonth ->
        val monthTransactions = FinanceCalculator.filterByMonth(allTransactions, month)
        val totals = FinanceCalculator.calculateTotals(monthTransactions)
        val budgetSummary = monthlyBudget?.let {
            FinanceCalculator.calculateBudgetSummary(it.totalLimitMinor, totals.expenseMinor)
        }
        val trends = FinanceCalculator.calculateMonthlyTrends(allTransactions, month, monthsCount = 6)
        val validTappedMonth = tappedMonth?.takeIf { ym -> trends.any { it.yearMonth == ym } }

        DashboardUiState(
            selectedMonth = month,
            totals = totals,
            budgetSummary = budgetSummary,
            trendPoints = trends,
            selectedTrendMonth = validTappedMonth,
            recentTransactions = allTransactions.take(5),
            hasAnyTransactions = allTransactions.isNotEmpty(),
            hasTransactionsInMonth = monthTransactions.isNotEmpty(),
            hasSampleData = hasSample
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(selectedMonth = selectedMonthFlow.value)
    )

    fun selectTrendMonth(yearMonth: YearMonth?) {
        selectedTrendMonth.value = if (selectedTrendMonth.value == yearMonth) null else yearMonth
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            financeRepository.deleteTransaction(id)
        }
    }
}
