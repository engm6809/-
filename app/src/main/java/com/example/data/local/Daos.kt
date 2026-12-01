package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE id = 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1")
    suspend fun getConfigOnce(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AppConfigEntity)
}

@Dao
interface BudgetCategoryDao {
    @Query("SELECT * FROM budget_categories ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<BudgetCategoryEntity>>

    @Query("SELECT * FROM budget_categories ORDER BY sortOrder ASC")
    suspend fun getAllOnce(): List<BudgetCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<BudgetCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: BudgetCategoryEntity)

    @Query("DELETE FROM budget_categories")
    suspend fun deleteAll()
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(income: IncomeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(incomes: List<IncomeEntity>)

    @Update
    suspend fun update(income: IncomeEntity)

    @Delete
    suspend fun delete(income: IncomeEntity)

    @Query("DELETE FROM incomes")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface CharityDao {
    @Query("SELECT * FROM charities ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<CharityRecordEntity>>

    @Query("SELECT * FROM charities ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<CharityRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(charity: CharityRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(charities: List<CharityRecordEntity>)

    @Update
    suspend fun update(charity: CharityRecordEntity)

    @Delete
    suspend fun delete(charity: CharityRecordEntity)

    @Query("DELETE FROM charities")
    suspend fun deleteAll()
}

@Dao
interface SavingsDao {
    @Query("SELECT * FROM savings_transactions ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<SavingsTransactionEntity>>

    @Query("SELECT * FROM savings_transactions ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<SavingsTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: SavingsTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<SavingsTransactionEntity>)

    @Delete
    suspend fun delete(tx: SavingsTransactionEntity)

    @Query("DELETE FROM savings_transactions")
    suspend fun deleteAll()
}

@Dao
interface RationDao {
    @Query("SELECT * FROM ration_items ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<RationItemEntity>>

    @Query("SELECT * FROM ration_items ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<RationItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RationItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RationItemEntity>)

    @Update
    suspend fun update(item: RationItemEntity)

    @Delete
    suspend fun delete(item: RationItemEntity)

    @Query("DELETE FROM ration_items")
    suspend fun deleteAll()
}
