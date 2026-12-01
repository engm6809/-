package com.example

import com.example.data.local.AppConfigEntity
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.CharityRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RationItemEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.domain.BudgetCalculator
import com.example.domain.BudgetGroupKey
import com.example.domain.ExpenseCategory
import com.example.domain.Formatters
import com.example.domain.PaymentMethod
import com.example.domain.RationPurchaseType
import com.example.domain.ReportPeriod
import com.example.domain.SafetyStatusLevel
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BudgetCalculatorTest {

    private fun sampleMonthMillis(day: Int = 10, hour: Int = 14, minute: Int = 30): Long {
        return Calendar.getInstance(Formatters.cairoTimeZone).apply {
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun defaultBudgets(): List<BudgetCategoryEntity> =
        BudgetGroupKey.entries.map {
            BudgetCategoryEntity(it.name, it.titleAr, it.defaultAmount, it.sortOrder)
        }

    @Test
    fun `default budget allocations sum strictly to 7500 EGP`() {
        val sum = BudgetGroupKey.entries.sumOf { it.defaultAmount }
        assertEquals(7500.0, sum, 0.001)
    }

    @Test
    fun `targets for charity 300 and savings 1000 do not deduct automatically from 7500 balance`() {
        val monthKey = "2026-11"
        val date = sampleMonthMillis(5)
        val config = AppConfigEntity()
        val incomes = listOf(
            IncomeEntity(id = 1, amount = 7500.0, source = "المعاش الشهري", dateMillis = date, isMonthlyPension = true)
        )

        val initial = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = config,
            budgetCategories = defaultBudgets(),
            incomes = incomes,
            expenses = emptyList(),
            charities = emptyList(),
            savingsTransactions = emptyList()
        )
        assertEquals(7500.0, initial.availableBalance, 0.01)
        assertEquals(300.0, initial.charityReservedRemaining, 0.01)
        assertEquals(0.0, initial.charityGivenThisMonth, 0.01)
        assertEquals(0.0, initial.totalSavingsNet, 0.01)

        // Actual charity payment of 100 -> balance becomes 7400
        val afterCharity = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = config,
            budgetCategories = defaultBudgets(),
            incomes = incomes,
            expenses = emptyList(),
            charities = listOf(CharityRecordEntity(id = 1, amount = 100.0, recipient = "جمعية", dateMillis = date)),
            savingsTransactions = emptyList()
        )
        assertEquals(7400.0, afterCharity.availableBalance, 0.01)
        assertEquals(100.0, afterCharity.charityGivenThisMonth, 0.01)
        assertEquals(200.0, afterCharity.charityReservedRemaining, 0.01)
        assertEquals(0.0, afterCharity.totalExpenses, 0.01)

        // Actual savings deposit of 200 -> balance becomes 7200, savings becomes 200, expenses stay 0
        val afterSavings = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = config,
            budgetCategories = defaultBudgets(),
            incomes = incomes,
            expenses = emptyList(),
            charities = listOf(CharityRecordEntity(id = 1, amount = 100.0, recipient = "جمعية", dateMillis = date)),
            savingsTransactions = listOf(
                SavingsTransactionEntity(
                    id = 1,
                    type = SavingsType.DEPOSIT.name,
                    bucket = SavingsBucket.EMERGENCY_FUND.name,
                    amount = 200.0,
                    reason = "تحويل ادخار",
                    dateMillis = date
                )
            )
        )
        assertEquals(7200.0, afterSavings.availableBalance, 0.01)
        assertEquals(200.0, afterSavings.totalSavingsNet, 0.01)
        assertEquals(200.0, afterSavings.emergencyFundBalance, 0.01)
        assertEquals(0.0, afterSavings.totalExpenses, 0.01)
    }

    @Test
    fun `home safety detects overspending and computes safe extra purchase`() {
        val monthKey = "2026-11"
        val date = sampleMonthMillis(15)
        val config = AppConfigEntity()
        val incomes = listOf(
            IncomeEntity(id = 1, amount = 7500.0, source = "المعاش الشهري", dateMillis = date, isMonthlyPension = true)
        )
        val expenses = listOf(
            ExpenseEntity(
                id = 1,
                amount = 3600.0,
                category = ExpenseCategory.MEAT.name,
                description = "لحوم ومشتريات",
                paymentMethod = PaymentMethod.CASH.name,
                dateMillis = date
            )
        )

        val dash = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = config,
            budgetCategories = defaultBudgets(),
            incomes = incomes,
            expenses = expenses,
            charities = emptyList(),
            savingsTransactions = emptyList()
        )
        val ration = BudgetCalculator.calculateRationSummary(monthKey, config, emptyList())
        val safety = BudgetCalculator.calculateHomeSafety(
            monthKey = monthKey,
            dashboard = dash,
            expenses = expenses,
            rationSummary = ration,
            nowMillis = sampleMonthMillis(15)
        )

        assertEquals(SafetyStatusLevel.WARNING, safety.statusLevel)
        assertEquals(240.0, safety.dailyAverageSpending, 0.01)
        // Income 7500 - 3600 = 3900; essential remaining (400+800+400+500 = 2100) -> safeExtraPurchase = 1800
        assertEquals(1800.0, safety.safeExtraPurchaseAmount, 0.01)
        assertTrue(safety.alerts.isNotEmpty())
        assertTrue(safety.suggestions.isNotEmpty())
    }

    @Test
    fun `ration savings calculation computes market minus subsidized price`() {
        val monthKey = "2026-11"
        val date = sampleMonthMillis(3)
        val config = AppConfigEntity(rationMonthlyAllowance = 200.0)
        val items = listOf(
            RationItemEntity(
                id = 1,
                name = "زيت طعام",
                quantity = 2.0,
                unit = "زجاجة",
                subsidizedPrice = 30.0,
                marketPrice = 65.0,
                purchaseType = RationPurchaseType.RATION_CARD.name,
                dateMillis = date,
                monthKey = monthKey
            ),
            RationItemEntity(
                id = 2,
                name = "سكر إضافي",
                quantity = 1.0,
                unit = "كجم",
                subsidizedPrice = 35.0,
                marketPrice = 35.0,
                purchaseType = RationPurchaseType.CASH.name,
                dateMillis = date,
                monthKey = monthKey
            )
        )

        val summary = BudgetCalculator.calculateRationSummary(monthKey, config, items)
        assertEquals(60.0, summary.rationCardSpent, 0.01)
        assertEquals(140.0, summary.rationRemainingBalance, 0.01)
        assertEquals(35.0, summary.cashSpent, 0.01)
        assertEquals(70.0, summary.totalSavedByRation, 0.01)
    }

    @Test
    fun `cairo timezone date and time helper preserves hour and minute accurately`() {
        val base = sampleMonthMillis(10, hour = 16, minute = 45)
        val updatedTime = Formatters.updateTimeKeepingDate(base, hourOfDay = 9, minute = 15)
        val cal = Formatters.cairoCalendar(updatedTime)
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, cal.get(Calendar.MONTH))
        assertEquals(10, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, cal.get(Calendar.MINUTE))
    }

    @Test
    fun `report calculation aggregates period income expenses charity and savings`() {
        val monthKey = "2026-11"
        val (start, end) = Formatters.monthBounds(monthKey)
        val date = sampleMonthMillis(12)
        val report = BudgetCalculator.calculateReport(
            period = ReportPeriod.MONTHLY,
            startMillis = start,
            endMillis = end,
            budgetCategories = defaultBudgets(),
            incomes = listOf(IncomeEntity(1, 7500.0, "المعاش", date)),
            expenses = listOf(ExpenseEntity(1, 1200.0, ExpenseCategory.ELECTRICITY.name, "فاتورة", PaymentMethod.CASH.name, date)),
            charities = listOf(CharityRecordEntity(1, 300.0, "كفالة", "", date)),
            savingsTransactions = listOf(SavingsTransactionEntity(1, SavingsType.DEPOSIT.name, SavingsBucket.EMERGENCY_FUND.name, 1000.0, "طوارئ", date))
        )

        assertEquals(7500.0, report.totalIncome, 0.01)
        assertEquals(1200.0, report.totalExpenses, 0.01)
        assertEquals(300.0, report.totalCharity, 0.01)
        assertEquals(1000.0, report.totalNetSavings, 0.01)
    }
}
