package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.SavingsType
import com.example.domain.ThemeMode
import com.example.ui.screens.BackupAndSettingsDialog
import com.example.ui.screens.CharityAndSavingsScreen
import com.example.ui.screens.CharityFormDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpenseFormDialog
import com.example.ui.screens.HomeSafetyAndRationScreen
import com.example.ui.screens.IncomeFormDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsTransactionDialog
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.MizaniyatiTheme
import kotlinx.coroutines.flow.collectLatest

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_TRANSACTIONS = "transactions"
const val ROUTE_CHARITY_SAVINGS = "charity_savings"
const val ROUTE_SAFETY_RATION = "safety_ration"
const val ROUTE_REPORTS = "reports"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, "الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
    NavDestination(ROUTE_TRANSACTIONS, "المعاملات", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_transactions"),
    NavDestination(ROUTE_CHARITY_SAVINGS, "الصدقة والطوارئ", Icons.Filled.VolunteerActivism, Icons.Outlined.VolunteerActivism, "nav_charity_savings"),
    NavDestination(ROUTE_SAFETY_RATION, "أمان البيت", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_safety"),
    NavDestination(ROUTE_REPORTS, "التقارير", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_reports")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MizaniyatiApp(viewModel: MizaniyatiViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJsonToUri(context.contentResolver, uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackupJsonFromUri(context.contentResolver, uri)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdfReportToUri(context.contentResolver, uri)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvReportToUri(context.contentResolver, uri)
        }
    }

    var showBackupDialog by remember { mutableStateOf(false) }
    var showQuickExpenseDialog by remember { mutableStateOf(false) }
    var showQuickIncomeDialog by remember { mutableStateOf(false) }
    var showQuickCharityDialog by remember { mutableStateOf(false) }
    var showQuickSavingsDialog by remember { mutableStateOf(false) }

    var transactionsInitialTab by remember { mutableIntStateOf(0) }
    var charitySavingsInitialTab by remember { mutableIntStateOf(0) }
    var safetyRationInitialTab by remember { mutableIntStateOf(0) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    MizaniyatiTheme(themeMode = state.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "ميزانيتي",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "أمان البيت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.cycleThemeMode() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_toggle_button")
                            ) {
                                val icon = when (state.themeMode) {
                                    ThemeMode.SYSTEM -> Icons.Filled.Brightness4
                                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                                    ThemeMode.DARK -> Icons.Filled.DarkMode
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "تبديل المظهر النهاري والليلي"
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showBackupDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("backup_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SettingsBackupRestore,
                                    contentDescription = "النسخ الاحتياطي والإعدادات"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(modifier = Modifier.weight(0.1f))
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_DASHBOARD
                        ) {
                            composable(ROUTE_DASHBOARD) {
                                DashboardScreen(
                                    state = state,
                                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                                    onNextMonth = { viewModel.shiftMonth(1) },
                                    onQuickAddExpense = { showQuickExpenseDialog = true },
                                    onQuickAddIncome = { showQuickIncomeDialog = true },
                                    onQuickAddCharity = { showQuickCharityDialog = true },
                                    onQuickAddSavings = { showQuickSavingsDialog = true },
                                    onOpenCharity = {
                                        charitySavingsInitialTab = 0
                                        navigateToTab(ROUTE_CHARITY_SAVINGS)
                                    },
                                    onOpenSavings = {
                                        charitySavingsInitialTab = 1
                                        navigateToTab(ROUTE_CHARITY_SAVINGS)
                                    },
                                    onOpenHomeSafety = {
                                        safetyRationInitialTab = 0
                                        navigateToTab(ROUTE_SAFETY_RATION)
                                    },
                                    onOpenBudgetEditor = {
                                        safetyRationInitialTab = 1
                                        navigateToTab(ROUTE_SAFETY_RATION)
                                    },
                                    onOpenRation = {
                                        safetyRationInitialTab = 2
                                        navigateToTab(ROUTE_SAFETY_RATION)
                                    }
                                )
                            }

                            composable(ROUTE_TRANSACTIONS) {
                                TransactionsScreen(
                                    state = state,
                                    initialTab = transactionsInitialTab,
                                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                                    onNextMonth = { viewModel.shiftMonth(1) },
                                    onAddExpense = viewModel::addExpense,
                                    onUpdateExpense = viewModel::updateExpense,
                                    onDeleteExpense = viewModel::deleteExpense,
                                    onAddIncome = viewModel::addIncome,
                                    onUpdateIncome = viewModel::updateIncome,
                                    onUpdatePension = viewModel::updateMonthlyPension,
                                    onDeleteIncome = viewModel::deleteIncome
                                )
                            }

                            composable(ROUTE_CHARITY_SAVINGS) {
                                CharityAndSavingsScreen(
                                    state = state,
                                    initialTab = charitySavingsInitialTab,
                                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                                    onNextMonth = { viewModel.shiftMonth(1) },
                                    onAddCharity = viewModel::addCharity,
                                    onUpdateCharity = viewModel::updateCharity,
                                    onDeleteCharity = viewModel::deleteCharity,
                                    onUpdateCharityBudget = viewModel::updateCharityBudget,
                                    onAddSavingsTransaction = viewModel::addSavingsTransaction,
                                    onDeleteSavingsTransaction = viewModel::deleteSavingsTransaction,
                                    onUpdateSavingsGoals = viewModel::updateSavingsGoals
                                )
                            }

                            composable(ROUTE_SAFETY_RATION) {
                                HomeSafetyAndRationScreen(
                                    state = state,
                                    initialTab = safetyRationInitialTab,
                                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                                    onNextMonth = { viewModel.shiftMonth(1) },
                                    onSaveBudgets = viewModel::updateBudgetAllocations,
                                    onResetBudgets = viewModel::resetBudgetsToDefault,
                                    onAddRationItem = { name, qty, unit, sub, mkt, type, date ->
                                        viewModel.addRationItem(name, qty, unit, sub, mkt, type, date)
                                    },
                                    onUpdateRationItem = viewModel::updateRationItem,
                                    onDeleteRationItem = viewModel::deleteRationItem,
                                    onUpdateRationAllowance = viewModel::updateRationAllowance
                                )
                            }

                            composable(ROUTE_REPORTS) {
                                ReportsScreen(
                                    state = state,
                                    onSelectPeriod = viewModel::setReportPeriod,
                                    onSelectCustomRange = viewModel::setCustomReportRange,
                                    onExportPdf = {
                                        exportPdfLauncher.launch("mizaniyati_report_${state.selectedMonthKey}.pdf")
                                    },
                                    onExportCsv = {
                                        exportCsvLauncher.launch("mizaniyati_report_${state.selectedMonthKey}.csv")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showBackupDialog) {
                BackupAndSettingsDialog(
                    currentThemeMode = state.themeMode,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onCreateJsonBackup = {
                        createBackupLauncher.launch("mizaniyati_backup_${state.selectedMonthKey}.json")
                    },
                    onRestoreJsonBackup = {
                        restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onDismiss = { showBackupDialog = false }
                )
            }

            if (showQuickExpenseDialog) {
                ExpenseFormDialog(
                    initial = null,
                    onDismiss = { showQuickExpenseDialog = false },
                    onSave = { amount, category, desc, payment, dateMillis ->
                        viewModel.addExpense(amount, category, desc, payment, dateMillis)
                        showQuickExpenseDialog = false
                    }
                )
            }

            if (showQuickIncomeDialog) {
                IncomeFormDialog(
                    initial = null,
                    onDismiss = { showQuickIncomeDialog = false },
                    onSave = { amount, source, dateMillis, notes ->
                        viewModel.addIncome(amount, source, dateMillis, notes)
                        showQuickIncomeDialog = false
                    }
                )
            }

            if (showQuickCharityDialog) {
                CharityFormDialog(
                    initial = null,
                    onDismiss = { showQuickCharityDialog = false },
                    onSave = { amount, recipient, notes, dateMillis ->
                        viewModel.addCharity(amount, recipient, notes, dateMillis)
                        showQuickCharityDialog = false
                    }
                )
            }

            if (showQuickSavingsDialog) {
                SavingsTransactionDialog(
                    type = SavingsType.DEPOSIT,
                    onDismiss = { showQuickSavingsDialog = false },
                    onSave = { bucket, amount, reason, dateMillis ->
                        viewModel.addSavingsTransaction(SavingsType.DEPOSIT, bucket, amount, reason, dateMillis)
                        showQuickSavingsDialog = false
                    }
                )
            }
        }
    }
}
