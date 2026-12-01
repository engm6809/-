package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.Formatters
import com.example.domain.ReportPeriod
import com.example.ui.MainUiState
import com.example.ui.components.ArabicDatePickerDialog
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.KpiStatCard
import com.example.ui.components.PlannedVsActualBars
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.NavyPrimary

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = state.reportData
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    val blueAccent = MaterialTheme.colorScheme.secondary
    val navyAccent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "التقارير والتحليلات المالية",
                style = MaterialTheme.typography.headlineSmall
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportPeriod.entries.forEachIndexed { idx, period ->
                    SegmentedButton(
                        selected = state.reportPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = ReportPeriod.entries.size),
                        modifier = Modifier.testTag("report_period_${period.name}")
                    ) {
                        Text(period.titleAr, maxLines = 1)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "النطاق الزمني: من ${Formatters.formatDateTime(report.startMillis)} إلى ${Formatters.formatDateTime(report.endMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.reportPeriod == ReportPeriod.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pickingStart = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("من: ${Formatters.formatDateShort(state.customReportStartMillis)}")
                            }
                            OutlinedButton(
                                onClick = { pickingEnd = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("إلى: ${Formatters.formatDateShort(state.customReportEndMillis)}")
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_pdf_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("تصدير PDF")
                }

                Button(
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_csv_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepBlue)
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("تصدير Excel/CSV")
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
                        title = "إجمالي الدخل",
                        value = Formatters.formatEgp(report.totalIncome),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = blueAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "إجمالي المصروفات",
                        value = Formatters.formatEgp(report.totalExpenses),
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accentColor = DangerRed,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "إجمالي الصدقات",
                        value = Formatters.formatEgp(report.totalCharity),
                        icon = Icons.Filled.Favorite,
                        accentColor = blueAccent,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "صافي الادخار",
                        value = Formatters.formatEgp(report.totalNetSavings),
                        icon = Icons.Filled.Savings,
                        accentColor = navyAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "توزيع المصروفات حسب التصنيف",
                        style = MaterialTheme.typography.titleMedium
                    )
                    ExpenseDonutChart(
                        items = report.expenseBreakdown,
                        totalAmount = report.totalExpenses
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "مقارنة الميزانية المخططة بالفعلية",
                        style = MaterialTheme.typography.titleMedium
                    )
                    PlannedVsActualBars(items = report.budgetComparison)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (pickingStart) {
        ArabicDatePickerDialog(
            initialDateMillis = state.customReportStartMillis,
            onDismiss = { pickingStart = false },
            onConfirm = { picked ->
                onSelectCustomRange(picked, state.customReportEndMillis)
                pickingStart = false
            }
        )
    }

    if (pickingEnd) {
        ArabicDatePickerDialog(
            initialDateMillis = state.customReportEndMillis,
            onDismiss = { pickingEnd = false },
            onConfirm = { picked ->
                onSelectCustomRange(state.customReportStartMillis, picked)
                pickingEnd = false
            }
        )
    }
}
