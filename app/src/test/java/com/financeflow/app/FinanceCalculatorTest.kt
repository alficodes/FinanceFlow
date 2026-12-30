package com.financeflow.app

import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.TransactionEntity
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.SortOrder
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.util.BudgetStatus
import com.financeflow.app.util.FinanceCalculator
import com.financeflow.app.util.TransactionFilterCriteria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FinanceCalculatorTest {

    private val salaryCat = CategoryEntity(1, "Salary", TransactionType.INCOME, "#1F702B", "work", true)
    private val foodCat = CategoryEntity(2, "Food", TransactionType.EXPENSE, "#A3420F", "restaurant", true)
    private val rentCat = CategoryEntity(3, "Rent", TransactionType.EXPENSE, "#8A5A12", "home", true)
    private val travelCat = CategoryEntity(4, "Transport", TransactionType.EXPENSE, "#8F5400", "commute", true)

    private fun tx(
        id: Long,
        category: CategoryEntity,
        amountMinor: Long,
        date: LocalDate,
        note: String = ""
    ) = TransactionWithCategory(
        transaction = TransactionEntity(
            id = id,
            type = category.type,
            amountMinor = amountMinor,
            categoryId = category.id,
            dateEpochDay = date.toEpochDay(),
            note = note,
            createdAt = id
        ),
        category = category
    )

    @Test
    fun remainingBudget_onTrack() {
        val summary = FinanceCalculator.calculateBudgetSummary(
            limitMinor = 10_000_00L,
            spentMinor = 4_500_00L
        )
        assertEquals(5_500_00L, summary.remainingMinor)
        assertEquals(0L, summary.overByMinor)
        assertEquals(450, summary.percentTenths)
        assertEquals(BudgetStatus.ON_TRACK, summary.status)
    }

    @Test
    fun remainingBudget_nearLimitAtExactly80Percent() {
        val summary = FinanceCalculator.calculateBudgetSummary(
            limitMinor = 10_000_00L,
            spentMinor = 8_000_00L
        )
        assertEquals(2_000_00L, summary.remainingMinor)
        assertEquals(0L, summary.overByMinor)
        assertEquals(800, summary.percentTenths)
        assertEquals(BudgetStatus.NEAR_LIMIT, summary.status)
    }

    @Test
    fun remainingBudget_at100PercentIsNearLimitNotOverBudget() {
        val summary = FinanceCalculator.calculateBudgetSummary(
            limitMinor = 5_000_00L,
            spentMinor = 5_000_00L
        )
        assertEquals(0L, summary.remainingMinor)
        assertEquals(0L, summary.overByMinor)
        assertEquals(1000, summary.percentTenths)
        assertEquals(BudgetStatus.NEAR_LIMIT, summary.status)
    }

    @Test
    fun overBudgetDetection_reportsNegativeRemainingAndOverBy() {
        val summary = FinanceCalculator.calculateBudgetSummary(
            limitMinor = 5_000_00L,
            spentMinor = 6_250_50L
        )
        assertEquals(-1_250_50L, summary.remainingMinor)
        assertEquals(1_250_50L, summary.overByMinor)
        assertEquals(1250, summary.percentTenths)
        assertEquals(BudgetStatus.OVER_BUDGET, summary.status)
    }

    @Test
    fun monthFiltering_handlesYearBoundaryAndLeapYear() {
        val entries = listOf(
            tx(1, foodCat, 100_00L, LocalDate.of(2023, 12, 31)),
            tx(2, foodCat, 200_00L, LocalDate.of(2024, 1, 1)),
            tx(3, foodCat, 300_00L, LocalDate.of(2024, 2, 29)), // leap day
            tx(4, foodCat, 400_00L, LocalDate.of(2024, 3, 1))
        )

        val feb2024 = FinanceCalculator.filterByMonth(entries, YearMonth.of(2024, 2))
        assertEquals(1, feb2024.size)
        assertEquals(3L, feb2024.first().transaction.id)

        val dec2023 = FinanceCalculator.filterByMonth(entries, YearMonth.of(2023, 12))
        assertEquals(1, dec2023.size)
        assertEquals(1L, dec2023.first().transaction.id)
    }

    @Test
    fun categorySummaryPercentages_sortedDescendingWithOneDecimal() {
        val entries = listOf(
            tx(1, rentCat, 5_000_00L, LocalDate.of(2026, 12, 1)),
            tx(2, foodCat, 2_000_00L, LocalDate.of(2026, 12, 2)),
            tx(3, foodCat, 1_000_00L, LocalDate.of(2026, 12, 3)),
            tx(4, travelCat, 2_000_00L, LocalDate.of(2026, 12, 4)),
            tx(5, salaryCat, 9_000_00L, LocalDate.of(2026, 12, 5))
        )

        val expenseSummaries = FinanceCalculator.calculateCategorySummaries(entries, TransactionType.EXPENSE)
        assertEquals(3, expenseSummaries.size)
        assertEquals("Rent", expenseSummaries[0].category.name)
        assertEquals(500, expenseSummaries[0].percentTenths) // 50.0%
        assertEquals("Food", expenseSummaries[1].category.name)
        assertEquals(2, expenseSummaries[1].entryCount)
        assertEquals(300, expenseSummaries[1].percentTenths) // 30.0%
        assertEquals("Transport", expenseSummaries[2].category.name)
        assertEquals(200, expenseSummaries[2].percentTenths) // 20.0%
        assertEquals(1000, expenseSummaries.sumOf { it.percentTenths })
    }

    @Test
    fun categorySummary_emptyWhenNoMatchingRecords() {
        val entries = listOf(tx(1, salaryCat, 5_000_00L, LocalDate.of(2026, 12, 1)))
        assertTrue(FinanceCalculator.calculateCategorySummaries(entries, TransactionType.EXPENSE).isEmpty())
    }

    @Test
    fun monthlyTrends_zeroFillsMissingMonthsAcrossYearBoundary() {
        val entries = listOf(
            tx(1, salaryCat, 10_000_00L, LocalDate.of(2025, 11, 5)),
            tx(2, foodCat, 2_500_00L, LocalDate.of(2026, 2, 10))
        )
        val trends = FinanceCalculator.calculateMonthlyTrends(
            transactions = entries,
            endingMonth = YearMonth.of(2026, 2),
            monthsCount = 6
        )
        assertEquals(6, trends.size)
        assertEquals(YearMonth.of(2025, 9), trends.first().yearMonth)
        assertEquals(YearMonth.of(2026, 2), trends.last().yearMonth)
        assertEquals(0L, trends[0].incomeMinor)
        assertEquals(0L, trends[0].expenseMinor)
        assertEquals(10_000_00L, trends[2].incomeMinor) // Nov 2025
        assertEquals(2_500_00L, trends[5].expenseMinor) // Feb 2026
    }

    @Test
    fun filterAndSort_appliesCategoryAmountAndOrder() {
        val entries = listOf(
            tx(1, foodCat, 500_00L, LocalDate.of(2026, 12, 1)),
            tx(2, foodCat, 1_500_00L, LocalDate.of(2026, 12, 5)),
            tx(3, rentCat, 12_000_00L, LocalDate.of(2026, 12, 2))
        )
        val filtered = FinanceCalculator.filterTransactions(
            entries,
            TransactionFilterCriteria(
                type = TransactionType.EXPENSE,
                categoryIds = setOf(foodCat.id),
                minAmountMinor = 400_00L,
                maxAmountMinor = 2_000_00L,
                sortOrder = SortOrder.HIGHEST_AMOUNT
            )
        )
        assertEquals(listOf(2L, 1L), filtered.map { it.transaction.id })
    }
}
