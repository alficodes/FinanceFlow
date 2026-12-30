package com.financeflow.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.financeflow.app.data.dao.BudgetDao
import com.financeflow.app.data.dao.CategoryDao
import com.financeflow.app.data.dao.TransactionDao
import com.financeflow.app.data.entity.CategoryBudgetEntity
import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.entity.MonthlyBudgetEntity
import com.financeflow.app.data.entity.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        MonthlyBudgetEntity::class,
        CategoryBudgetEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FinanceFlowDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        private const val DB_NAME = "financeflow.db"

        @Volatile
        private var instance: FinanceFlowDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN originalAmountMinor INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN originalCurrencyCode TEXT")
            }
        }

        fun getInstance(context: Context): FinanceFlowDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): FinanceFlowDatabase {
            lateinit var databaseInstance: FinanceFlowDatabase
            databaseInstance = Room.databaseBuilder(
                context,
                FinanceFlowDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            databaseInstance.categoryDao().insertAllIgnore(DefaultCategories.all)
                        }
                    }
                })
                .build()
            return databaseInstance
        }
    }
}
