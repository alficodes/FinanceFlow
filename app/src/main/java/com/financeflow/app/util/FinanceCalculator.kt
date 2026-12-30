package com.financeflow.app.util

import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.SortOrder
import com.financeflow.app.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

enum class BudgetStatus {
    ON_TRACK,
    NEAR_LIMIT,
    OVER_BUDGET
}

data class FinancialTotals(
    val incomeMinor: Long,
    val expenseMinor: Long
) {
    val netMinor: Long
        get() = incomeMinor - expenseMinor
}

data class BudgetSummary(
    val limitMinor: Long,
    val spentMinor: Long,
    val remainingMinor: Long,
    val overByMinor: Long,
    val percentTenths: Int,
    val progressFraction: Float,
    val status: BudgetStatus
)

data class CategorySummaryItem(
    val category: CategoryEntity,
    val totalMinor: Long,
    val entryCount: Int,
    val percentTenths: Int,
    val shareFraction: Float
)

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val label: String,
    val incomeMinor: Long,
    val expenseMinor: Long
) {
    val netMinor: Long
        get() = incomeMinor - expenseMinor
}

data class TransactionFilterCriteria(
    val type: TransactionType? = null,
    val startEpochDay: Long? = null,
    val endEpochDay: Long? = null,
    val categoryIds: Set<Long> = emptySet(),
    val minAmountMinor: Long? = null,
    val maxAmountMinor: Long? = null,
    val sortOrder: SortOrder = SortOrder.NEWEST_FIRST
)

object FinanceCalculator {

    fun calculateTotals(transactions: List<TransactionWithCategory>): FinancialTotals {
        var income = 0L
        var expense = 0L
        for (item in transactions) {
            when (item.transaction.type) {
                TransactionType.INCOME -> income += item.transaction.amountMinor
                TransactionType.EXPENSE -> expense += item.transaction.amountMinor
            }
        }
        return FinancialTotals(incomeMinor = income, expenseMinor = expense)
    }

    fun calculateBudgetSummary(limitMinor: Long, spentMinor: Long): BudgetSummary {
        val safeLimit = limitMinor.coerceAtLeast(0L)
        val safeSpent = spentMinor.coerceAtLeast(0L)
        val remaining = safeLimit - safeSpent
        val overBy = if (safeSpent > safeLimit) safeSpent - safeLimit else 0L

        // Integer-based percentage in tenths (e.g., 855 => 85.5%).
        val percentTenths = if (safeLimit == 0L) {
            if (safeSpent > 0L) 1000 else 0
        } else {
            val numerator = safeSpent * 1000L
            ((numerator + safeLimit / 2L) / safeLimit).toInt()
        }

        val status = when {
            safeSpent > safeLimit -> BudgetStatus.OVER_BUDGET
            safeLimit > 0L && safeSpent * 100L >= safeLimit * 80L -> BudgetStatus.NEAR_LIMIT
            else -> BudgetStatus.ON_TRACK
        }

        val fraction = if (safeLimit == 0L) {
            if (safeSpent > 0L) 1f else 0f
        } else {
            (safeSpent.toDouble() / safeLimit.toDouble()).toFloat().coerceIn(0f, 1f)
        }

        return BudgetSummary(
            limitMinor = safeLimit,
            spentMinor = safeSpent,
            remainingMinor = remaining,
            overByMinor = overBy,
            percentTenths = percentTenths,
            progressFraction = fraction,
            status = status
        )
    }

    fun filterTransactions(
        transactions: List<TransactionWithCategory>,
        criteria: TransactionFilterCriteria
    ): List<TransactionWithCategory> {
        val filtered = transactions.filter { item ->
            val tx = item.transaction
            if (criteria.type != null && tx.type != criteria.type) return@filter false
            if (criteria.startEpochDay != null && tx.dateEpochDay < criteria.startEpochDay) return@filter false
            if (criteria.endEpochDay != null && tx.dateEpochDay > criteria.endEpochDay) return@filter false
            if (criteria.categoryIds.isNotEmpty() && tx.categoryId !in criteria.categoryIds) return@filter false
            if (criteria.minAmountMinor != null && tx.amountMinor < criteria.minAmountMinor) return@filter false
            if (criteria.maxAmountMinor != null && tx.amountMinor > criteria.maxAmountMinor) return@filter false
            true
        }

        return when (criteria.sortOrder) {
            SortOrder.NEWEST_FIRST -> filtered.sortedWith(
                compareByDescending<TransactionWithCategory> { it.transaction.dateEpochDay }
                    .thenByDescending { it.transaction.createdAt }
                    .thenByDescending { it.transaction.id }
            )
            SortOrder.OLDEST_FIRST -> filtered.sortedWith(
                compareBy<TransactionWithCategory> { it.transaction.dateEpochDay }
                    .thenBy { it.transaction.createdAt }
                    .thenBy { it.transaction.id }
            )
            SortOrder.HIGHEST_AMOUNT -> filtered.sortedWith(
                compareByDescending<TransactionWithCategory> { it.transaction.amountMinor }
                    .thenByDescending { it.transaction.dateEpochDay }
            )
            SortOrder.LOWEST_AMOUNT -> filtered.sortedWith(
                compareBy<TransactionWithCategory> { it.transaction.amountMinor }
                    .thenByDescending { it.transaction.dateEpochDay }
            )
        }
    }

    fun filterByMonth(
        transactions: List<TransactionWithCategory>,
        yearMonth: YearMonth
    ): List<TransactionWithCategory> {
        val (start, end) = DateUtils.yearMonthRange(yearMonth)
        return transactions.filter { it.transaction.dateEpochDay in start..end }
    }

    fun calculateCategorySummaries(
        transactions: List<TransactionWithCategory>,
        type: TransactionType
    ): List<CategorySummaryItem> {
        val typed = transactions.filter { it.transaction.type == type }
        val grandTotal = typed.sumOf { it.transaction.amountMinor }
        if (grandTotal <= 0L) return emptyList()

        return typed
            .groupBy { it.category.id }
            .values
            .map { group ->
                val category = group.first().category
                val sum = group.sumOf { it.transaction.amountMinor }
                val percentTenths = (((sum * 1000L) + (grandTotal / 2L)) / grandTotal).toInt()
                val shareFraction = (sum.toDouble() / grandTotal.toDouble()).toFloat().coerceIn(0f, 1f)
                CategorySummaryItem(
                    category = category,
                    totalMinor = sum,
                    entryCount = group.size,
                    percentTenths = percentTenths,
                    shareFraction = shareFraction
                )
            }
            .sortedWith(
                compareByDescending<CategorySummaryItem> { it.totalMinor }
                    .thenBy { it.category.name.lowercase() }
            )
    }

    fun calculateMonthlyTrends(
        transactions: List<TransactionWithCategory>,
        endingMonth: YearMonth,
        monthsCount: Int = 6
    ): List<MonthlyTrendPoint> {
        val months = DateUtils.lastNMonths(endingMonth, monthsCount)
        val totalsByMonth = mutableMapOf<YearMonth, Pair<Long, Long>>()

        for (item in transactions) {
            val date = LocalDate.ofEpochDay(item.transaction.dateEpochDay)
            val ym = YearMonth.from(date)
            val current = totalsByMonth[ym] ?: (0L to 0L)
            totalsByMonth[ym] = when (item.transaction.type) {
                TransactionType.INCOME -> (current.first + item.transaction.amountMinor) to current.second
                TransactionType.EXPENSE -> current.first to (current.second + item.transaction.amountMinor)
            }
        }

        return months.map { ym ->
            val (income, expense) = totalsByMonth[ym] ?: (0L to 0L)
            MonthlyTrendPoint(
                yearMonth = ym,
                label = DateUtils.formatShortMonth(ym),
                incomeMinor = income,
                expenseMinor = expense
            )
        }
    }
}
