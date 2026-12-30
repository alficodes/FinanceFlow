package com.financeflow.app.data.repository

import androidx.room.withTransaction
import com.financeflow.app.data.database.DefaultCategories
import com.financeflow.app.data.database.FinanceFlowDatabase
import com.financeflow.app.data.entity.CategoryBudgetEntity
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.MonthlyBudgetEntity
import com.financeflow.app.data.entity.TransactionEntity
import com.financeflow.app.data.entity.TransactionWithCategory
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.util.CurrencyConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

sealed interface CopyBudgetResult {
    data object NoSourceBudget : CopyBudgetResult
    data object NeedsOverwriteConfirmation : CopyBudgetResult
    data object Copied : CopyBudgetResult
}

sealed interface CategoryWriteResult {
    data class Success(val id: Long) : CategoryWriteResult
    data object EmptyName : CategoryWriteResult
    data object DuplicateName : CategoryWriteResult
}

sealed interface DeleteCategoryResult {
    data object Deleted : DeleteCategoryResult
    data class InUse(val transactionCount: Int) : DeleteCategoryResult
    data object CannotReassignSameCategory : DeleteCategoryResult
}

data class ConversionSummary(
    val transactionCount: Int = 0,
    val monthlyBudgetCount: Int = 0,
    val categoryBudgetCount: Int = 0
) {
    val budgetCount: Int
        get() = monthlyBudgetCount + categoryBudgetCount
}

class FinanceRepository(private val database: FinanceFlowDatabase) {
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()

    fun observeAllTransactions(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllWithCategory()

    fun observeTransactionsInRange(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<TransactionWithCategory>> =
        transactionDao.observeInDateRange(startEpochDay, endEpochDay)

    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeCategoriesByType(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryDao.observeByType(type)

    fun observeMonthlyBudget(yearMonth: YearMonth): Flow<MonthlyBudgetEntity?> =
        budgetDao.observeMonthlyBudget(yearMonth.toString())

    fun observeCategoryBudgets(yearMonth: YearMonth): Flow<List<CategoryBudgetEntity>> =
        budgetDao.observeCategoryBudgets(yearMonth.toString())

    fun observeHasAnyTransactions(): Flow<Boolean> =
        combine(transactionDao.observeTotalCount()) { it[0] > 0 }

    fun observeRecordCounts(): Flow<ConversionSummary> = combine(
        transactionDao.observeTotalCount(),
        budgetDao.observeTotalMonthlyBudgetCount(),
        budgetDao.observeTotalCategoryBudgetCount()
    ) { txCount, monthlyCount, catCount ->
        ConversionSummary(
            transactionCount = txCount,
            monthlyBudgetCount = monthlyCount,
            categoryBudgetCount = catCount
        )
    }

    fun observeHasSampleData(): Flow<Boolean> = combine(
        transactionDao.observeSampleCount(),
        budgetDao.observeSampleMonthlyBudgetCount(),
        budgetDao.observeSampleCategoryBudgetCount()
    ) { txCount, monthlyCount, catCount ->
        txCount > 0 || monthlyCount > 0 || catCount > 0
    }

    suspend fun ensureDefaultCategories() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAllIgnore(DefaultCategories.all)
        }
    }

    suspend fun getTransactionById(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun saveTransaction(
        type: TransactionType,
        amountMinor: Long,
        categoryId: Long,
        dateEpochDay: Long,
        note: String,
        existingId: Long? = null,
        originalAmountMinor: Long? = null,
        originalCurrencyCode: String? = null
    ) {
        val now = System.currentTimeMillis()
        val trimmedNote = note.trim()
        if (existingId == null || existingId == 0L) {
            transactionDao.insert(
                TransactionEntity(
                    type = type,
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    dateEpochDay = dateEpochDay,
                    note = trimmedNote,
                    createdAt = now,
                    updatedAt = now,
                    isSample = false,
                    originalAmountMinor = originalAmountMinor,
                    originalCurrencyCode = originalCurrencyCode
                )
            )
        } else {
            val previous = transactionDao.getById(existingId)
            transactionDao.update(
                TransactionEntity(
                    id = existingId,
                    type = type,
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    dateEpochDay = dateEpochDay,
                    note = trimmedNote,
                    createdAt = previous?.createdAt ?: now,
                    updatedAt = now,
                    isSample = false,
                    originalAmountMinor = originalAmountMinor,
                    originalCurrencyCode = originalCurrencyCode
                )
            )
        }
    }

    /**
     * Converts every stored transaction, monthly budget, and category budget atomically
     * using [rate] and [isInverted] (exact HALF_UP math). Positive records never round down to 0.
     */
    suspend fun convertAllAmounts(rate: BigDecimal, isInverted: Boolean): ConversionSummary {
        return database.withTransaction {
            val now = System.currentTimeMillis()
            val allTransactions = transactionDao.getAll()
            if (allTransactions.isNotEmpty()) {
                val updatedTransactions = allTransactions.map { tx ->
                    tx.copy(
                        amountMinor = CurrencyConverter.convertMinor(
                            tx.amountMinor,
                            rate,
                            isInverted = isInverted,
                            minMinor = 1L
                        ),
                        updatedAt = now
                    )
                }
                transactionDao.updateAll(updatedTransactions)
            }

            val allMonthly = budgetDao.getAllMonthlyBudgets()
            if (allMonthly.isNotEmpty()) {
                val updatedMonthly = allMonthly.map { budget ->
                    budget.copy(
                        totalLimitMinor = CurrencyConverter.convertMinor(
                            budget.totalLimitMinor,
                            rate,
                            isInverted = isInverted,
                            minMinor = 1L
                        )
                    )
                }
                budgetDao.upsertMonthlyBudgets(updatedMonthly)
            }

            val allCategory = budgetDao.getAllCategoryBudgets()
            if (allCategory.isNotEmpty()) {
                val updatedCategory = allCategory.map { budget ->
                    budget.copy(
                        limitMinor = CurrencyConverter.convertMinor(
                            budget.limitMinor,
                            rate,
                            isInverted = isInverted,
                            minMinor = 1L
                        )
                    )
                }
                budgetDao.upsertCategoryBudgets(updatedCategory)
            }

            ConversionSummary(
                transactionCount = allTransactions.size,
                monthlyBudgetCount = allMonthly.size,
                categoryBudgetCount = allCategory.size
            )
        }
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    suspend fun addCategory(
        name: String,
        type: TransactionType,
        colorHex: String,
        iconKey: String
    ): CategoryWriteResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return CategoryWriteResult.EmptyName
        if (categoryDao.countByNameAndType(trimmed, type) > 0) {
            return CategoryWriteResult.DuplicateName
        }
        val id = categoryDao.insert(
            CategoryEntity(
                name = trimmed,
                type = type,
                colorHex = colorHex,
                iconKey = iconKey,
                isDefault = false
            )
        )
        return CategoryWriteResult.Success(id)
    }

    suspend fun updateCategory(
        category: CategoryEntity,
        newName: String,
        newColorHex: String,
        newIconKey: String
    ): CategoryWriteResult {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return CategoryWriteResult.EmptyName
        if (categoryDao.countByNameAndType(trimmed, category.type, excludeId = category.id) > 0) {
            return CategoryWriteResult.DuplicateName
        }
        categoryDao.update(
            category.copy(
                name = trimmed,
                colorHex = newColorHex,
                iconKey = newIconKey
            )
        )
        return CategoryWriteResult.Success(category.id)
    }

    suspend fun getTransactionCountForCategory(categoryId: Long): Int =
        transactionDao.countByCategory(categoryId)

    suspend fun deleteCategory(
        categoryId: Long,
        reassignToCategoryId: Long? = null
    ): DeleteCategoryResult {
        return database.withTransaction {
            val usageCount = transactionDao.countByCategory(categoryId)
            if (usageCount > 0) {
                if (reassignToCategoryId == null) {
                    return@withTransaction DeleteCategoryResult.InUse(usageCount)
                }
                if (reassignToCategoryId == categoryId) {
                    return@withTransaction DeleteCategoryResult.CannotReassignSameCategory
                }
                transactionDao.reassignCategory(
                    sourceCategoryId = categoryId,
                    targetCategoryId = reassignToCategoryId,
                    updatedAt = System.currentTimeMillis()
                )
            }
            budgetDao.deleteCategoryBudgetsByCategory(categoryId)
            categoryDao.deleteById(categoryId)
            DeleteCategoryResult.Deleted
        }
    }

    suspend fun setMonthlyBudget(yearMonth: YearMonth, limitMinor: Long) {
        val key = yearMonth.toString()
        val existing = budgetDao.getMonthlyBudget(key)
        budgetDao.upsertMonthlyBudget(
            MonthlyBudgetEntity(
                id = existing?.id ?: 0,
                yearMonth = key,
                totalLimitMinor = limitMinor,
                isSample = false
            )
        )
    }

    suspend fun deleteMonthlyBudget(yearMonth: YearMonth) {
        budgetDao.deleteMonthlyBudget(yearMonth.toString())
    }

    suspend fun setCategoryBudget(yearMonth: YearMonth, categoryId: Long, limitMinor: Long) {
        val key = yearMonth.toString()
        val existing = budgetDao.getCategoryBudgets(key)
            .firstOrNull { it.categoryId == categoryId }
        budgetDao.upsertCategoryBudget(
            CategoryBudgetEntity(
                id = existing?.id ?: 0,
                yearMonth = key,
                categoryId = categoryId,
                limitMinor = limitMinor,
                isSample = false
            )
        )
    }

    suspend fun deleteCategoryBudget(yearMonth: YearMonth, categoryId: Long) {
        budgetDao.deleteCategoryBudget(yearMonth.toString(), categoryId)
    }

    suspend fun copyBudgetFromPreviousMonth(
        targetMonth: YearMonth,
        overwrite: Boolean
    ): CopyBudgetResult {
        val sourceKey = targetMonth.minusMonths(1).toString()
        val targetKey = targetMonth.toString()
        return database.withTransaction {
            val sourceMonthly = budgetDao.getMonthlyBudget(sourceKey)
            val sourceCategories = budgetDao.getCategoryBudgets(sourceKey)
            if (sourceMonthly == null && sourceCategories.isEmpty()) {
                return@withTransaction CopyBudgetResult.NoSourceBudget
            }

            val targetMonthly = budgetDao.getMonthlyBudget(targetKey)
            val targetCategories = budgetDao.getCategoryBudgets(targetKey)
            if (!overwrite && (targetMonthly != null || targetCategories.isNotEmpty())) {
                return@withTransaction CopyBudgetResult.NeedsOverwriteConfirmation
            }

            budgetDao.deleteMonthlyBudget(targetKey)
            budgetDao.deleteAllCategoryBudgetsForMonth(targetKey)

            if (sourceMonthly != null) {
                budgetDao.upsertMonthlyBudget(
                    MonthlyBudgetEntity(
                        yearMonth = targetKey,
                        totalLimitMinor = sourceMonthly.totalLimitMinor,
                        isSample = false
                    )
                )
            }
            if (sourceCategories.isNotEmpty()) {
                budgetDao.upsertCategoryBudgets(
                    sourceCategories.map {
                        CategoryBudgetEntity(
                            yearMonth = targetKey,
                            categoryId = it.categoryId,
                            limitMinor = it.limitMinor,
                            isSample = false
                        )
                    }
                )
            }
            CopyBudgetResult.Copied
        }
    }

    suspend fun loadSampleData(referenceMonth: YearMonth = YearMonth.now()) {
        database.withTransaction {
            ensureDefaultCategories()
            val categories = categoryDao.getAll()
            val incomeByName = categories.filter { it.type == TransactionType.INCOME }
                .associateBy { it.name }
            val expenseByName = categories.filter { it.type == TransactionType.EXPENSE }
                .associateBy { it.name }

            val fallbackIncome = categories.firstOrNull { it.type == TransactionType.INCOME } ?: return@withTransaction
            val fallbackExpense = categories.firstOrNull { it.type == TransactionType.EXPENSE } ?: return@withTransaction

            // Clear previously inserted sample data before re-loading to avoid duplicates.
            transactionDao.deleteSampleTransactions()
            budgetDao.deleteSampleMonthlyBudgets()
            budgetDao.deleteSampleCategoryBudgets()

            val today = LocalDate.now()
            val now = System.currentTimeMillis()
            val entries = mutableListOf<TransactionEntity>()

            fun dayInMonth(monthOffset: Long, dayOfMonth: Int): Long {
                val ym = referenceMonth.minusMonths(monthOffset)
                val safeDay = dayOfMonth.coerceAtMost(ym.lengthOfMonth())
                val candidate = ym.atDay(safeDay)
                val clamped = if (candidate.isAfter(today)) today else candidate
                return clamped.toEpochDay()
            }

            fun addSample(
                monthOffset: Long,
                day: Int,
                type: TransactionType,
                categoryName: String,
                amountMinor: Long,
                note: String
            ) {
                val cat = if (type == TransactionType.INCOME) {
                    incomeByName[categoryName] ?: fallbackIncome
                } else {
                    expenseByName[categoryName] ?: fallbackExpense
                }
                entries.add(
                    TransactionEntity(
                        type = type,
                        amountMinor = amountMinor,
                        categoryId = cat.id,
                        dateEpochDay = dayInMonth(monthOffset, day),
                        note = note,
                        createdAt = now - (monthOffset * 100_000L) - day,
                        updatedAt = now,
                        isSample = true
                    )
                )
            }

            // Current month sample records
            addSample(0, 1, TransactionType.INCOME, "Salary", 65_000_00L, "Monthly salary credit")
            addSample(0, 8, TransactionType.INCOME, "Freelance", 12_500_00L, "Design retainer invoice")
            addSample(0, 2, TransactionType.EXPENSE, "Rent", 18_000_00L, "Apartment rent")
            addSample(0, 4, TransactionType.EXPENSE, "Food", 3_450_50L, "Weekly groceries & produce")
            addSample(0, 6, TransactionType.EXPENSE, "Bills", 2_890_00L, "Electricity and fiber internet")
            addSample(0, 9, TransactionType.EXPENSE, "Transport", 1_240_00L, "Metro pass & fuel")
            addSample(0, 12, TransactionType.EXPENSE, "Health", 1_650_00L, "Pharmacy & checkup")
            addSample(0, 14, TransactionType.EXPENSE, "Shopping", 4_120_00L, "Winter jacket")
            addSample(0, 16, TransactionType.EXPENSE, "Savings", 10_000_00L, "Emergency fund transfer")
            addSample(0, 18, TransactionType.EXPENSE, "Entertainment", 980_00L, "Cinema & books")

            // Previous 5 months for trend chart
            val monthlyProfiles = listOf(
                Triple(1L, 65_000_00L, 41_200_00L),
                Triple(2L, 71_000_00L, 46_800_00L),
                Triple(3L, 65_000_00L, 39_500_00L),
                Triple(4L, 68_500_00L, 52_100_00L),
                Triple(5L, 62_000_00L, 37_900_00L)
            )
            monthlyProfiles.forEach { (offset, inc, exp) ->
                addSample(offset, 1, TransactionType.INCOME, "Salary", inc, "Monthly salary")
                addSample(offset, 3, TransactionType.EXPENSE, "Rent", 18_000_00L, "Apartment rent")
                addSample(offset, 10, TransactionType.EXPENSE, "Food", (exp * 28) / 100, "Groceries & dining")
                addSample(offset, 14, TransactionType.EXPENSE, "Bills", (exp * 16) / 100, "Utilities & mobile")
                addSample(offset, 20, TransactionType.EXPENSE, "Transport", (exp * 12) / 100, "Commute")
                val usedSoFar = 18_000_00L + (exp * 28) / 100 + (exp * 16) / 100 + (exp * 12) / 100
                val remainder = (exp - usedSoFar).coerceAtLeast(100_00L)
                addSample(offset, 24, TransactionType.EXPENSE, "Shopping", remainder, "Household items")
            }

            transactionDao.insertAll(entries)

            val ymKey = referenceMonth.toString()
            if (budgetDao.getMonthlyBudget(ymKey) == null) {
                budgetDao.upsertMonthlyBudget(
                    MonthlyBudgetEntity(
                        yearMonth = ymKey,
                        totalLimitMinor = 50_000_00L,
                        isSample = true
                    )
                )
            }
            val existingCatBudgets = budgetDao.getCategoryBudgets(ymKey).map { it.categoryId }.toSet()
            val sampleCatBudgets = listOf(
                "Food" to 6_000_00L,
                "Rent" to 18_000_00L,
                "Bills" to 3_500_00L,
                "Shopping" to 4_500_00L,
                "Transport" to 2_500_00L
            ).mapNotNull { (name, limit) ->
                val cat = expenseByName[name] ?: return@mapNotNull null
                if (cat.id in existingCatBudgets) return@mapNotNull null
                CategoryBudgetEntity(
                    yearMonth = ymKey,
                    categoryId = cat.id,
                    limitMinor = limit,
                    isSample = true
                )
            }
            if (sampleCatBudgets.isNotEmpty()) {
                budgetDao.upsertCategoryBudgets(sampleCatBudgets)
            }
        }
    }

    suspend fun removeSampleData() {
        database.withTransaction {
            transactionDao.deleteSampleTransactions()
            budgetDao.deleteSampleMonthlyBudgets()
            budgetDao.deleteSampleCategoryBudgets()
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAllCategoryBudgets()
            budgetDao.deleteAllMonthlyBudgets()
            categoryDao.deleteCustomCategories()
            if (categoryDao.count() == 0) {
                categoryDao.insertAllIgnore(DefaultCategories.all)
            }
        }
    }
}
