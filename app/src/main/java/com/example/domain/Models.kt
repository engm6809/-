package com.example.domain

enum class ThemeMode(val labelAr: String) {
    LIGHT("الوضع الفاتح"),
    DARK("الوضع الداكن"),
    SYSTEM("الوضع التلقائي")
}

enum class BudgetGroupKey(
    val titleAr: String,
    val defaultAmount: Double,
    val sortOrder: Int,
    val isSpendableCategory: Boolean
) {
    FOOD_GROCERIES("الأكل والمشتريات", 4000.0, 0, true),
    BILLS("الفواتير", 800.0, 1, true),
    CLEANING_HOME("المنظفات واحتياجات البيت", 400.0, 2, true),
    TRANSPORT_PERSONAL("المواصلات والاحتياجات الشخصية", 500.0, 3, true),
    CHARITY("الصدقة", 300.0, 4, false),
    SAVINGS_EMERGENCY("الادخار والطوارئ", 1000.0, 5, false),
    FLEX_RESERVE("الاحتياطي المرن", 500.0, 6, true);

    companion object {
        fun fromKey(key: String): BudgetGroupKey =
            entries.find { it.name == key } ?: FLEX_RESERVE
    }
}

enum class ExpenseCategory(
    val titleAr: String,
    val budgetGroup: BudgetGroupKey
) {
    FOOD("الأكل", BudgetGroupKey.FOOD_GROCERIES),
    RATION("التموين", BudgetGroupKey.FOOD_GROCERIES),
    MEAT("اللحوم", BudgetGroupKey.FOOD_GROCERIES),
    POULTRY("الفراخ", BudgetGroupKey.FOOD_GROCERIES),
    VEGETABLES("الخضار", BudgetGroupKey.FOOD_GROCERIES),
    FRUITS("الفاكهة", BudgetGroupKey.FOOD_GROCERIES),
    BILLS("الفواتير", BudgetGroupKey.BILLS),
    ELECTRICITY("الكهرباء", BudgetGroupKey.BILLS),
    WATER("المياه", BudgetGroupKey.BILLS),
    GAS("الغاز", BudgetGroupKey.BILLS),
    INTERNET("الإنترنت", BudgetGroupKey.BILLS),
    CLEANING("المنظفات", BudgetGroupKey.CLEANING_HOME),
    TRANSPORT("المواصلات", BudgetGroupKey.TRANSPORT_PERSONAL),
    CLOTHES("الملابس", BudgetGroupKey.TRANSPORT_PERSONAL),
    PERSONAL("الاحتياجات الشخصية", BudgetGroupKey.TRANSPORT_PERSONAL),
    OTHER("أخرى", BudgetGroupKey.FLEX_RESERVE);

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.find { it.name == name || it.titleAr == name } ?: OTHER
    }
}

enum class PaymentMethod(val titleAr: String) {
    CASH("نقدي"),
    BANK_CARD("بطاقة بنكية"),
    E_WALLET("محفظة إلكترونية"),
    RATION_CARD("بطاقة التموين");

    companion object {
        fun fromName(name: String): PaymentMethod =
            entries.find { it.name == name || it.titleAr == name } ?: CASH
    }
}

enum class SavingsType(val titleAr: String) {
    DEPOSIT("إيداع"),
    WITHDRAWAL("سحب");

    companion object {
        fun fromName(name: String): SavingsType =
            entries.find { it.name == name } ?: DEPOSIT
    }
}

enum class SavingsBucket(val titleAr: String) {
    EMERGENCY_FUND("صندوق الطوارئ"),
    GENERAL_SAVINGS("ادخار عام");

    companion object {
        fun fromName(name: String): SavingsBucket =
            entries.find { it.name == name } ?: EMERGENCY_FUND
    }
}

enum class RationPurchaseType(val titleAr: String) {
    RATION_CARD("بطاقة التموين"),
    CASH("شراء نقدي");

    companion object {
        fun fromName(name: String): RationPurchaseType =
            entries.find { it.name == name } ?: RATION_CARD
    }
}

enum class ReportPeriod(val titleAr: String) {
    DAILY("يومي"),
    WEEKLY("أسبوعي"),
    MONTHLY("شهري"),
    CUSTOM("فترة مخصصة")
}

enum class SafetyStatusLevel(val titleAr: String) {
    SAFE("الإنفاق ضمن الحدود الآمنة"),
    WARNING("اقتراب من حد الميزانية"),
    OVER_BUDGET("تجاوز الميزانية المخططة")
}

data class CategoryBudgetStatus(
    val key: BudgetGroupKey,
    val titleAr: String,
    val plannedAmount: Double,
    val spentAmount: Double,
    val remainingAmount: Double,
    val usageRatio: Float
)

data class DashboardSummary(
    val totalIncome: Double,
    val totalExpenses: Double,
    val availableBalance: Double,
    val charityGivenThisMonth: Double,
    val charityGivenThisYear: Double,
    val charityReservedRemaining: Double,
    val totalSavingsNet: Double,
    val emergencyFundBalance: Double,
    val emergencyFundGoal: Double,
    val emergencyGoalProgress: Float,
    val monthlySavingsNet: Double,
    val monthlySavingsGoal: Double,
    val categoryStatuses: List<CategoryBudgetStatus>
)

data class SafetyAlert(
    val title: String,
    val message: String,
    val isCritical: Boolean
)

data class HomeSafetyAnalysis(
    val statusLevel: SafetyStatusLevel,
    val dailyAverageSpending: Double,
    val recommendedDailyTarget: Double,
    val estimatedDaysCovered: Int,
    val safeExtraPurchaseAmount: Double,
    val estimatedEndOfMonthSavings: Double,
    val protectedReservesTotal: Double,
    val alerts: List<SafetyAlert>,
    val suggestions: List<String>
)

data class RationSummary(
    val monthlyAllowance: Double,
    val rationCardSpent: Double,
    val rationRemainingBalance: Double,
    val cashSpent: Double,
    val totalSavedByRation: Double,
    val rationItemCount: Int,
    val cashItemCount: Int
)

data class CategoryBreakdownItem(
    val category: ExpenseCategory,
    val amount: Double,
    val percentage: Float
)

data class BudgetComparisonItem(
    val titleAr: String,
    val planned: Double,
    val actual: Double
)

data class ReportData(
    val period: ReportPeriod,
    val startMillis: Long,
    val endMillis: Long,
    val totalIncome: Double,
    val totalExpenses: Double,
    val totalCharity: Double,
    val totalNetSavings: Double,
    val expenseBreakdown: List<CategoryBreakdownItem>,
    val budgetComparison: List<BudgetComparisonItem>
)
