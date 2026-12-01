package com.example.data.local

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val config: AppConfigEntity,
    val budgets: List<BudgetCategoryEntity>,
    val incomes: List<IncomeEntity>,
    val expenses: List<ExpenseEntity>,
    val charities: List<CharityRecordEntity>,
    val savings: List<SavingsTransactionEntity>,
    val rationItems: List<RationItemEntity>
)

object BackupManager {
    private const val BACKUP_SCHEMA_VERSION = 1

    fun serializeToJson(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", "Mizaniyati")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("config", JSONObject().apply {
                put("defaultMonthlyPension", payload.config.defaultMonthlyPension)
                put("monthlyCharityBudget", payload.config.monthlyCharityBudget)
                put("emergencyFundGoal", payload.config.emergencyFundGoal)
                put("monthlySavingsGoal", payload.config.monthlySavingsGoal)
                put("rationMonthlyAllowance", payload.config.rationMonthlyAllowance)
                put("lastSeededMonthKey", payload.config.lastSeededMonthKey)
            })

            put("budgets", JSONArray().apply {
                payload.budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("key", b.key)
                        put("titleAr", b.titleAr)
                        put("plannedAmount", b.plannedAmount)
                        put("sortOrder", b.sortOrder)
                    })
                }
            })

            put("incomes", JSONArray().apply {
                payload.incomes.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("amount", i.amount)
                        put("source", i.source)
                        put("dateMillis", i.dateMillis)
                        put("notes", i.notes)
                        put("isMonthlyPension", i.isMonthlyPension)
                        put("createdAt", i.createdAt)
                    })
                }
            })

            put("expenses", JSONArray().apply {
                payload.expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("amount", e.amount)
                        put("category", e.category)
                        put("description", e.description)
                        put("paymentMethod", e.paymentMethod)
                        put("dateMillis", e.dateMillis)
                        put("createdAt", e.createdAt)
                    })
                }
            })

            put("charities", JSONArray().apply {
                payload.charities.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("amount", c.amount)
                        put("recipient", c.recipient)
                        put("notes", c.notes)
                        put("dateMillis", c.dateMillis)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("savings", JSONArray().apply {
                payload.savings.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("type", s.type)
                        put("bucket", s.bucket)
                        put("amount", s.amount)
                        put("reason", s.reason)
                        put("dateMillis", s.dateMillis)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("rationItems", JSONArray().apply {
                payload.rationItems.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("quantity", r.quantity)
                        put("unit", r.unit)
                        put("subsidizedPrice", r.subsidizedPrice)
                        put("marketPrice", r.marketPrice)
                        put("purchaseType", r.purchaseType)
                        put("dateMillis", r.dateMillis)
                        put("monthKey", r.monthKey)
                        put("createdAt", r.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): BackupPayload {
        val root = JSONObject(jsonString)
        val appName = root.optString("app", "")
        require(appName == "Mizaniyati") { "ملف النسخة الاحتياطية غير صالح لتطبيق ميزانيتي" }
        val version = root.optInt("schemaVersion", 0)
        require(version in 1..BACKUP_SCHEMA_VERSION) { "إصدار النسخة الاحتياطية غير مدعوم" }

        val cfgObj = root.getJSONObject("config")
        val config = AppConfigEntity(
            id = 1,
            defaultMonthlyPension = cfgObj.getDouble("defaultMonthlyPension").also { require(it >= 0.0) },
            monthlyCharityBudget = cfgObj.getDouble("monthlyCharityBudget").also { require(it >= 0.0) },
            emergencyFundGoal = cfgObj.getDouble("emergencyFundGoal").also { require(it >= 0.0) },
            monthlySavingsGoal = cfgObj.getDouble("monthlySavingsGoal").also { require(it >= 0.0) },
            rationMonthlyAllowance = cfgObj.optDouble("rationMonthlyAllowance", 200.0).also { require(it >= 0.0) },
            lastSeededMonthKey = cfgObj.optString("lastSeededMonthKey", "")
        )

        val budgetsArr = root.getJSONArray("budgets")
        val budgets = (0 until budgetsArr.length()).map { idx ->
            val obj = budgetsArr.getJSONObject(idx)
            BudgetCategoryEntity(
                key = obj.getString("key"),
                titleAr = obj.getString("titleAr"),
                plannedAmount = obj.getDouble("plannedAmount").also { require(it >= 0.0) },
                sortOrder = obj.optInt("sortOrder", idx)
            )
        }

        val incomesArr = root.getJSONArray("incomes")
        val incomes = (0 until incomesArr.length()).map { idx ->
            val obj = incomesArr.getJSONObject(idx)
            IncomeEntity(
                id = obj.optLong("id", 0L),
                amount = obj.getDouble("amount").also { require(it > 0.0) },
                source = obj.getString("source"),
                dateMillis = obj.getLong("dateMillis"),
                notes = obj.optString("notes", ""),
                isMonthlyPension = obj.optBoolean("isMonthlyPension", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val expensesArr = root.getJSONArray("expenses")
        val expenses = (0 until expensesArr.length()).map { idx ->
            val obj = expensesArr.getJSONObject(idx)
            ExpenseEntity(
                id = obj.optLong("id", 0L),
                amount = obj.getDouble("amount").also { require(it > 0.0) },
                category = obj.getString("category"),
                description = obj.optString("description", ""),
                paymentMethod = obj.optString("paymentMethod", "CASH"),
                dateMillis = obj.getLong("dateMillis"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val charitiesArr = root.getJSONArray("charities")
        val charities = (0 until charitiesArr.length()).map { idx ->
            val obj = charitiesArr.getJSONObject(idx)
            CharityRecordEntity(
                id = obj.optLong("id", 0L),
                amount = obj.getDouble("amount").also { require(it > 0.0) },
                recipient = obj.optString("recipient", ""),
                notes = obj.optString("notes", ""),
                dateMillis = obj.getLong("dateMillis"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val savingsArr = root.getJSONArray("savings")
        val savings = (0 until savingsArr.length()).map { idx ->
            val obj = savingsArr.getJSONObject(idx)
            SavingsTransactionEntity(
                id = obj.optLong("id", 0L),
                type = obj.getString("type"),
                bucket = obj.optString("bucket", "EMERGENCY_FUND"),
                amount = obj.getDouble("amount").also { require(it > 0.0) },
                reason = obj.optString("reason", ""),
                dateMillis = obj.getLong("dateMillis"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val rationArr = root.getJSONArray("rationItems")
        val rationItems = (0 until rationArr.length()).map { idx ->
            val obj = rationArr.getJSONObject(idx)
            RationItemEntity(
                id = obj.optLong("id", 0L),
                name = obj.getString("name"),
                quantity = obj.getDouble("quantity").also { require(it > 0.0) },
                unit = obj.optString("unit", "وحدة"),
                subsidizedPrice = obj.getDouble("subsidizedPrice").also { require(it >= 0.0) },
                marketPrice = obj.getDouble("marketPrice").also { require(it >= 0.0) },
                purchaseType = obj.optString("purchaseType", "RATION_CARD"),
                dateMillis = obj.getLong("dateMillis"),
                monthKey = obj.optString("monthKey", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        return BackupPayload(
            config = config,
            budgets = budgets,
            incomes = incomes,
            expenses = expenses,
            charities = charities,
            savings = savings,
            rationItems = rationItems
        )
    }

    suspend fun restoreIntoDatabase(db: MizaniyatiDatabase, payload: BackupPayload) {
        db.withTransaction {
            db.incomeDao().deleteAll()
            db.expenseDao().deleteAll()
            db.charityDao().deleteAll()
            db.savingsDao().deleteAll()
            db.rationDao().deleteAll()
            db.budgetCategoryDao().deleteAll()

            db.appConfigDao().upsert(payload.config)
            db.budgetCategoryDao().upsertAll(payload.budgets)
            db.incomeDao().insertAll(payload.incomes)
            db.expenseDao().insertAll(payload.expenses)
            db.charityDao().insertAll(payload.charities)
            db.savingsDao().insertAll(payload.savings)
            db.rationDao().insertAll(payload.rationItems)
        }
    }
}
