package com.financeflow.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.financeflow.app.data.entity.CategoryBudgetEntity
import com.financeflow.app.data.entity.MonthlyBudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth LIMIT 1")
    fun observeMonthlyBudget(yearMonth: String): Flow<MonthlyBudgetEntity?>

    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun getMonthlyBudget(yearMonth: String): MonthlyBudgetEntity?

    @Query("SELECT * FROM category_budgets WHERE yearMonth = :yearMonth")
    fun observeCategoryBudgets(yearMonth: String): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets WHERE yearMonth = :yearMonth")
    suspend fun getCategoryBudgets(yearMonth: String): List<CategoryBudgetEntity>

    @Query("SELECT * FROM monthly_budgets")
    suspend fun getAllMonthlyBudgets(): List<MonthlyBudgetEntity>

    @Query("SELECT * FROM category_budgets")
    suspend fun getAllCategoryBudgets(): List<CategoryBudgetEntity>

    @Query("SELECT COUNT(*) FROM monthly_budgets")
    fun observeTotalMonthlyBudgetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM category_budgets")
    fun observeTotalCategoryBudgetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM monthly_budgets WHERE isSample = 1")
    fun observeSampleMonthlyBudgetCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM category_budgets WHERE isSample = 1")
    fun observeSampleCategoryBudgetCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyBudget(budget: MonthlyBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyBudgets(budgets: List<MonthlyBudgetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryBudget(budget: CategoryBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategoryBudgets(budgets: List<CategoryBudgetEntity>)

    @Query("DELETE FROM monthly_budgets WHERE yearMonth = :yearMonth")
    suspend fun deleteMonthlyBudget(yearMonth: String)

    @Query("DELETE FROM category_budgets WHERE yearMonth = :yearMonth")
    suspend fun deleteAllCategoryBudgetsForMonth(yearMonth: String)

    @Query("DELETE FROM category_budgets WHERE yearMonth = :yearMonth AND categoryId = :categoryId")
    suspend fun deleteCategoryBudget(yearMonth: String, categoryId: Long)

    @Query("DELETE FROM category_budgets WHERE categoryId = :categoryId")
    suspend fun deleteCategoryBudgetsByCategory(categoryId: Long)

    @Query("DELETE FROM monthly_budgets WHERE isSample = 1")
    suspend fun deleteSampleMonthlyBudgets()

    @Query("DELETE FROM category_budgets WHERE isSample = 1")
    suspend fun deleteSampleCategoryBudgets()

    @Query("DELETE FROM monthly_budgets")
    suspend fun deleteAllMonthlyBudgets()

    @Query("DELETE FROM category_budgets")
    suspend fun deleteAllCategoryBudgets()
}
