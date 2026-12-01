package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CharityRecordEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.domain.Formatters
import com.example.domain.SavingsBucket
import com.example.domain.SavingsType
import com.example.ui.MainUiState
import com.example.ui.components.DateTimePickerRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiStatCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.theme.DangerRed

@Composable
fun CharityAndSavingsScreen(
    state: MainUiState,
    initialTab: Int = 0,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddCharity: (Double, String, String, Long) -> Unit,
    onUpdateCharity: (CharityRecordEntity) -> Unit,
    onDeleteCharity: (CharityRecordEntity) -> Unit,
    onUpdateCharityBudget: (Double) -> Unit,
    onAddSavingsTransaction: (SavingsType, SavingsBucket, Double, String, Long) -> Unit,
    onDeleteSavingsTransaction: (SavingsTransactionEntity) -> Unit,
    onUpdateSavingsGoals: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    var showCharityDialog by remember { mutableStateOf(false) }
    var editingCharity by remember { mutableStateOf<CharityRecordEntity?>(null) }
    var showEditCharityBudgetDialog by remember { mutableStateOf(false) }

    var showSavingsDialog by remember { mutableStateOf<SavingsType?>(null) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }

    val dash = state.dashboard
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
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_charity")
                ) {
                    Text("الصدقة لوجه الله")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_savings")
                ) {
                    Text("الادخار والطوارئ")
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolunteerActivism,
                                    contentDescription = null,
                                    tint = blueAccent
                                )
                                Text(
                                    text = "الهدف الشهري للصدقة",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditCharityBudgetDialog = true },
                                modifier = Modifier.testTag("edit_charity_budget_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("تعديل الهدف")
                            }
                        }

                        Text(
                            text = Formatters.formatEgp(state.config.monthlyCharityBudget),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = blueAccent
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStatCard(
                                title = "تم إخراجه هذا الشهر",
                                value = Formatters.formatEgp(dash.charityGivenThisMonth),
                                subtitle = "هذا العام: ${Formatters.formatEgp(dash.charityGivenThisYear)}",
                                icon = Icons.Filled.Favorite,
                                accentColor = blueAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                title = "المتبقي من الهدف",
                                value = Formatters.formatEgp(dash.charityReservedRemaining),
                                subtitle = "غير مخصوم حتى التأكيد",
                                icon = Icons.Filled.Shield,
                                accentColor = navyAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = blueAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "تحديد هدف الصدقة لا يخصم من الرصيد تلقائيًا؛ يتم خصم المبلغ الفعلي فقط عند تأكيد «إخراج صدقة» ومنع التكرار.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Button(
                            onClick = {
                                editingCharity = null
                                showCharityDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_charity_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = blueAccent)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("إخراج صدقة")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "سجل الصدقات (${state.monthCharities.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (state.monthCharities.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.VolunteerActivism,
                        title = "لم يتم إخراج صدقات بعد في هذا الشهر",
                        description = "الهدف الشهري للصدقة (${Formatters.formatEgp(state.config.monthlyCharityBudget)}) لم يُخصم من الرصيد. اضغط «إخراج صدقة» عند الدفع الفعلي."
                    )
                }
            } else {
                items(state.monthCharities, key = { it.id }) { charity ->
                    CharityRowCard(
                        charity = charity,
                        onEdit = {
                            editingCharity = charity
                            showCharityDialog = true
                        },
                        onDelete = { onDeleteCharity(charity) }
                    )
                }
            }
        } else {
            // Savings & Emergency Fund Tab
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = navyAccent
                                )
                                Text(
                                    text = "صندوق الطوارئ",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditGoalsDialog = true },
                                modifier = Modifier.testTag("edit_savings_goals_btn")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("تعديل الأهداف")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = Formatters.formatEgp(dash.emergencyFundBalance),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = blueAccent
                                )
                                Text(
                                    text = "الهدف: ${Formatters.formatEgp(dash.emergencyFundGoal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = blueAccent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "تحقق ${Formatters.formatPercent(dash.emergencyGoalProgress)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = blueAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { dash.emergencyGoalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = blueAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiStatCard(
                                title = "إجمالي الادخار الكلي",
                                value = Formatters.formatEgp(dash.totalSavingsNet),
                                subtitle = "طوارئ + ادخار عام",
                                icon = Icons.Filled.Savings,
                                accentColor = blueAccent,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                title = "الهدف الشهري للادخار",
                                value = Formatters.formatEgp(dash.monthlySavingsGoal),
                                subtitle = "المودع فعليًا: ${Formatters.formatEgp(dash.monthlySavingsNet)}",
                                icon = Icons.Filled.Shield,
                                accentColor = navyAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showSavingsDialog = SavingsType.DEPOSIT },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("deposit_savings_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = blueAccent)
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("إضافة مبلغ للادخار", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showSavingsDialog = SavingsType.WITHDRAWAL },
                                modifier = Modifier
                                    .weight(0.7f)
                                    .height(48.dp)
                                    .testTag("withdraw_savings_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("سحب")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "سجل عمليات الادخار والطوارئ (${state.allSavings.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (state.allSavings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Savings,
                        title = "لا توجد عمليات ادخار مسجلة بعد",
                        description = "الهدف الشهري (${Formatters.formatEgp(dash.monthlySavingsGoal)}) لا يُخصم تلقائيًا. اضغط «إضافة مبلغ للادخار» عند التحويل الفعلي."
                    )
                }
            } else {
                items(state.allSavings, key = { it.id }) { tx ->
                    SavingsRowCard(
                        tx = tx,
                        onDelete = { onDeleteSavingsTransaction(tx) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCharityDialog) {
        CharityFormDialog(
            initial = editingCharity,
            onDismiss = { showCharityDialog = false },
            onSave = { amount, recipient, notes, dateMillis ->
                val target = editingCharity
                if (target == null) {
                    onAddCharity(amount, recipient, notes, dateMillis)
                } else {
                    onUpdateCharity(
                        target.copy(
                            amount = amount,
                            recipient = recipient,
                            notes = notes,
                            dateMillis = dateMillis
                        )
                    )
                }
                showCharityDialog = false
            }
        )
    }

    if (showEditCharityBudgetDialog) {
        SingleAmountDialog(
            title = "تعديل الهدف الشهري للصدقة",
            label = "المبلغ المستهدف (ج.م)",
            initialAmount = state.config.monthlyCharityBudget,
            onDismiss = { showEditCharityBudgetDialog = false },
            onSave = {
                onUpdateCharityBudget(it)
                showEditCharityBudgetDialog = false
            }
        )
    }

    showSavingsDialog?.let { txType ->
        SavingsTransactionDialog(
            type = txType,
            onDismiss = { showSavingsDialog = null },
            onSave = { bucket, amount, reason, dateMillis ->
                onAddSavingsTransaction(txType, bucket, amount, reason, dateMillis)
                showSavingsDialog = null
            }
        )
    }

    if (showEditGoalsDialog) {
        EditSavingsGoalsDialog(
            currentEmergencyGoal = state.config.emergencyFundGoal,
            currentMonthlyGoal = state.config.monthlySavingsGoal,
            onDismiss = { showEditGoalsDialog = false },
            onSave = { emergencyGoal, monthlyGoal ->
                onUpdateSavingsGoals(emergencyGoal, monthlyGoal)
                showEditGoalsDialog = false
            }
        )
    }
}

@Composable
private fun CharityRowCard(
    charity: CharityRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val blueAccent = MaterialTheme.colorScheme.secondary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = charity.recipient.ifBlank { "صدقة لوجه الله" },
                    style = MaterialTheme.typography.titleSmall
                )
                if (charity.notes.isNotBlank()) {
                    Text(
                        text = charity.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatDateTime(charity.dateMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatEgp(charity.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = blueAccent
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = DangerRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SavingsRowCard(
    tx: SavingsTransactionEntity,
    onDelete: () -> Unit
) {
    val isDeposit = SavingsType.fromName(tx.type) == SavingsType.DEPOSIT
    val bucket = SavingsBucket.fromName(tx.bucket)
    val accent = if (isDeposit) MaterialTheme.colorScheme.secondary else DangerRed

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDeposit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${if (isDeposit) "إيداع" else "سحب"} • ${bucket.titleAr}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = tx.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatDateTime(tx.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isDeposit) "+" else "-"}${Formatters.formatEgp(tx.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف العملية", tint = DangerRed, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun CharityFormDialog(
    initial: CharityRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (Double, String, String, Long) -> Unit
) {
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var recipient by remember { mutableStateOf(initial?.recipient ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var dateMillis by remember { mutableLongStateOf(initial?.dateMillis ?: System.currentTimeMillis()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إخراج صدقة" else "تعديل سجل الصدقة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("المبلغ (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("charity_amount_input")
                )
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("الجهة المستفيدة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("الملاحظات (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorMsg = "يرجى إدخال مبلغ صحيح أكبر من صفر"
                    } else {
                        onSave(amount, recipient, notes, dateMillis)
                    }
                },
                modifier = Modifier.testTag("save_charity_btn")
            ) { Text("تأكيد وإخراج") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun SavingsTransactionDialog(
    type: SavingsType,
    onDismiss: () -> Unit,
    onSave: (SavingsBucket, Double, String, Long) -> Unit
) {
    var bucket by remember { mutableStateOf(SavingsBucket.EMERGENCY_FUND) }
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == SavingsType.DEPOSIT) "إضافة مبلغ للادخار" else "سحب من صندوق الطوارئ/الادخار") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الحساب:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SavingsBucket.entries.forEach { b ->
                        FilterChip(
                            selected = bucket == b,
                            onClick = { bucket = b },
                            label = { Text(b.titleAr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("المبلغ (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_amount_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; errorMsg = null },
                    label = { Text("السبب") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_reason_input")
                )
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
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorMsg = "يرجى إدخال مبلغ صحيح أكبر من صفر"
                    } else if (reason.isBlank()) {
                        errorMsg = "يرجى كتابة سبب العملية"
                    } else {
                        onSave(bucket, amount, reason, dateMillis)
                    }
                },
                modifier = Modifier.testTag("save_savings_btn")
            ) { Text("تأكيد العملية") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun EditSavingsGoalsDialog(
    currentEmergencyGoal: Double,
    currentMonthlyGoal: Double,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit
) {
    var emergencyText by remember { mutableStateOf(currentEmergencyGoal.toString()) }
    var monthlyText by remember { mutableStateOf(currentMonthlyGoal.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل أهداف الادخار والطوارئ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = emergencyText,
                    onValueChange = { emergencyText = it; errorMsg = null },
                    label = { Text("هدف صندوق الطوارئ (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = monthlyText,
                    onValueChange = { monthlyText = it; errorMsg = null },
                    label = { Text("الهدف الشهري للادخار (ج.م)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val eg = emergencyText.toDoubleOrNull()
                val mg = monthlyText.toDoubleOrNull()
                if (eg == null || eg <= 0.0 || mg == null || mg < 0.0) {
                    errorMsg = "يرجى إدخال قيم صحيحة"
                } else {
                    onSave(eg, mg)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun SingleAmountDialog(
    title: String,
    label: String,
    initialAmount: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var text by remember { mutableStateOf(initialAmount.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; errorMsg = null },
                    label = { Text(label) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val value = text.toDoubleOrNull()
                if (value == null || value < 0.0) {
                    errorMsg = "يرجى إدخال مبلغ صحيح"
                } else {
                    onSave(value)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
