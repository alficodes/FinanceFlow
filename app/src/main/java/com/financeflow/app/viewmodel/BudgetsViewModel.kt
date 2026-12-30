package com.financeflow.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.data.repository.CopyBudgetResult
import com.financeflow.app.data.repository.FinanceRepository
import com.financeflow.app.util.BudgetSummary
import com.financeflow.app.util.FinanceCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class CategoryBudgetItem(
    val category: CategoryEntity,
    val summary: BudgetSummary,
    val isAboveOverallLimit: Boolean,
    val isSample: Boolean
)

data class UnbudgetedSpendingItem(
    val category: CategoryEntity,
    val spentMinor: Long,
    val entryCount: Int
)

sealed interface BudgetsMessage {
    data class NoPreviousBudget(val previousMonth: YearMonth) : BudgetsMessage
    data class CopiedFromPrevious(val previousMonth: YearMonth) : BudgetsMessage
}

data class BudgetsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val overallBudget: BudgetSummary? = null,
    val overallIsSample: Boolean = false,
    val totalMonthExpensesMinor: Long = 0L,
    val categoryBudgets: List<CategoryBudgetItem> = emptyList(),
    val unbudgetedSpending: List<UnbudgetedSpendingItem> = emptyList(),
    val availableExpenseCategories: List<CategoryEntity> = emptyList(),
    val unassignedExpenseCategories: List<CategoryEntity> = emptyList(),
    val copyOverwritePromptVisible: Boolean = false,
    val message: BudgetsMessage? = null
) {
    val hasAnyBudget: Boolean
        get() = overallBudget != null || categoryBudgets.isNotEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val financeRepository: FinanceRepository,
    private val selectedMonthFlow: StateFlow<YearMonth>
) : ViewModel() {

    private val copyOverwriteVisible = MutableStateFlow(false)
    private val messageFlow = MutableStateFlow<BudgetsMessage?>(null)

    private val overallFlow = selectedMonthFlow.flatMapLatest { month ->
        financeRepository.observeMonthlyBudget(month)
    }

    private val categoryBudgetsFlow = selectedMonthFlow.flatMapLatest { month ->
        financeRepository.observeCategoryBudgets(month)
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        combine(
            selectedMonthFlow,
            financeRepository.observeAllTransactions(),
            financeRepository.observeCategoriesByType(TransactionType.EXPENSE)
        ) { month, transactions, expenseCategories -> Triple(month, transactions, expenseCategories) },
        combine(
            overallFlow,
            categoryBudgetsFlow,
            copyOverwriteVisible,
            messageFlow
        ) { overall, catBudgets, overwritePrompt, message ->
            listOf(overall, catBudgets, overwritePrompt, message)
        }
    ) { (month, allTransactions, expenseCategories), extras ->
        val overall = extras[0] as com.financeflow.app.data.entity.MonthlyBudgetEntity?
        @Suppress("UNCHECKED_CAST")
        val catBudgets = extras[1] as List<com.financeflow.app.data.entity.CategoryBudgetEntity>
        val overwritePrompt = extras[2] as Boolean
        val message = extras[3] as BudgetsMessage?

        val monthExpenses = FinanceCalculator.filterByMonth(allTransactions, month)
            .filter { it.transaction.type == TransactionType.EXPENSE }
        val totalExpenseMinor = monthExpenses.sumOf { it.transaction.amountMinor }

        val spendingByCategory = monthExpenses.groupBy { it.category.id }
        val categoriesById = expenseCategories.associateBy { it.id }

        val overallSummary = overall?.let {
            FinanceCalculator.calculateBudgetSummary(it.totalLimitMinor, totalExpenseMinor)
        }

        val categoryBudgetItems = catBudgets.mapNotNull { cb ->
            val category = categoriesById[cb.categoryId] ?: return@mapNotNull null
            val spent = spendingByCategory[cb.categoryId]?.sumOf { it.transaction.amountMinor } ?: 0L
            val summary = FinanceCalculator.calculateBudgetSummary(cb.limitMinor, spent)
            val aboveOverall = overallSummary != null && cb.limitMinor > overallSummary.limitMinor
            CategoryBudgetItem(
                category = category,
                summary = summary,
                isAboveOverallLimit = aboveOverall,
                isSample = cb.isSample
            )
        }.sortedBy { it.category.name.lowercase() }

        val budgetedIds = catBudgets.map { it.categoryId }.toSet()
        val unbudgeted = spendingByCategory
            .filterKeys { it !in budgetedIds }
            .values
            .map { group ->
                UnbudgetedSpendingItem(
                    category = group.first().category,
                    spentMinor = group.sumOf { it.transaction.amountMinor },
                    entryCount = group.size
                )
            }
            .sortedByDescending { it.spentMinor }

        val unassigned = expenseCategories.filter { it.id !in budgetedIds }

        BudgetsUiState(
            selectedMonth = month,
            overallBudget = overallSummary,
            overallIsSample = overall?.isSample == true,
            totalMonthExpensesMinor = totalExpenseMinor,
            categoryBudgets = categoryBudgetItems,
            unbudgetedSpending = unbudgeted,
            availableExpenseCategories = expenseCategories,
            unassignedExpenseCategories = unassigned,
            copyOverwritePromptVisible = overwritePrompt,
            message = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsUiState(selectedMonth = selectedMonthFlow.value)
    )

    fun saveOverallBudget(limitMinor: Long) {
        val month = selectedMonthFlow.value
        viewModelScope.launch {
            financeRepository.setMonthlyBudget(month, limitMinor)
        }
    }

    fun deleteOverallBudget() {
        val month = selectedMonthFlow.value
        viewModelScope.launch {
            financeRepository.deleteMonthlyBudget(month)
        }
    }

    fun saveCategoryBudget(categoryId: Long, limitMinor: Long) {
        val month = selectedMonthFlow.value
        viewModelScope.launch {
            financeRepository.setCategoryBudget(month, categoryId, limitMinor)
        }
    }

    fun deleteCategoryBudget(categoryId: Long) {
        val month = selectedMonthFlow.value
        viewModelScope.launch {
            financeRepository.deleteCategoryBudget(month, categoryId)
        }
    }

    fun requestCopyFromPreviousMonth(overwrite: Boolean = false) {
        val month = selectedMonthFlow.value
        viewModelScope.launch {
            when (financeRepository.copyBudgetFromPreviousMonth(month, overwrite = overwrite)) {
                CopyBudgetResult.NoSourceBudget -> {
                    copyOverwriteVisible.value = false
                    messageFlow.value = BudgetsMessage.NoPreviousBudget(month.minusMonths(1))
                }
                CopyBudgetResult.NeedsOverwriteConfirmation -> {
                    copyOverwriteVisible.value = true
                }
                CopyBudgetResult.Copied -> {
                    copyOverwriteVisible.value = false
                    messageFlow.value = BudgetsMessage.CopiedFromPrevious(month.minusMonths(1))
                }
            }
        }
    }

    fun dismissCopyOverwritePrompt() {
        copyOverwriteVisible.value = false
    }

    fun consumeMessage() {
        messageFlow.value = null
    }
}
