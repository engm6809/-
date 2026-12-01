package com.example.domain

import com.example.data.local.AppConfigEntity
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.CharityRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RationItemEntity
import com.example.data.local.SavingsTransactionEntity
import kotlin.math.floor
import kotlin.math.max

/**
 * Pure financial calculation engine for Mizaniyati.
 *
 * Cash-basis & zero-double-counting rules:
 * - Setting a monthly target for Charity or Savings does NOT deduct from availableBalance.
 * - Only actual confirmed expenses, actual confirmed charity payments, and actual confirmed
 *   net savings transfers affect availableBalance.
 * - Charity and Savings transfers are never counted as consumer expenses.
 */
object BudgetCalculator {

    fun calculateDashboard(
        monthKey: String,
        config: AppConfigEntity,
        budgetCategories: List<BudgetCategoryEntity>,
        incomes: List<IncomeEntity>,
        expenses: List<ExpenseEntity>,
        charities: List<CharityRecordEntity>,
        savingsTransactions: List<SavingsTransactionEntity>
    ): DashboardSummary {
        val monthIncomes = incomes.filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
        val monthExpenses = expenses.filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
        val monthCharities = charities.filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
        val yearKey = Formatters.yearFromMonthKey(monthKey)
        val yearCharities = charities.filter {
            Formatters.yearFromMonthKey(Formatters.monthKeyFromMillis(it.dateMillis)) == yearKey
        }
        val monthSavings = savingsTransactions.filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }

        val totalIncome = monthIncomes.sumOf { it.amount }
        val totalExpenses = monthExpenses.sumOf { it.amount }

        val charityGivenMonth = monthCharities.sumOf { it.amount }
        val charityGivenYear = yearCharities.sumOf { it.amount }

        val budgetMap = budgetCategories.associateBy { BudgetGroupKey.fromKey(it.key) }
        val charityTarget = budgetMap[BudgetGroupKey.CHARITY]?.plannedAmount ?: config.monthlyCharityBudget
        val charityTargetRemaining = max(0.0, charityTarget - charityGivenMonth)

        val savingsTarget = budgetMap[BudgetGroupKey.SAVINGS_EMERGENCY]?.plannedAmount ?: config.monthlySavingsGoal
        val monthSavingsDeposits = monthSavings
            .filter { SavingsType.fromName(it.type) == SavingsType.DEPOSIT }
            .sumOf { it.amount }
        val monthSavingsWithdrawals = monthSavings
            .filter { SavingsType.fromName(it.type) == SavingsType.WITHDRAWAL }
            .sumOf { it.amount }
        val monthlySavingsNet = monthSavingsDeposits - monthSavingsWithdrawals

        // Total net savings across all time (Emergency Fund + General Savings)
        val allDeposits = savingsTransactions
            .filter { SavingsType.fromName(it.type) == SavingsType.DEPOSIT }
            .sumOf { it.amount }
        val allWithdrawals = savingsTransactions
            .filter { SavingsType.fromName(it.type) == SavingsType.WITHDRAWAL }
            .sumOf { it.amount }
        val totalSavingsNet = max(0.0, allDeposits - allWithdrawals)

        val emergencyDeposits = savingsTransactions
            .filter {
                SavingsBucket.fromName(it.bucket) == SavingsBucket.EMERGENCY_FUND &&
                    SavingsType.fromName(it.type) == SavingsType.DEPOSIT
            }
            .sumOf { it.amount }
        val emergencyWithdrawals = savingsTransactions
            .filter {
                SavingsBucket.fromName(it.bucket) == SavingsBucket.EMERGENCY_FUND &&
                    SavingsType.fromName(it.type) == SavingsType.WITHDRAWAL
            }
            .sumOf { it.amount }
        val emergencyFundBalance = max(0.0, emergencyDeposits - emergencyWithdrawals)
        val emergencyGoal = max(1.0, config.emergencyFundGoal)
        val emergencyProgress = (emergencyFundBalance / emergencyGoal).toFloat().coerceIn(0f, 1f)

        // Only ACTUAL confirmed outflows reduce availableBalance:
        // actual expenses + actual charity given + actual net savings deposited.
        // Targets (charityTargetRemaining / unpaid savingsTarget) are NOT deducted automatically!
        val availableBalance = totalIncome - totalExpenses - charityGivenMonth - monthlySavingsNet

        val categoryStatuses = BudgetGroupKey.entries
            .sortedBy { it.sortOrder }
            .map { groupKey ->
                val planned = budgetMap[groupKey]?.plannedAmount ?: groupKey.defaultAmount
                val spent = when (groupKey) {
                    BudgetGroupKey.CHARITY -> charityGivenMonth
                    BudgetGroupKey.SAVINGS_EMERGENCY -> max(0.0, monthlySavingsNet)
                    else -> monthExpenses
                        .filter { ExpenseCategory.fromName(it.category).budgetGroup == groupKey }
                        .sumOf { it.amount }
                }
                val remaining = planned - spent
                val ratio = if (planned > 0.0) (spent / planned).toFloat() else if (spent > 0.0) 1f else 0f
                CategoryBudgetStatus(
                    key = groupKey,
                    titleAr = groupKey.titleAr,
                    plannedAmount = planned,
                    spentAmount = spent,
                    remainingAmount = remaining,
                    usageRatio = ratio
                )
            }

        return DashboardSummary(
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            availableBalance = availableBalance,
            charityGivenThisMonth = charityGivenMonth,
            charityGivenThisYear = charityGivenYear,
            charityReservedRemaining = charityTargetRemaining,
            totalSavingsNet = totalSavingsNet,
            emergencyFundBalance = emergencyFundBalance,
            emergencyFundGoal = config.emergencyFundGoal,
            emergencyGoalProgress = emergencyProgress,
            monthlySavingsNet = monthlySavingsNet,
            monthlySavingsGoal = savingsTarget,
            categoryStatuses = categoryStatuses
        )
    }

    fun calculateHomeSafety(
        monthKey: String,
        dashboard: DashboardSummary,
        expenses: List<ExpenseEntity>,
        rationSummary: RationSummary,
        nowMillis: Long = System.currentTimeMillis()
    ): HomeSafetyAnalysis {
        val (elapsedDays, totalDays) = Formatters.elapsedAndTotalDaysInMonth(monthKey, nowMillis)
        val remainingDays = max(0, totalDays - elapsedDays)

        val spendableStatuses = dashboard.categoryStatuses.filter { it.key.isSpendableCategory }
        val spendablePlannedTotal = spendableStatuses.sumOf { it.plannedAmount }
        val dailyAverage = if (elapsedDays > 0) dashboard.totalExpenses / elapsedDays else dashboard.totalExpenses
        val recommendedDailyTarget = if (remainingDays > 0) {
            max(0.0, dashboard.availableBalance) / remainingDays
        } else {
            max(0.0, dashboard.availableBalance)
        }

        val estimatedDaysCovered = when {
            dashboard.availableBalance <= 0.0 -> 0
            dailyAverage <= 0.0 -> totalDays
            else -> floor(dashboard.availableBalance / dailyAverage).toInt()
        }

        // Essential remaining allocations excluding FLEX_RESERVE, CHARITY, SAVINGS_EMERGENCY
        val essentialRemainingNeeded = spendableStatuses
            .filter { it.key != BudgetGroupKey.FLEX_RESERVE }
            .sumOf { max(0.0, it.remainingAmount) }

        val safeExtraPurchase = max(0.0, dashboard.availableBalance - essentialRemainingNeeded)

        val projectedRemainingSpend = if (dashboard.totalExpenses > 0.0) {
            dailyAverage * remainingDays
        } else {
            0.0
        }
        val projectedSurplus = max(0.0, dashboard.availableBalance - projectedRemainingSpend)
        val estimatedEomSavings = max(0.0, dashboard.monthlySavingsNet) + projectedSurplus

        val alerts = mutableListOf<SafetyAlert>()
        spendableStatuses.forEach { status ->
            when {
                status.usageRatio > 1.0f -> {
                    val over = status.spentAmount - status.plannedAmount
                    alerts += SafetyAlert(
                        title = "تجاوز ميزانية ${status.titleAr}",
                        message = "تم تجاوز البند بمقدار ${Formatters.formatEgp(over)} عن المخطط (${Formatters.formatEgp(status.plannedAmount)}).",
                        isCritical = true
                    )
                }
                status.usageRatio >= 0.80f -> {
                    alerts += SafetyAlert(
                        title = "اقتراب من حد ${status.titleAr}",
                        message = "تم استهلاك ${Formatters.formatPercent(status.usageRatio)} من ميزانية البند والمتبقي ${Formatters.formatEgp(status.remainingAmount)}.",
                        isCritical = false
                    )
                }
            }
        }

        if (dashboard.availableBalance < 0.0) {
            alerts += SafetyAlert(
                title = "عجز في الرصيد المتاح",
                message = "المصروفات والتحويلات الفعلية تتجاوز الدخل المتاح بمقدار ${Formatters.formatEgp(-dashboard.availableBalance)}.",
                isCritical = true
            )
        }

        val statusLevel = when {
            dashboard.availableBalance < 0.0 ||
                dashboard.totalExpenses > spendablePlannedTotal ||
                alerts.any { it.isCritical } -> SafetyStatusLevel.OVER_BUDGET
            alerts.isNotEmpty() || (remainingDays > 0 && dailyAverage > recommendedDailyTarget * 1.15) ->
                SafetyStatusLevel.WARNING
            else -> SafetyStatusLevel.SAFE
        }

        val suggestions = buildList {
            if (statusLevel == SafetyStatusLevel.OVER_BUDGET || dailyAverage > (spendablePlannedTotal / totalDays)) {
                val targetPerDay = if (remainingDays > 0) {
                    max(0.0, dashboard.availableBalance) / remainingDays
                } else 0.0
                add("متوسط الصرف اليومي (${Formatters.formatEgp(dailyAverage)}) مرتفع؛ حاول الالتزام بحد أقصى ${Formatters.formatEgp(targetPerDay)} يوميًا حتى نهاية الشهر.")
            }
            val monthExpenses = expenses.filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
            val foodStatus = spendableStatuses.find { it.key == BudgetGroupKey.FOOD_GROCERIES }
            if (foodStatus != null && foodStatus.usageRatio >= 0.75f) {
                val meatPoultry = monthExpenses
                    .filter {
                        val cat = ExpenseCategory.fromName(it.category)
                        cat == ExpenseCategory.MEAT || cat == ExpenseCategory.POULTRY
                    }
                    .sumOf { it.amount }
                if (meatPoultry > foodStatus.plannedAmount * 0.35) {
                    add("مصروفات اللحوم والفراخ مرتفعة نسبيًا؛ يمكن تنويع الوجبات بالبقوليات والخضار الموسمية لتقليل الضغط على بند الأكل.")
                } else {
                    add("بند الأكل والمشتريات اقترب من حده؛ يُفضل التخطيط الأسبوعي لقائمة الطعام والشراء من التموين والأسواق الجملة.")
                }
            }
            val billsStatus = spendableStatuses.find { it.key == BudgetGroupKey.BILLS }
            if (billsStatus != null && billsStatus.usageRatio >= 0.85f) {
                add("بند الفواتير مرتفع هذا الشهر؛ راجع استهلاك الكهرباء والإنترنت والغاز لتجنب تجاوز المخصص.")
            }
            if (rationSummary.rationRemainingBalance > 0.0) {
                add("لا يزال لديك رصيد ${Formatters.formatEgp(rationSummary.rationRemainingBalance)} في بطاقة التموين؛ استخدمه في السلع الأساسية لتوفير السيولة النقدية.")
            }
            if (isEmpty()) {
                add("أداء مالي ممتاز! استمر على نفس معدل الإنفاق الهادئ للحفاظ على أهداف الادخار والصدقة.")
            }
        }

        // Actual money safely transferred to savings/emergency fund (never spendable as cash)
        val protectedReserves = dashboard.totalSavingsNet

        return HomeSafetyAnalysis(
            statusLevel = statusLevel,
            dailyAverageSpending = dailyAverage,
            recommendedDailyTarget = recommendedDailyTarget,
            estimatedDaysCovered = estimatedDaysCovered,
            safeExtraPurchaseAmount = safeExtraPurchase,
            estimatedEndOfMonthSavings = estimatedEomSavings,
            protectedReservesTotal = protectedReserves,
            alerts = alerts,
            suggestions = suggestions
        )
    }

    fun calculateRationSummary(
        monthKey: String,
        config: AppConfigEntity,
        rationItems: List<RationItemEntity>
    ): RationSummary {
        val monthItems = rationItems.filter { it.monthKey == monthKey }
        val rationCardItems = monthItems.filter {
            RationPurchaseType.fromName(it.purchaseType) == RationPurchaseType.RATION_CARD
        }
        val cashItems = monthItems.filter {
            RationPurchaseType.fromName(it.purchaseType) == RationPurchaseType.CASH
        }
        val rationCardSpent = rationCardItems.sumOf { it.subsidizedPrice * it.quantity }
        val cashSpent = cashItems.sumOf { it.subsidizedPrice * it.quantity }
        val totalSaved = rationCardItems.sumOf {
            max(0.0, (it.marketPrice - it.subsidizedPrice) * it.quantity)
        }
        val remaining = max(0.0, config.rationMonthlyAllowance - rationCardSpent)

        return RationSummary(
            monthlyAllowance = config.rationMonthlyAllowance,
            rationCardSpent = rationCardSpent,
            rationRemainingBalance = remaining,
            cashSpent = cashSpent,
            totalSavedByRation = totalSaved,
            rationItemCount = rationCardItems.size,
            cashItemCount = cashItems.size
        )
    }

    fun calculateReport(
        period: ReportPeriod,
        startMillis: Long,
        endMillis: Long,
        budgetCategories: List<BudgetCategoryEntity>,
        incomes: List<IncomeEntity>,
        expenses: List<ExpenseEntity>,
        charities: List<CharityRecordEntity>,
        savingsTransactions: List<SavingsTransactionEntity>
    ): ReportData {
        val filteredIncomes = incomes.filter { it.dateMillis in startMillis..endMillis }
        val filteredExpenses = expenses.filter { it.dateMillis in startMillis..endMillis }
        val filteredCharities = charities.filter { it.dateMillis in startMillis..endMillis }
        val filteredSavings = savingsTransactions.filter { it.dateMillis in startMillis..endMillis }

        val totalIncome = filteredIncomes.sumOf { it.amount }
        val totalExpenses = filteredExpenses.sumOf { it.amount }
        val totalCharity = filteredCharities.sumOf { it.amount }
        val deposits = filteredSavings
            .filter { SavingsType.fromName(it.type) == SavingsType.DEPOSIT }
            .sumOf { it.amount }
        val withdrawals = filteredSavings
            .filter { SavingsType.fromName(it.type) == SavingsType.WITHDRAWAL }
            .sumOf { it.amount }
        val totalNetSavings = deposits - withdrawals

        val grouped = filteredExpenses.groupBy { ExpenseCategory.fromName(it.category) }
        val breakdown = grouped.map { (cat, list) ->
            val sum = list.sumOf { it.amount }
            val pct = if (totalExpenses > 0.0) (sum / totalExpenses).toFloat() else 0f
            CategoryBreakdownItem(category = cat, amount = sum, percentage = pct)
        }.sortedByDescending { it.amount }

        val budgetMap = budgetCategories.associateBy { BudgetGroupKey.fromKey(it.key) }
        val comparison = BudgetGroupKey.entries
            .sortedBy { it.sortOrder }
            .map { groupKey ->
                val planned = budgetMap[groupKey]?.plannedAmount ?: groupKey.defaultAmount
                val actual = when (groupKey) {
                    BudgetGroupKey.CHARITY -> totalCharity
                    BudgetGroupKey.SAVINGS_EMERGENCY -> max(0.0, totalNetSavings)
                    else -> filteredExpenses
                        .filter { ExpenseCategory.fromName(it.category).budgetGroup == groupKey }
                        .sumOf { it.amount }
                }
                BudgetComparisonItem(
                    titleAr = groupKey.titleAr,
                    planned = planned,
                    actual = actual
                )
            }

        return ReportData(
            period = period,
            startMillis = startMillis,
            endMillis = endMillis,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            totalCharity = totalCharity,
            totalNetSavings = totalNetSavings,
            expenseBreakdown = breakdown,
            budgetComparison = comparison
        )
    }
}
