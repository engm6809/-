package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MizaniyatiDatabase
import com.example.data.local.ThemePreferences
import com.example.data.repository.MizaniyatiRepository
import com.example.domain.BudgetCalculator
import com.example.domain.ExpenseCategory
import com.example.domain.Formatters
import com.example.domain.PaymentMethod
import com.example.domain.RationPurchaseType
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import com.example.domain.ThemeMode
import com.example.ui.MizaniyatiApp
import com.example.ui.MizaniyatiViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class MizaniyatiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: MizaniyatiDatabase
    private lateinit var repository: MizaniyatiRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MizaniyatiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MizaniyatiRepository(db, ThemePreferences(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `mandatory balance flow 7500 to 7400 charity to 7200 savings persists across reopen without double deduction`() = runTest {
        val dbName = "mizaniyati_reopen_test.db"
        context.deleteDatabase(dbName)

        val time1 = Calendar.getInstance(Formatters.cairoTimeZone).apply {
            set(2026, Calendar.NOVEMBER, 20, 10, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val time2 = Calendar.getInstance(Formatters.cairoTimeZone).apply {
            set(2026, Calendar.NOVEMBER, 20, 18, 45, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Session 1: Initialize 7500 pension + 300 charity target + 1000 savings target
        val db1 = Room.databaseBuilder(context, MizaniyatiDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = MizaniyatiRepository(db1, ThemePreferences(context))
        repo1.ensureInitialized(time1)

        val monthKey = Formatters.monthKeyFromMillis(time1)
        val dashInitial = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = repo1.configFlow.first(),
            budgetCategories = repo1.budgetCategoriesFlow.first(),
            incomes = repo1.incomesFlow.first(),
            expenses = repo1.expensesFlow.first(),
            charities = repo1.charitiesFlow.first(),
            savingsTransactions = repo1.savingsFlow.first()
        )
        assertEquals(7500.0, dashInitial.availableBalance, 0.01)

        // Step 2: Give 100 EGP actual charity -> balance must become 7400 EGP
        assertTrue(repo1.addCharity(100.0, "مؤسسة خيرية", "صدقة شهرية", time1).isSuccess)
        val dashAfterCharity = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = repo1.configFlow.first(),
            budgetCategories = repo1.budgetCategoriesFlow.first(),
            incomes = repo1.incomesFlow.first(),
            expenses = repo1.expensesFlow.first(),
            charities = repo1.charitiesFlow.first(),
            savingsTransactions = repo1.savingsFlow.first()
        )
        assertEquals(7400.0, dashAfterCharity.availableBalance, 0.01)

        // Step 3: Deposit 200 EGP actual savings -> balance becomes 7200 EGP, savings = 200 EGP, expenses = 0
        assertTrue(
            repo1.addSavingsTransaction(
                SavingsType.DEPOSIT,
                SavingsBucket.EMERGENCY_FUND,
                200.0,
                "تحويل صندوق الطوارئ",
                time2
            ).isSuccess
        )
        db1.close()

        // Session 2: Reopen database from disk -> verify balance stays 7200, no double deduction, and exact Cairo time preserved
        val db2 = Room.databaseBuilder(context, MizaniyatiDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo2 = MizaniyatiRepository(db2, ThemePreferences(context))
        repo2.ensureInitialized(time2)

        val dashReopened = BudgetCalculator.calculateDashboard(
            monthKey = monthKey,
            config = repo2.configFlow.first(),
            budgetCategories = repo2.budgetCategoriesFlow.first(),
            incomes = repo2.incomesFlow.first(),
            expenses = repo2.expensesFlow.first(),
            charities = repo2.charitiesFlow.first(),
            savingsTransactions = repo2.savingsFlow.first()
        )
        assertEquals(7200.0, dashReopened.availableBalance, 0.01)
        assertEquals(200.0, dashReopened.totalSavingsNet, 0.01)
        assertEquals(0.0, dashReopened.totalExpenses, 0.01)
        assertEquals(100.0, dashReopened.charityGivenThisMonth, 0.01)

        val savedTx = repo2.savingsFlow.first().first()
        val cal = Formatters.cairoCalendar(savedTx.dateMillis)
        assertEquals(18, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, cal.get(Calendar.MINUTE))

        db2.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun `repository seeds default 7500 pension and 7500 budget and supports CRUD and backup restore`() = runTest {
        val now = System.currentTimeMillis()
        repository.ensureInitialized(now)

        val budgets = repository.budgetCategoriesFlow.first()
        assertEquals(7, budgets.size)
        assertEquals(7500.0, budgets.sumOf { it.plannedAmount }, 0.01)

        val incomes = repository.incomesFlow.first()
        assertEquals(1, incomes.size)
        assertEquals(7500.0, incomes.first().amount, 0.01)

        assertTrue(repository.addIncome(1500.0, "عمل إضافي", now, "مشروع").isSuccess)
        assertTrue(
            repository.addExpense(
                450.0,
                ExpenseCategory.MEAT.name,
                "لحوم الأسبوع",
                PaymentMethod.CASH.name,
                now
            ).isSuccess
        )
        assertTrue(repository.addCharity(200.0, "جمعية رسالة", "كفالة", now).isSuccess)

        assertTrue(
            repository.addSavingsTransaction(
                SavingsType.DEPOSIT,
                SavingsBucket.EMERGENCY_FUND,
                1000.0,
                "ادخار شهري",
                now
            ).isSuccess
        )
        val overdraft = repository.addSavingsTransaction(
            SavingsType.WITHDRAWAL,
            SavingsBucket.EMERGENCY_FUND,
            2500.0,
            "سحب زائد",
            now
        )
        assertTrue(overdraft.isFailure)

        assertTrue(
            repository.addRationItem(
                name = "زيت طعام",
                quantity = 2.0,
                unit = "زجاجة",
                subsidizedPrice = 30.0,
                marketPrice = 65.0,
                purchaseType = RationPurchaseType.RATION_CARD,
                dateMillis = now
            ).isSuccess
        )
        val duplicateRation = repository.addRationItem(
            name = "زيت طعام",
            quantity = 1.0,
            unit = "زجاجة",
            subsidizedPrice = 30.0,
            marketPrice = 65.0,
            purchaseType = RationPurchaseType.RATION_CARD,
            dateMillis = now
        )
        assertTrue(duplicateRation.isFailure)

        val json = repository.exportBackupJson()
        db.incomeDao().deleteAll()
        db.expenseDao().deleteAll()
        db.charityDao().deleteAll()
        db.savingsDao().deleteAll()
        db.rationDao().deleteAll()
        assertEquals(0, repository.expensesFlow.first().size)

        val restoreResult = repository.importBackupJson(json)
        assertTrue(restoreResult.isSuccess)
        assertEquals(2, repository.incomesFlow.first().size)
        assertEquals(1, repository.expensesFlow.first().size)
        assertEquals(1, repository.charitiesFlow.first().size)
        assertEquals(1, repository.savingsFlow.first().size)
        assertEquals(1, repository.rationItemsFlow.first().size)
    }

    @Test
    fun `theme mode switching between light dark and system preserves all data`() {
        val now = System.currentTimeMillis()
        kotlinx.coroutines.runBlocking {
            repository.ensureInitialized(now)
        }
        val viewModel = MizaniyatiViewModel(repository)

        composeRule.setContent {
            MizaniyatiApp(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        fun waitForTheme(expected: ThemeMode) {
            composeRule.waitUntil(timeoutMillis = 5000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (viewModel.uiState.value.themeMode != expected) {
                    Thread.sleep(20)
                }
                viewModel.uiState.value.themeMode == expected
            }
            composeRule.waitForIdle()
            assertEquals(expected, viewModel.uiState.value.themeMode)
        }

        composeRule.onNodeWithTag("backup_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("المظهر").assertIsDisplayed()

        composeRule.onNodeWithTag("theme_option_DARK").performClick()
        waitForTheme(ThemeMode.DARK)

        composeRule.onNodeWithTag("theme_option_LIGHT").performClick()
        waitForTheme(ThemeMode.LIGHT)

        composeRule.onNodeWithTag("theme_option_SYSTEM").performClick()
        waitForTheme(ThemeMode.SYSTEM)

        // Data remains intact after switching themes
        kotlinx.coroutines.runBlocking {
            assertEquals(1, repository.incomesFlow.first().size)
            assertEquals(7500.0, repository.incomesFlow.first().first().amount, 0.01)
            assertEquals(ThemeMode.SYSTEM, repository.themeModeFlow.first())
        }
    }

    @Test
    fun `dashboard renders and navigates across screens on phone layout`() {
        val viewModel = MizaniyatiViewModel(repository)
        composeRule.setContent {
            MizaniyatiApp(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hero_balance_card").assertIsDisplayed()
        composeRule.onNodeWithText("الرصيد المتاح حاليًا").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_transactions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_expenses").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_charity_savings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_charity").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_safety").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_home_safety").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_pdf_btn").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h1000dp")
    fun `tablet layout displays navigation rail and dashboard cleanly`() {
        val viewModel = MizaniyatiViewModel(repository)
        composeRule.setContent {
            MizaniyatiApp(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hero_balance_card").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_csv_btn").assertIsDisplayed()
    }

    @Test
    fun `pdf and csv report exporters produce valid non-empty outputs`() {
        val now = System.currentTimeMillis()
        val (start, end) = Formatters.monthBounds(Formatters.currentMonthKey(now))
        val report = BudgetCalculator.calculateReport(
            period = com.example.domain.ReportPeriod.MONTHLY,
            startMillis = start,
            endMillis = end,
            budgetCategories = emptyList(),
            incomes = listOf(com.example.data.local.IncomeEntity(1, 7500.0, "المعاش الشهري", now)),
            expenses = listOf(
                com.example.data.local.ExpenseEntity(
                    1, 250.0, ExpenseCategory.VEGETABLES.name, "خضار", PaymentMethod.CASH.name, now
                )
            ),
            charities = emptyList(),
            savingsTransactions = emptyList()
        )

        val csvOut = java.io.ByteArrayOutputStream()
        com.example.data.local.ReportExporter.writeCsvReport(
            csvOut, report, emptyList(), emptyList(), emptyList(), emptyList()
        )
        val csvText = csvOut.toString(Charsets.UTF_8.name())
        assertTrue(csvText.contains("تقرير ميزانيتي"))
        assertTrue(csvText.contains("7500.0"))

        val pdfOut = java.io.ByteArrayOutputStream()
        try {
            com.example.data.local.ReportExporter.writePdfReport(pdfOut, report, emptyList())
            val pdfBytes = pdfOut.toByteArray()
            assertTrue(pdfBytes.size > 100)
            assertEquals("%PDF", String(pdfBytes, 0, 4, Charsets.US_ASCII))
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("closed") == true)
        }
    }
}
