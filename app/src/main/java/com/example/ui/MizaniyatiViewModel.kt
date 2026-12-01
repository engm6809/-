package com.example.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppConfigEntity
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.CharityRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.RationItemEntity
import com.example.data.local.ReportExporter
import com.example.data.local.SavingsTransactionEntity
import com.example.data.repository.MizaniyatiRepository
import com.example.domain.BudgetCalculator
import com.example.domain.BudgetGroupKey
import com.example.domain.DashboardSummary
import com.example.domain.Formatters
import com.example.domain.HomeSafetyAnalysis
import com.example.domain.RationPurchaseType
import com.example.domain.RationSummary
import com.example.domain.ReportData
import com.example.domain.ReportPeriod
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import com.example.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedMonthKey: String = Formatters.currentMonthKey(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val config: AppConfigEntity = AppConfigEntity(),
    val budgetCategories: List<BudgetCategoryEntity> = emptyList(),
    val allIncomes: List<IncomeEntity> = emptyList(),
    val monthIncomes: List<IncomeEntity> = emptyList(),
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val monthExpenses: List<ExpenseEntity> = emptyList(),
    val allCharities: List<CharityRecordEntity> = emptyList(),
    val monthCharities: List<CharityRecordEntity> = emptyList(),
    val allSavings: List<SavingsTransactionEntity> = emptyList(),
    val allRationItems: List<RationItemEntity> = emptyList(),
    val monthRationItems: List<RationItemEntity> = emptyList(),
    val dashboard: DashboardSummary = BudgetCalculator.calculateDashboard(
        monthKey = Formatters.currentMonthKey(),
        config = AppConfigEntity(),
        budgetCategories = emptyList(),
        incomes = emptyList(),
        expenses = emptyList(),
        charities = emptyList(),
        savingsTransactions = emptyList()
    ),
    val rationSummary: RationSummary = RationSummary(200.0, 0.0, 200.0, 0.0, 0.0, 0, 0),
    val homeSafety: HomeSafetyAnalysis = BudgetCalculator.calculateHomeSafety(
        monthKey = Formatters.currentMonthKey(),
        dashboard = BudgetCalculator.calculateDashboard(
            monthKey = Formatters.currentMonthKey(),
            config = AppConfigEntity(),
            budgetCategories = emptyList(),
            incomes = emptyList(),
            expenses = emptyList(),
            charities = emptyList(),
            savingsTransactions = emptyList()
        ),
        expenses = emptyList(),
        rationSummary = RationSummary(200.0, 0.0, 200.0, 0.0, 0.0, 0, 0)
    ),
    val reportPeriod: ReportPeriod = ReportPeriod.MONTHLY,
    val customReportStartMillis: Long = Formatters.monthBounds(Formatters.currentMonthKey()).first,
    val customReportEndMillis: Long = Formatters.monthBounds(Formatters.currentMonthKey()).second,
    val reportData: ReportData = BudgetCalculator.calculateReport(
        period = ReportPeriod.MONTHLY,
        startMillis = Formatters.monthBounds(Formatters.currentMonthKey()).first,
        endMillis = Formatters.monthBounds(Formatters.currentMonthKey()).second,
        budgetCategories = emptyList(),
        incomes = emptyList(),
        expenses = emptyList(),
        charities = emptyList(),
        savingsTransactions = emptyList()
    )
)

private data class RawDatabaseSnapshot(
    val config: AppConfigEntity,
    val budgets: List<BudgetCategoryEntity>,
    val incomes: List<IncomeEntity>,
    val expenses: List<ExpenseEntity>,
    val charities: List<CharityRecordEntity>,
    val savings: List<SavingsTransactionEntity>,
    val rations: List<RationItemEntity>
)

private data class ViewSelectionState(
    val monthKey: String,
    val themeMode: ThemeMode,
    val reportPeriod: ReportPeriod,
    val customStart: Long,
    val customEnd: Long
)

class MizaniyatiViewModel(
    private val repository: MizaniyatiRepository
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(Formatters.currentMonthKey())
    private val _reportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    private val _customStart = MutableStateFlow(Formatters.monthBounds(Formatters.currentMonthKey()).first)
    private val _customEnd = MutableStateFlow(Formatters.monthBounds(Formatters.currentMonthKey()).second)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    private val rawPart1 = combine(
        repository.configFlow,
        repository.budgetCategoriesFlow,
        repository.incomesFlow,
        repository.expensesFlow
    ) { config, budgets, incomes, expenses ->
        listOf(config, budgets, incomes, expenses)
    }

    private val rawSnapshotFlow = combine(
        rawPart1,
        repository.charitiesFlow,
        repository.savingsFlow,
        repository.rationItemsFlow
    ) { part1, charities, savings, rations ->
        @Suppress("UNCHECKED_CAST")
        RawDatabaseSnapshot(
            config = part1[0] as AppConfigEntity,
            budgets = part1[1] as List<BudgetCategoryEntity>,
            incomes = part1[2] as List<IncomeEntity>,
            expenses = part1[3] as List<ExpenseEntity>,
            charities = charities,
            savings = savings,
            rations = rations
        )
    }

    private val selectionFlow = combine(
        _selectedMonthKey,
        repository.themeModeFlow,
        _reportPeriod,
        _customStart,
        _customEnd
    ) { monthKey, themeMode, period, start, end ->
        ViewSelectionState(monthKey, themeMode, period, start, end)
    }

    val uiState: StateFlow<MainUiState> = combine(rawSnapshotFlow, selectionFlow) { db, sel ->
        val monthKey = sel.monthKey
        val monthIncomes = db.incomes
            .filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
            .sortedWith(compareByDescending<IncomeEntity> { it.dateMillis }.thenByDescending { it.id })
        val monthExpenses = db.expenses
            .filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
            .sortedWith(compareByDescending<ExpenseEntity> { it.dateMillis }.thenByDescending { it.id })
        val monthCharities = db.charities
            .filter { Formatters.monthKeyFromMillis(it.dateMillis) == monthKey }
            .sortedWith(compareByDescending<CharityRecordEntity> { it.dateMillis }.thenByDescending { it.id })
        val monthRations = db.rations
            .filter { it.monthKey == monthKey }
            .sortedWith(compareByDescending<RationItemEntity> { it.dateMillis }.thenByDescending { it.id })

        val dashboard = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = db.config,
            budgetCategories = db.budgets,
            incomes = db.incomes,
            expenses = db.expenses,
            charities = db.charities,
            savingsTransactions = db.savings
        )

        val rationSummary = BudgetCalculator.calculateRationSummary(
            monthKey = monthKey,
            config = db.config,
            rationItems = db.rations
        )

        val homeSafety = BudgetCalculator.calculateHomeSafety(
            monthKey = monthKey,
            dashboard = dashboard,
            expenses = db.expenses,
            rationSummary = rationSummary
        )

        val (reportStart, reportEnd) = if (sel.reportPeriod == ReportPeriod.CUSTOM) {
            minOf(sel.customStart, sel.customEnd) to maxOf(sel.customStart, sel.customEnd)
        } else {
            Formatters.periodBounds(sel.reportPeriod, monthKey)
        }

        val reportData = BudgetCalculator.calculateReport(
            period = sel.reportPeriod,
            startMillis = reportStart,
            endMillis = reportEnd,
            budgetCategories = db.budgets,
            incomes = db.incomes,
            expenses = db.expenses,
            charities = db.charities,
            savingsTransactions = db.savings
        )

        MainUiState(
            isLoading = false,
            selectedMonthKey = monthKey,
            themeMode = sel.themeMode,
            config = db.config,
            budgetCategories = db.budgets,
            allIncomes = db.incomes.sortedWith(compareByDescending<IncomeEntity> { it.dateMillis }.thenByDescending { it.id }),
            monthIncomes = monthIncomes,
            allExpenses = db.expenses.sortedWith(compareByDescending<ExpenseEntity> { it.dateMillis }.thenByDescending { it.id }),
            monthExpenses = monthExpenses,
            allCharities = db.charities.sortedWith(compareByDescending<CharityRecordEntity> { it.dateMillis }.thenByDescending { it.id }),
            monthCharities = monthCharities,
            allSavings = db.savings.sortedWith(compareByDescending<SavingsTransactionEntity> { it.dateMillis }.thenByDescending { it.id }),
            allRationItems = db.rations.sortedWith(compareByDescending<RationItemEntity> { it.dateMillis }.thenByDescending { it.id }),
            monthRationItems = monthRations,
            dashboard = dashboard,
            rationSummary = rationSummary,
            homeSafety = homeSafety,
            reportPeriod = sel.reportPeriod,
            customReportStartMillis = sel.customStart,
            customReportEndMillis = sel.customEnd,
            reportData = reportData
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    fun shiftMonth(delta: Int) {
        val next = Formatters.shiftMonthKey(_selectedMonthKey.value, delta)
        _selectedMonthKey.value = next
        viewModelScope.launch {
            repository.ensureMonthHasPensionIfNeeded(next)
        }
    }

    fun cycleThemeMode() {
        val current = uiState.value.themeMode
        val next = when (current) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setReportPeriod(period: ReportPeriod) {
        _reportPeriod.value = period
    }

    fun setCustomReportRange(startMillis: Long, endMillis: Long) {
        _customStart.value = startMillis
        _customEnd.value = endMillis
        _reportPeriod.value = ReportPeriod.CUSTOM
    }

    // --- Income Actions ---
    fun addIncome(amount: Double, source: String, dateMillis: Long, notes: String) {
        viewModelScope.launch {
            repository.addIncome(amount, source, dateMillis, notes, isMonthlyPension = false)
                .onSuccess { _messages.emit("تمت إضافة الدخل بنجاح") }
                .onFailure { _messages.emit(it.message ?: "تعذر إضافة الدخل") }
        }
    }

    fun updateIncome(income: IncomeEntity) {
        viewModelScope.launch {
            repository.updateIncome(income)
                .onSuccess { _messages.emit("تم تحديث بيانات الدخل") }
                .onFailure { _messages.emit(it.message ?: "تعذر تحديث الدخل") }
        }
    }

    fun updateMonthlyPension(newAmount: Double) {
        viewModelScope.launch {
            repository.updateMonthlyPension(_selectedMonthKey.value, newAmount)
                .onSuccess { _messages.emit("تم تحديث قيمة المعاش الشهري") }
                .onFailure { _messages.emit(it.message ?: "تعذر تحديث المعاش") }
        }
    }

    fun deleteIncome(income: IncomeEntity) {
        viewModelScope.launch {
            repository.deleteIncome(income)
            _messages.emit("تم حذف سجل الدخل")
        }
    }

    // --- Expense Actions ---
    fun addExpense(
        amount: Double,
        category: String,
        description: String,
        paymentMethod: String,
        dateMillis: Long
    ) {
        viewModelScope.launch {
            repository.addExpense(amount, category, description, paymentMethod, dateMillis)
                .onSuccess { _messages.emit("تم تسجيل المصروف بنجاح") }
                .onFailure { _messages.emit(it.message ?: "تعذر تسجيل المصروف") }
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.updateExpense(expense)
                .onSuccess { _messages.emit("تم تعديل المصروف بنجاح") }
                .onFailure { _messages.emit(it.message ?: "تعذر تعديل المصروف") }
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _messages.emit("تم حذف المصروف")
        }
    }

    // --- Charity Actions ---
    fun addCharity(amount: Double, recipient: String, notes: String, dateMillis: Long) {
        viewModelScope.launch {
            repository.addCharity(amount, recipient, notes, dateMillis)
                .onSuccess { _messages.emit("تقبل الله صدقتكم — تم التسجيل") }
                .onFailure { _messages.emit(it.message ?: "تعذر تسجيل الصدقة") }
        }
    }

    fun updateCharity(charity: CharityRecordEntity) {
        viewModelScope.launch {
            repository.updateCharity(charity)
                .onSuccess { _messages.emit("تم تحديث سجل الصدقة") }
                .onFailure { _messages.emit(it.message ?: "تعذر تحديث الصدقة") }
        }
    }

    fun deleteCharity(charity: CharityRecordEntity) {
        viewModelScope.launch {
            repository.deleteCharity(charity)
            _messages.emit("تم حذف سجل الصدقة")
        }
    }

    fun updateCharityBudget(newBudget: Double) {
        viewModelScope.launch {
            repository.updateCharityBudget(newBudget)
                .onSuccess { _messages.emit("تم تحديث مخصص الصدقة الشهري") }
                .onFailure { _messages.emit(it.message ?: "تعذر تحديث ميزانية الصدقة") }
        }
    }

    // --- Savings & Emergency Actions ---
    fun addSavingsTransaction(
        type: SavingsType,
        bucket: SavingsBucket,
        amount: Double,
        reason: String,
        dateMillis: Long
    ) {
        viewModelScope.launch {
            repository.addSavingsTransaction(type, bucket, amount, reason, dateMillis)
                .onSuccess {
                    val label = if (type == SavingsType.DEPOSIT) "الإيداع" else "السحب"
                    _messages.emit("تم تسجيل $label بنجاح")
                }
                .onFailure { _messages.emit(it.message ?: "تعذر تسجيل العملية") }
        }
    }

    fun deleteSavingsTransaction(tx: SavingsTransactionEntity) {
        viewModelScope.launch {
            repository.deleteSavingsTransaction(tx)
            _messages.emit("تم حذف العملية من السجل")
        }
    }

    fun updateSavingsGoals(emergencyGoal: Double, monthlySavingsGoal: Double) {
        viewModelScope.launch {
            repository.updateSavingsGoals(emergencyGoal, monthlySavingsGoal)
                .onSuccess { _messages.emit("تم تحديث أهداف الادخار والطوارئ") }
                .onFailure { _messages.emit(it.message ?: "تعذر تحديث الأهداف") }
        }
    }

    // --- Budget Allocation Actions ---
    fun updateBudgetAllocations(amounts: Map<BudgetGroupKey, Double>) {
        viewModelScope.launch {
            repository.updateBudgetAllocations(amounts)
                .onSuccess { _messages.emit("تم حفظ بنود الميزانية") }
                .onFailure { _messages.emit(it.message ?: "تعذر حفظ الميزانية") }
        }
    }

    fun resetBudgetsToDefault() {
        viewModelScope.launch {
            repository.resetBudgetsToDefault()
                .onSuccess { _messages.emit("تمت استعادة الميزانية الافتراضية (7500 ج.م)") }
                .onFailure { _messages.emit(it.message ?: "تعذر إعادة الضبط") }
        }
    }

    // --- Ration Actions ---
    fun addRationItem(
        name: String,
        quantity: Double,
        unit: String,
        subsidizedPrice: Double,
        marketPrice: Double,
        purchaseType: RationPurchaseType,
        dateMillis: Long,
        allowDuplicateOverride: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addRationItem(
                name, quantity, unit, subsidizedPrice, marketPrice, purchaseType, dateMillis, allowDuplicateOverride
            )
                .onSuccess { _messages.emit("تمت إضافة السلعة لسجل التموين") }
                .onFailure { _messages.emit(it.message ?: "تعذر إضافة السلعة") }
        }
    }

    fun updateRationItem(item: RationItemEntity) {
        viewModelScope.launch {
            repository.updateRationItem(item)
                .onSuccess { _messages.emit("تم تحديث بيانات السلعة") }
                .onFailure { _messages.emit(it.message ?: "تعذر التحديث") }
        }
    }

    fun deleteRationItem(item: RationItemEntity) {
        viewModelScope.launch {
            repository.deleteRationItem(item)
            _messages.emit("تم حذف السلعة من التموين")
        }
    }

    fun updateRationAllowance(newAllowance: Double) {
        viewModelScope.launch {
            repository.updateRationAllowance(newAllowance)
                .onSuccess { _messages.emit("تم تحديث رصيد بطاقة التموين الشهري") }
                .onFailure { _messages.emit(it.message ?: "تعذر التحديث") }
        }
    }

    // --- Backup & Export ---
    fun exportBackupJsonToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("تعذر فتح الملف للحفظ")
                }
            }
                .onSuccess { _messages.emit("تم حفظ النسخة الاحتياطية بنجاح") }
                .onFailure { _messages.emit("فشل حفظ النسخة الاحتياطية: ${it.message}") }
        }
    }

    fun restoreBackupJsonFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("تعذر قراءة ملف النسخة الاحتياطية")
                }
                repository.importBackupJson(json).getOrThrow()
            }
                .onSuccess { _messages.emit("تمت استعادة جميع البيانات بنجاح") }
                .onFailure { _messages.emit("فشل الاستعادة: ${it.message}") }
        }
    }

    fun exportCsvReportToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            runCatching {
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.writeCsvReport(
                            outputStream = out,
                            reportData = state.reportData,
                            expenses = state.allExpenses,
                            incomes = state.allIncomes,
                            charities = state.allCharities,
                            savings = state.allSavings
                        )
                    } ?: error("تعذر إنشاء ملف CSV")
                }
            }
                .onSuccess { _messages.emit("تم تصدير تقرير Excel (CSV) بنجاح") }
                .onFailure { _messages.emit("فشل تصدير CSV: ${it.message}") }
        }
    }

    fun exportPdfReportToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            val state = uiState.value
            runCatching {
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.writePdfReport(
                            outputStream = out,
                            reportData = state.reportData,
                            expenses = state.allExpenses
                        )
                    } ?: error("تعذر إنشاء ملف PDF")
                }
            }
                .onSuccess { _messages.emit("تم تصدير تقرير PDF بنجاح") }
                .onFailure { _messages.emit("فشل تصدير PDF: ${it.message}") }
        }
    }
}

class MizaniyatiViewModelFactory(
    private val repository: MizaniyatiRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MizaniyatiViewModel::class.java)) {
            return MizaniyatiViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
