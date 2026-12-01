package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.RationItemEntity
import com.example.domain.BudgetGroupKey
import com.example.domain.Formatters
import com.example.domain.RationPurchaseType
import com.example.domain.SafetyStatusLevel
import com.example.ui.MainUiState
import com.example.ui.components.DateTimePickerRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.DangerRed
import com.example.ui.theme.WarningAmber

@Composable
fun HomeSafetyAndRationScreen(
    state: MainUiState,
    initialTab: Int = 0,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudgets: (Map<BudgetGroupKey, Double>) -> Unit,
    onResetBudgets: () -> Unit,
    onAddRationItem: (String, Double, String, Double, Double, RationPurchaseType, Long) -> Unit,
    onUpdateRationItem: (RationItemEntity) -> Unit,
    onDeleteRationItem: (RationItemEntity) -> Unit,
    onUpdateRationAllowance: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val blueAccent = MaterialTheme.colorScheme.secondary
    val navyAccent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MonthSelectorBar(
                monthKey = state.selectedMonthKey,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("tab_home_safety")
                ) {
                    Text("أمان البيت")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("tab_budget_editor")
                ) {
                    Text("الميزانية")
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("tab_ration")
                ) {
                    Text("التموين")
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val safety = state.homeSafety
                val (statusColor, statusIcon) = when (safety.statusLevel) {
                    SafetyStatusLevel.SAFE -> blueAccent to Icons.Filled.CheckCircle
                    SafetyStatusLevel.WARNING -> WarningAmber to Icons.Filled.Warning
                    SafetyStatusLevel.OVER_BUDGET -> DangerRed to Icons.Filled.Warning
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(statusIcon, contentDescription = null, tint = statusColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تحليل أمان البيت الذكي (بدون إنترنت)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = safety.statusLevel.titleAr,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStatCard(
                                title = "متوسط الصرف اليومي",
                                value = Formatters.formatEgp(safety.dailyAverageSpending),
                                subtitle = "الموصى به: ${Formatters.formatEgp(safety.recommendedDailyTarget)}/يوم",
                                icon = Icons.Filled.Speed,
                                accentColor = navyAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                title = "الأيام المغطاة بالرصيد",
                                value = "${safety.estimatedDaysCovered} يوم",
                                subtitle = "وفق معدل الصرف الحالي",
                                icon = Icons.Filled.CalendarMonth,
                                accentColor = blueAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStatCard(
                                title = "المتاح للشراء الإضافي الآمن",
                                value = Formatters.formatEgp(safety.safeExtraPurchaseAmount),
                                subtitle = "دون المساس بالأساسيات",
                                icon = Icons.Filled.ShoppingBag,
                                accentColor = blueAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                title = "الادخار المقدر نهاية الشهر",
                                value = Formatters.formatEgp(safety.estimatedEndOfMonthSavings),
                                subtitle = "شامل الادخار الفعلي",
                                icon = Icons.Filled.Savings,
                                accentColor = navyAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = blueAccent)
                            Column {
                                Text(
                                    text = "الأموال المحمية بالادخار والطوارئ: ${Formatters.formatEgp(safety.protectedReservesTotal)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "المبالغ المحولة فعليًا إلى صندوق الطوارئ والادخار مفصولة تمامًا ولا تُعد متاحة للإنفاق.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                if (safety.alerts.isNotEmpty()) {
                    item {
                        Text(
                            text = "تنبيهات الميزانية (${safety.alerts.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(safety.alerts) { alert ->
                        val color = if (alert.isCritical) DangerRed else WarningAmber
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = color)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(alert.title, style = MaterialTheme.typography.titleSmall, color = color)
                                    Text(alert.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "توصيات ذكية لترشيد الإنفاق",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(safety.suggestions) { suggestion ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = blueAccent)
                            Text(suggestion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            1 -> {
                item {
                    BudgetEditorSection(
                        state = state,
                        onSaveBudgets = onSaveBudgets,
                        onResetBudgets = onResetBudgets
                    )
                }
            }

            2 -> {
                item {
                    RationSectionContent(
                        state = state,
                        onAddRationItem = onAddRationItem,
                        onUpdateRationItem = onUpdateRationItem,
                        onDeleteRationItem = onDeleteRationItem,
                        onUpdateRationAllowance = onUpdateRationAllowance
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BudgetEditorSection(
    state: MainUiState,
    onSaveBudgets: (Map<BudgetGroupKey, Double>) -> Unit,
    onResetBudgets: () -> Unit
) {
    val draftAmounts = remember(state.budgetCategories) {
        mutableStateMapOf<BudgetGroupKey, String>().apply {
            BudgetGroupKey.entries.forEach { key ->
                val saved = state.budgetCategories.find { it.key == key.name }?.plannedAmount ?: key.defaultAmount
                this[key] = if (saved % 1.0 == 0.0) saved.toInt().toString() else saved.toString()
            }
        }
    }

    val currentSum = BudgetGroupKey.entries.sumOf { key ->
        draftAmounts[key]?.toDoubleOrNull() ?: 0.0
    }
    val matchesDefaultTotal = kotlin.math.abs(currentSum - 7500.0) < 0.01
    val blueAccent = MaterialTheme.colorScheme.secondary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (matchesDefaultTotal) {
                    blueAccent.copy(alpha = 0.12f)
                } else {
                    WarningAmber.copy(alpha = 0.14f)
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "مجموع بنود الميزانية: ${Formatters.formatEgp(currentSum)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (matchesDefaultTotal) blueAccent else WarningAmber
                )
                Text(
                    text = if (matchesDefaultTotal) {
                        "مطابق للميزانية الافتراضية للمعاش (7,500 ج.م)"
                    } else {
                        "الميزانية الافتراضية 7,500 ج.م — الفرق: ${Formatters.formatEgp(currentSum - 7500.0)}"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        BudgetGroupKey.entries.sortedBy { it.sortOrder }.forEach { key ->
            OutlinedTextField(
                value = draftAmounts[key] ?: "",
                onValueChange = { draftAmounts[key] = it },
                label = { Text("${key.titleAr} (الافتراضي ${Formatters.formatEgp(key.defaultAmount)})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val map = BudgetGroupKey.entries.associateWith { key ->
                        (draftAmounts[key]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    }
                    onSaveBudgets(map)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_budgets_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("حفظ التعديلات")
            }

            OutlinedButton(
                onClick = onResetBudgets,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reset_budgets_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("الافتراضي")
            }
        }
    }
}

@Composable
private fun RationSectionContent(
    state: MainUiState,
    onAddRationItem: (String, Double, String, Double, Double, RationPurchaseType, Long) -> Unit,
    onUpdateRationItem: (RationItemEntity) -> Unit,
    onDeleteRationItem: (RationItemEntity) -> Unit,
    onUpdateRationAllowance: (Double) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<RationItemEntity?>(null) }
    var showEditAllowanceDialog by remember { mutableStateOf(false) }

    val summary = state.rationSummary
    val blueAccent = MaterialTheme.colorScheme.secondary
    val navyAccent = MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("رصيد بطاقة التموين الشهري", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "المتاح: ${Formatters.formatEgp(summary.rationRemainingBalance)} من ${Formatters.formatEgp(summary.monthlyAllowance)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = blueAccent
                        )
                    }
                    OutlinedButton(onClick = { showEditAllowanceDialog = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("تعديل الرصيد")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "التوفير بفضل التموين",
                        value = Formatters.formatEgp(summary.totalSavedByRation),
                        subtitle = "${summary.rationItemCount} سلع تموينية",
                        icon = Icons.Filled.Savings,
                        accentColor = blueAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "المشتريات النقدية",
                        value = Formatters.formatEgp(summary.cashSpent),
                        subtitle = "${summary.cashItemCount} سلع نقدية",
                        icon = Icons.Filled.ShoppingBasket,
                        accentColor = navyAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        editingItem = null
                        showAddDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_ration_item_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = blueAccent)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("إضافة سلعة تموينية أو نقدية")
                }
            }
        }

        if (state.monthRationItems.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.ShoppingBasket,
                title = "لا توجد سلع تموينية مسجلة لهذا الشهر",
                description = "سجّل السلع المصروفة من بطاقة التموين أو النقدية لحساب التوفير الفعلي ومنع التكرار."
            )
        } else {
            state.monthRationItems.forEach { item ->
                val isCard = RationPurchaseType.fromName(item.purchaseType) == RationPurchaseType.RATION_CARD
                val saved = if (isCard) maxOf(0.0, (item.marketPrice - item.subsidizedPrice) * item.quantity) else 0.0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    color = if (isCard) blueAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = RationPurchaseType.fromName(item.purchaseType).titleAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCard) blueAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "الكمية: ${item.quantity} ${item.unit} • السعر: ${Formatters.formatEgp(item.subsidizedPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatDateTime(item.dateMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (saved > 0.0) {
                                Text(
                                    text = "وفّرت: ${Formatters.formatEgp(saved)} مقارنة بالسوق (${Formatters.formatEgp(item.marketPrice)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = blueAccent
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatEgp(item.subsidizedPrice * item.quantity),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Row {
                                IconButton(
                                    onClick = { editingItem = item; showAddDialog = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteRationItem(item) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = DangerRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        RationItemFormDialog(
            initial = editingItem,
            onDismiss = { showAddDialog = false },
            onSave = { name, qty, unit, subPrice, marketPrice, type, dateMillis ->
                val target = editingItem
                if (target == null) {
                    onAddRationItem(name, qty, unit, subPrice, marketPrice, type, dateMillis)
                } else {
                    onUpdateRationItem(
                        target.copy(
                            name = name,
                            quantity = qty,
                            unit = unit,
                            subsidizedPrice = subPrice,
                            marketPrice = marketPrice,
                            purchaseType = type.name,
                            dateMillis = dateMillis
                        )
                    )
                }
                showAddDialog = false
            }
        )
    }

    if (showEditAllowanceDialog) {
        SingleAmountDialog(
            title = "تعديل رصيد بطاقة التموين الشهري",
            label = "الرصيد الشهري (ج.م)",
            initialAmount = state.config.rationMonthlyAllowance,
            onDismiss = { showEditAllowanceDialog = false },
            onSave = {
                onUpdateRationAllowance(it)
                showEditAllowanceDialog = false
            }
        )
    }
}

@Composable
private fun RationItemFormDialog(
    initial: RationItemEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, Double, Double, RationPurchaseType, Long) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var qtyText by remember { mutableStateOf(initial?.quantity?.toString() ?: "1") }
    var unit by remember { mutableStateOf(initial?.unit ?: "عبوة") }
    var subPriceText by remember { mutableStateOf(initial?.subsidizedPrice?.toString() ?: "") }
    var marketPriceText by remember { mutableStateOf(initial?.marketPrice?.toString() ?: "") }
    var purchaseType by remember {
        mutableStateOf(
            initial?.let { RationPurchaseType.fromName(it.purchaseType) } ?: RationPurchaseType.RATION_CARD
        )
    }
    var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = listOf(
        Triple("زيت طعام", "زجاجة", 30.0 to 65.0),
        Triple("سكر", "كجم", 12.6 to 35.0),
        Triple("أرز", "كجم", 12.6 to 32.0),
        Triple("مكرونة", "كيس", 7.75 to 18.0),
        Triple("شاي", "عبوة", 5.0 to 14.0),
        Triple("جبنة", "علبة", 14.0 to 25.0)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة سلعة للتموين" else "تعديل السلعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (pName, pUnit, prices) ->
                        FilterChip(
                            selected = name == pName,
                            onClick = {
                                name = pName
                                unit = pUnit
                                subPriceText = prices.first.toString()
                                marketPriceText = prices.second.toString()
                                errorMsg = null
                            },
                            label = { Text(pName) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RationPurchaseType.entries.forEach { type ->
                        FilterChip(
                            selected = purchaseType == type,
                            onClick = { purchaseType = type },
                            label = { Text(type.titleAr) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("اسم السلعة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it; errorMsg = null },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("الوحدة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subPriceText,
                        onValueChange = { subPriceText = it; errorMsg = null },
                        label = { Text(if (purchaseType == RationPurchaseType.RATION_CARD) "سعر التموين" else "سعر الشراء") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marketPriceText,
                        onValueChange = { marketPriceText = it; errorMsg = null },
                        label = { Text("سعر السوق") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("التاريخ والساعة:", style = MaterialTheme.typography.labelLarge)
                DateTimePickerRow(
                    dateTimeMillis = dateMillis,
                    onDateTimeChanged = { dateMillis = it }
                )

                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = qtyText.toDoubleOrNull()
                val sub = subPriceText.toDoubleOrNull()
                val mkt = marketPriceText.toDoubleOrNull() ?: sub
                if (name.isBlank() || qty == null || qty <= 0.0 || sub == null || sub < 0.0 || mkt == null || mkt < 0.0) {
                    errorMsg = "يرجى إدخال جميع البيانات بشكل صحيح"
                } else {
                    onSave(name, qty, unit, sub, mkt, purchaseType, dateMillis)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
