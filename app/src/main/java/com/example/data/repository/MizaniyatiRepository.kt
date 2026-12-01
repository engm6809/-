package com.example.data.repository

import com.example.data.local.AppConfigEntity
import com.example.data.local.BackupManager
import com.example.data.local.BackupPayload
import com.example.data.local.BudgetCategoryEntity
import com.example.data.local.CharityRecordEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.IncomeEntity
import com.example.data.local.MizaniyatiDatabase
import com.example.data.local.RationItemEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.ThemePreferences
import com.example.domain.BudgetGroupKey
import com.example.domain.Formatters
import com.example.domain.RationPurchaseType
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MizaniyatiRepository(
    private val db: MizaniyatiDatabase,
    private val themePreferences: ThemePreferences
) {
    val configFlow: Flow<AppConfigEntity> = db.appConfigDao().observeConfig()
        .map { it ?: AppConfigEntity() }

    val budgetCategoriesFlow: Flow<List<BudgetCategoryEntity>> = db.budgetCategoryDao().observeAll()
    val incomesFlow: Flow<List<IncomeEntity>> = db.incomeDao().observeAll()
    val expensesFlow: Flow<List<ExpenseEntity>> = db.expenseDao().observeAll()
    val charitiesFlow: Flow<List<CharityRecordEntity>> = db.charityDao().observeAll()
    val savingsFlow: Flow<List<SavingsTransactionEntity>> = db.savingsDao().observeAll()
    val rationItemsFlow: Flow<List<RationItemEntity>> = db.rationDao().observeAll()
    val themeModeFlow: Flow<ThemeMode> = themePreferences.themeModeFlow

    suspend fun setThemeMode(mode: ThemeMode) {
        themePreferences.setThemeMode(mode)
    }

    /**
     * Ensures default configuration, 7500 EGP budget allocation, and monthly 7500 EGP pension
     * exist for the current month without creating duplicates.
     */
    suspend fun ensureInitialized(nowMillis: Long = System.currentTimeMillis()) {
        val currentMonthKey = Formatters.currentMonthKey(nowMillis)
        val existingConfig = db.appConfigDao().getConfigOnce()
        val config = existingConfig ?: AppConfigEntity(lastSeededMonthKey = "")

        val existingBudgets = db.budgetCategoryDao().getAllOnce()
        if (existingBudgets.isEmpty()) {
            val defaults = BudgetGroupKey.entries.map { key ->
                BudgetCategoryEntity(
                    key = key.name,
                    titleAr = key.titleAr,
                    plannedAmount = key.defaultAmount,
                    sortOrder = key.sortOrder
                )
            }
            db.budgetCategoryDao().upsertAll(defaults)
        }

        val allIncomes = db.incomeDao().getAllOnce()
        val hasPensionThisMonth = allIncomes.any {
            it.isMonthlyPension && Formatters.monthKeyFromMillis(it.dateMillis) == currentMonthKey
        }
        if (!hasPensionThisMonth && config.lastSeededMonthKey != currentMonthKey) {
            db.incomeDao().insert(
                IncomeEntity(
                    amount = config.defaultMonthlyPension,
                    source = "المعاش الشهري",
                    dateMillis = nowMillis,
                    notes = "المعاش الشهري التلقائي للأسرة",
                    isMonthlyPension = true,
                    createdAt = nowMillis
                )
            )
            db.appConfigDao().upsert(config.copy(lastSeededMonthKey = currentMonthKey))
        } else if (existingConfig == null) {
            db.appConfigDao().upsert(config)
        }
    }

    suspend fun ensureMonthHasPensionIfNeeded(monthKey: String) {
        val config = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        val allIncomes = db.incomeDao().getAllOnce()
        val hasPension = allIncomes.any {
            it.isMonthlyPension && Formatters.monthKeyFromMillis(it.dateMillis) == monthKey
        }
        if (!hasPension && monthKey == Formatters.currentMonthKey()) {
            val (startOfMonth, _) = Formatters.monthBounds(monthKey)
            db.incomeDao().insert(
                IncomeEntity(
                    amount = config.defaultMonthlyPension,
                    source = "المعاش الشهري",
                    dateMillis = maxOf(startOfMonth, System.currentTimeMillis()),
                    notes = "المعاش الشهري للأسرة",
                    isMonthlyPension = true
                )
            )
            db.appConfigDao().upsert(config.copy(lastSeededMonthKey = monthKey))
        }
    }

    suspend fun addIncome(
        amount: Double,
        source: String,
        dateMillis: Long,
        notes: String,
        isMonthlyPension: Boolean = false
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "يجب أن يكون مبلغ الدخل أكبر من صفر" }
        val cleanSource = source.trim()
        require(cleanSource.isNotEmpty()) { "يرجى إدخال مصدر الدخل" }

        // Prevent duplicate accidental tap within 5 seconds
        val now = System.currentTimeMillis()
        val recentDup = db.incomeDao().getAllOnce().any {
            it.amount == amount &&
                it.source == cleanSource &&
                it.dateMillis == dateMillis &&
                (now - it.createdAt) < 5000L
        }
        require(!recentDup) { "تم تسجيل هذه العملية بالفعل قبل لحظات" }

        db.incomeDao().insert(
            IncomeEntity(
                amount = amount,
                source = cleanSource,
                dateMillis = dateMillis,
                notes = notes.trim(),
                isMonthlyPension = isMonthlyPension,
                createdAt = now
            )
        )
    }

    suspend fun updateIncome(income: IncomeEntity): Result<Unit> = runCatching {
        require(income.amount > 0.0) { "يجب أن يكون مبلغ الدخل أكبر من صفر" }
        require(income.source.trim().isNotEmpty()) { "يرجى إدخال مصدر الدخل" }
        db.incomeDao().update(income.copy(source = income.source.trim(), notes = income.notes.trim()))
        if (income.isMonthlyPension) {
            val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
            db.appConfigDao().upsert(cfg.copy(defaultMonthlyPension = income.amount))
        }
    }

    suspend fun updateMonthlyPension(monthKey: String, newAmount: Double): Result<Unit> = runCatching {
        require(newAmount > 0.0) { "يجب أن تكون قيمة المعاش أكبر من صفر" }
        val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        db.appConfigDao().upsert(cfg.copy(defaultMonthlyPension = newAmount))

        val existing = db.incomeDao().getAllOnce().find {
            it.isMonthlyPension && Formatters.monthKeyFromMillis(it.dateMillis) == monthKey
        }
        if (existing != null) {
            db.incomeDao().update(existing.copy(amount = newAmount))
        } else {
            val (startOfMonth, _) = Formatters.monthBounds(monthKey)
            db.incomeDao().insert(
                IncomeEntity(
                    amount = newAmount,
                    source = "المعاش الشهري",
                    dateMillis = startOfMonth + 3600_000L,
                    notes = "المعاش الشهري للأسرة",
                    isMonthlyPension = true
                )
            )
        }
    }

    suspend fun deleteIncome(income: IncomeEntity) {
        db.incomeDao().delete(income)
    }

    suspend fun addExpense(
        amount: Double,
        category: String,
        description: String,
        paymentMethod: String,
        dateMillis: Long
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "يجب أن يكون مبلغ المصروف أكبر من صفر" }
        val cleanDesc = description.trim()
        val now = System.currentTimeMillis()
        val duplicate = db.expenseDao().getAllOnce().any {
            it.amount == amount &&
                it.category == category &&
                it.description == cleanDesc &&
                it.dateMillis == dateMillis &&
                (now - it.createdAt) < 5000L
        }
        require(!duplicate) { "تم تسجيل نفس المصروف قبل لحظات؛ تم منع التكرار" }

        db.expenseDao().insert(
            ExpenseEntity(
                amount = amount,
                category = category,
                description = cleanDesc,
                paymentMethod = paymentMethod,
                dateMillis = dateMillis,
                createdAt = now
            )
        )
    }

    suspend fun updateExpense(expense: ExpenseEntity): Result<Unit> = runCatching {
        require(expense.amount > 0.0) { "يجب أن يكون مبلغ المصروف أكبر من صفر" }
        db.expenseDao().update(expense.copy(description = expense.description.trim()))
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        db.expenseDao().delete(expense)
    }

    suspend fun addCharity(
        amount: Double,
        recipient: String,
        notes: String,
        dateMillis: Long
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "يجب أن يكون مبلغ الصدقة أكبر من صفر" }
        val now = System.currentTimeMillis()
        val cleanRecipient = recipient.trim()
        val dup = db.charityDao().getAllOnce().any {
            it.amount == amount &&
                it.recipient == cleanRecipient &&
                it.dateMillis == dateMillis &&
                (now - it.createdAt) < 5000L
        }
        require(!dup) { "تم تسجيل الصدقة قبل لحظات؛ تم منع التكرار" }

        db.charityDao().insert(
            CharityRecordEntity(
                amount = amount,
                recipient = cleanRecipient,
                notes = notes.trim(),
                dateMillis = dateMillis,
                createdAt = now
            )
        )
    }

    suspend fun updateCharity(charity: CharityRecordEntity): Result<Unit> = runCatching {
        require(charity.amount > 0.0) { "يجب أن يكون مبلغ الصدقة أكبر من صفر" }
        db.charityDao().update(
            charity.copy(recipient = charity.recipient.trim(), notes = charity.notes.trim())
        )
    }

    suspend fun deleteCharity(charity: CharityRecordEntity) {
        db.charityDao().delete(charity)
    }

    suspend fun updateCharityBudget(newBudget: Double): Result<Unit> = runCatching {
        require(newBudget >= 0.0) { "ميزانية الصدقة لا يمكن أن تكون سالبة" }
        val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        db.appConfigDao().upsert(cfg.copy(monthlyCharityBudget = newBudget))
        db.budgetCategoryDao().upsert(
            BudgetCategoryEntity(
                key = BudgetGroupKey.CHARITY.name,
                titleAr = BudgetGroupKey.CHARITY.titleAr,
                plannedAmount = newBudget,
                sortOrder = BudgetGroupKey.CHARITY.sortOrder
            )
        )
    }

    suspend fun addSavingsTransaction(
        type: SavingsType,
        bucket: SavingsBucket,
        amount: Double,
        reason: String,
        dateMillis: Long
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "يجب أن يكون المبلغ أكبر من صفر" }
        val cleanReason = reason.trim()
        require(cleanReason.isNotEmpty()) { "يرجى ذكر سبب الإيداع أو السحب" }

        val allTxs = db.savingsDao().getAllOnce()
        if (type == SavingsType.WITHDRAWAL) {
            val currentBucketBalance = allTxs
                .filter { SavingsBucket.fromName(it.bucket) == bucket }
                .sumOf {
                    if (SavingsType.fromName(it.type) == SavingsType.DEPOSIT) it.amount else -it.amount
                }
            require(amount <= currentBucketBalance) {
                "الرصيد المتاح في ${bucket.titleAr} (${Formatters.formatEgp(currentBucketBalance)}) لا يكفي للسحب"
            }
        }

        val now = System.currentTimeMillis()
        val dup = allTxs.any {
            it.type == type.name &&
                it.bucket == bucket.name &&
                it.amount == amount &&
                it.reason == cleanReason &&
                it.dateMillis == dateMillis &&
                (now - it.createdAt) < 5000L
        }
        require(!dup) { "تم تسجيل هذه العملية قبل لحظات؛ تم منع التكرار" }

        db.savingsDao().insert(
            SavingsTransactionEntity(
                type = type.name,
                bucket = bucket.name,
                amount = amount,
                reason = cleanReason,
                dateMillis = dateMillis,
                createdAt = now
            )
        )
    }

    suspend fun deleteSavingsTransaction(tx: SavingsTransactionEntity) {
        db.savingsDao().delete(tx)
    }

    suspend fun updateSavingsGoals(emergencyGoal: Double, monthlySavingsGoal: Double): Result<Unit> = runCatching {
        require(emergencyGoal > 0.0) { "هدف صندوق الطوارئ يجب أن يكون أكبر من صفر" }
        require(monthlySavingsGoal >= 0.0) { "هدف الادخار الشهري لا يمكن أن يكون سالبًا" }
        val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        db.appConfigDao().upsert(
            cfg.copy(emergencyFundGoal = emergencyGoal, monthlySavingsGoal = monthlySavingsGoal)
        )
        db.budgetCategoryDao().upsert(
            BudgetCategoryEntity(
                key = BudgetGroupKey.SAVINGS_EMERGENCY.name,
                titleAr = BudgetGroupKey.SAVINGS_EMERGENCY.titleAr,
                plannedAmount = monthlySavingsGoal,
                sortOrder = BudgetGroupKey.SAVINGS_EMERGENCY.sortOrder
            )
        )
    }

    suspend fun updateBudgetAllocations(amountsByKey: Map<BudgetGroupKey, Double>): Result<Unit> = runCatching {
        amountsByKey.values.forEach {
            require(it >= 0.0) { "لا يمكن إدخال قيمة سالبة لأي بند" }
        }
        val entities = BudgetGroupKey.entries.map { key ->
            BudgetCategoryEntity(
                key = key.name,
                titleAr = key.titleAr,
                plannedAmount = amountsByKey[key] ?: key.defaultAmount,
                sortOrder = key.sortOrder
            )
        }
        db.budgetCategoryDao().upsertAll(entities)

        val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        db.appConfigDao().upsert(
            cfg.copy(
                monthlyCharityBudget = amountsByKey[BudgetGroupKey.CHARITY] ?: cfg.monthlyCharityBudget,
                monthlySavingsGoal = amountsByKey[BudgetGroupKey.SAVINGS_EMERGENCY] ?: cfg.monthlySavingsGoal
            )
        )
    }

    suspend fun resetBudgetsToDefault(): Result<Unit> = runCatching {
        val defaults = BudgetGroupKey.entries.associateWith { it.defaultAmount }
        updateBudgetAllocations(defaults).getOrThrow()
    }

    suspend fun addRationItem(
        name: String,
        quantity: Double,
        unit: String,
        subsidizedPrice: Double,
        marketPrice: Double,
        purchaseType: RationPurchaseType,
        dateMillis: Long,
        allowDuplicateOverride: Boolean = false
    ): Result<Unit> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "يرجى إدخال اسم السلعة" }
        require(quantity > 0.0) { "يجب أن تكون الكمية أكبر من صفر" }
        require(subsidizedPrice >= 0.0 && marketPrice >= 0.0) { "الأسعار لا يمكن أن تكون سالبة" }

        val monthKey = Formatters.monthKeyFromMillis(dateMillis)
        val existingSameMonth = db.rationDao().getAllOnce().filter { it.monthKey == monthKey }
        if (!allowDuplicateOverride && purchaseType == RationPurchaseType.RATION_CARD) {
            val duplicate = existingSameMonth.any {
                RationPurchaseType.fromName(it.purchaseType) == RationPurchaseType.RATION_CARD &&
                    it.name.trim().equals(cleanName, ignoreCase = true)
            }
            require(!duplicate) {
                "تم تسجيل صرف «$cleanName» بالفعل هذا الشهر على بطاقة التموين لمنع التكرار دون حاجة"
            }
        }

        db.rationDao().insert(
            RationItemEntity(
                name = cleanName,
                quantity = quantity,
                unit = unit.trim().ifBlank { "وحدة" },
                subsidizedPrice = subsidizedPrice,
                marketPrice = marketPrice,
                purchaseType = purchaseType.name,
                dateMillis = dateMillis,
                monthKey = monthKey
            )
        )
    }

    suspend fun updateRationItem(item: RationItemEntity): Result<Unit> = runCatching {
        require(item.name.trim().isNotEmpty()) { "يرجى إدخال اسم السلعة" }
        require(item.quantity > 0.0) { "يجب أن تكون الكمية أكبر من صفر" }
        require(item.subsidizedPrice >= 0.0 && item.marketPrice >= 0.0) { "الأسعار لا يمكن أن تكون سالبة" }
        db.rationDao().update(
            item.copy(
                name = item.name.trim(),
                unit = item.unit.trim().ifBlank { "وحدة" },
                monthKey = Formatters.monthKeyFromMillis(item.dateMillis)
            )
        )
    }

    suspend fun deleteRationItem(item: RationItemEntity) {
        db.rationDao().delete(item)
    }

    suspend fun updateRationAllowance(newAllowance: Double): Result<Unit> = runCatching {
        require(newAllowance >= 0.0) { "رصيد التموين لا يمكن أن يكون سالبًا" }
        val cfg = db.appConfigDao().getConfigOnce() ?: AppConfigEntity()
        db.appConfigDao().upsert(cfg.copy(rationMonthlyAllowance = newAllowance))
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            config = db.appConfigDao().getConfigOnce() ?: AppConfigEntity(),
            budgets = db.budgetCategoryDao().getAllOnce(),
            incomes = db.incomeDao().getAllOnce(),
            expenses = db.expenseDao().getAllOnce(),
            charities = db.charityDao().getAllOnce(),
            savings = db.savingsDao().getAllOnce(),
            rationItems = db.rationDao().getAllOnce()
        )
        return BackupManager.serializeToJson(payload)
    }

    suspend fun importBackupJson(jsonString: String): Result<Unit> = runCatching {
        val payload = BackupManager.parseFromJson(jsonString)
        BackupManager.restoreIntoDatabase(db, payload)
    }
}
