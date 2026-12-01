package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val defaultMonthlyPension: Double = 7500.0,
    val monthlyCharityBudget: Double = 300.0,
    val emergencyFundGoal: Double = 18000.0,
    val monthlySavingsGoal: Double = 1000.0,
    val rationMonthlyAllowance: Double = 200.0,
    val lastSeededMonthKey: String = ""
)

@Entity(tableName = "budget_categories")
data class BudgetCategoryEntity(
    @PrimaryKey val key: String,
    val titleAr: String,
    val plannedAmount: Double,
    val sortOrder: Int
)

@Entity(tableName = "incomes")
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val source: String,
    val dateMillis: Long,
    val notes: String = "",
    val isMonthlyPension: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val category: String,
    val description: String,
    val paymentMethod: String,
    val dateMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "charities")
data class CharityRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val recipient: String = "",
    val notes: String = "",
    val dateMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "savings_transactions")
data class SavingsTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // DEPOSIT or WITHDRAWAL
    val bucket: String, // EMERGENCY_FUND or GENERAL_SAVINGS
    val amount: Double,
    val reason: String,
    val dateMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ration_items")
data class RationItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Double,
    val unit: String,
    val subsidizedPrice: Double,
    val marketPrice: Double,
    val purchaseType: String, // RATION_CARD or CASH
    val dateMillis: Long,
    val monthKey: String,
    val createdAt: Long = System.currentTimeMillis()
)
