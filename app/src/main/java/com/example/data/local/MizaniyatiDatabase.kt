package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppConfigEntity::class,
        BudgetCategoryEntity::class,
        IncomeEntity::class,
        ExpenseEntity::class,
        CharityRecordEntity::class,
        SavingsTransactionEntity::class,
        RationItemEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MizaniyatiDatabase : RoomDatabase() {
    abstract fun appConfigDao(): AppConfigDao
    abstract fun budgetCategoryDao(): BudgetCategoryDao
    abstract fun incomeDao(): IncomeDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun charityDao(): CharityDao
    abstract fun savingsDao(): SavingsDao
    abstract fun rationDao(): RationDao

    companion object {
        @Volatile
        private var INSTANCE: MizaniyatiDatabase? = null

        fun getInstance(context: Context): MizaniyatiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MizaniyatiDatabase::class.java,
                    "mizaniyati_db"
                )
                    // Never drop user data across updates
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
