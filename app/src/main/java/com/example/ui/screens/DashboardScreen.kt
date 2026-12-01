package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryBudgetStatus
import com.example.domain.Formatters
import com.example.domain.SafetyStatusLevel
import com.example.ui.MainUiState
import com.example.ui.components.KpiStatCard
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySecondary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueHighlight
import com.example.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    state: MainUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onQuickAddCharity: () -> Unit,
    onQuickAddSavings: () -> Unit,
    onOpenCharity: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenHomeSafety: () -> Unit,
    onOpenRation: () -> Unit,
    onOpenBudgetEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = state.dashboard
    val safety = state.homeSafety
    val blueAccent = MaterialTheme.colorScheme.secondary
    val navyAccent = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            MonthSelectorBar(
                monthKey = state.selectedMonthKey,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )
        }

        // Hero Balance Card
        item {
            HeroBalanceCard(
                availableBalance = dash.availableBalance,
                totalIncome = dash.totalIncome,
                totalExpenses = dash.totalExpenses
            )
        }

        // Quick Actions
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    QuickActionChip(
                        label = "إضافة مصروف",
                        icon = Icons.Filled.AddCircle,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        testTag = "quick_add_expense_btn",
                        onClick = onQuickAddExpense
                    )
                }
                item {
                    QuickActionChip(
                        label = "إضافة دخل",
                        icon = Icons.Filled.AccountBalanceWallet,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "quick_add_income_btn",
                        onClick = onQuickAddIncome
                    )
                }
                item {
                    QuickActionChip(
                        label = "إخراج صدقة",
                        icon = Icons.Filled.VolunteerActivism,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        testTag = "quick_add_charity_btn",
                        onClick = onQuickAddCharity
                    )
                }
                item {
                    QuickActionChip(
                        label = "إضافة مبلغ للادخار",
                        icon = Icons.Filled.Savings,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        testTag = "quick_add_savings_btn",
                        onClick = onQuickAddSavings
                    )
                }
            }
        }

        // Smart Home Safety Summary Banner
        item {
            val (badgeColor, statusIcon) = when (safety.statusLevel) {
                SafetyStatusLevel.SAFE -> blueAccent to Icons.Filled.Shield
                SafetyStatusLevel.WARNING -> WarningAmber to Icons.Filled.HealthAndSafety
                SafetyStatusLevel.OVER_BUDGET -> DangerRed to Icons.Filled.HealthAndSafety
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenHomeSafety)
                    .testTag("dashboard_safety_banner"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = badgeColor.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = badgeColor
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "أمان البيت: ${safety.statusLevel.titleAr}",
                            style = MaterialTheme.typography.titleSmall,
                            color = badgeColor
                        )
                        Text(
                            text = "المتاح للشراء الإضافي الآمن: ${Formatters.formatEgp(safety.safeExtraPurchaseAmount)} • يكفي ${safety.estimatedDaysCovered} يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Charity & Savings & Emergency Fund Grid
        item {
            SectionHeader(
                title = "الصدقات والادخار والطوارئ",
                subtitle = "الأهداف لا تُخصم تلقائيًا — يتم الخصم عند التنفيذ الفعلي فقط"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "صدقات تم إخراجها",
                        value = Formatters.formatEgp(dash.charityGivenThisMonth),
                        subtitle = "السنوي: ${Formatters.formatEgp(dash.charityGivenThisYear)}",
                        icon = Icons.Filled.Favorite,
                        accentColor = blueAccent,
                        onClick = onOpenCharity,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "المتبقي من هدف الصدقة",
                        value = Formatters.formatEgp(dash.charityReservedRemaining),
                        subtitle = "الهدف: ${Formatters.formatEgp(state.config.monthlyCharityBudget)}",
                        icon = Icons.Filled.VolunteerActivism,
                        accentColor = navyAccent,
                        onClick = onOpenCharity,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "إجمالي الادخار",
                        value = Formatters.formatEgp(dash.totalSavingsNet),
                        subtitle = "هذا الشهر: ${Formatters.formatEgp(dash.monthlySavingsNet)}",
                        icon = Icons.Filled.Savings,
                        accentColor = blueAccent,
                        onClick = onOpenSavings,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "صندوق الطوارئ",
                        value = Formatters.formatEgp(dash.emergencyFundBalance),
                        subtitle = "الهدف ${Formatters.formatPercent(dash.emergencyGoalProgress)} (${Formatters.formatEgp(dash.emergencyFundGoal, false)})",
                        icon = Icons.Filled.Shield,
                        accentColor = navyAccent,
                        onClick = onOpenSavings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Ration Quick Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRation),
                shape = RoundedCornerShape(18.dp),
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(blueAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBasket,
                                contentDescription = null,
                                tint = blueAccent
                            )
                        }
                        Column {
                            Text(
                                text = "متابعة التموين الشهري",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "المتبقي من البطاقة: ${Formatters.formatEgp(state.rationSummary.rationRemainingBalance)} • وفّرت ${Formatters.formatEgp(state.rationSummary.totalSavedByRation)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Budget Progress per Category
        item {
            SectionHeader(
                title = "الميزانية المتبقية لكل بند",
                subtitle = "توزيع الدخل والبنود السبعة للأسرة",
                actionText = "تعديل البنود",
                onActionClick = onOpenBudgetEditor
            )
        }

        items(dash.categoryStatuses, key = { it.key.name }) { status ->
            BudgetCategoryProgressRow(status = status)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroBalanceCard(
    availableBalance: Double,
    totalIncome: Double,
    totalExpenses: Double
) {
    val gradient = Brush.linearGradient(
        colors = listOf(NavyPrimary, NavySecondary, DeepBlue)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
            .testTag("hero_balance_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الرصيد المتاح حاليًا",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "رصيد فعلي",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                text = Formatters.formatEgp(availableBalance),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = if (availableBalance < 0) Color(0xFFFCA5A5) else Color.White,
                modifier = Modifier.testTag("hero_available_balance_text")
            )

            Text(
                text = "يُخصم فقط ما يتم صرفه أو إخراجه للصدقة أو تحويله فعليًا للادخار",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = SkyBlueHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "إجمالي الدخل",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = Formatters.formatEgp(totalIncome),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "إجمالي المصروفات",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Text(
                                text = Formatters.formatEgp(totalExpenses),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun BudgetCategoryProgressRow(status: CategoryBudgetStatus) {
    val normalBlue = MaterialTheme.colorScheme.secondary
    val barColor = when {
        status.usageRatio > 1f && status.key.isSpendableCategory -> DangerRed
        status.usageRatio >= 0.8f && status.key.isSpendableCategory -> WarningAmber
        else -> normalBlue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = status.titleAr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (status.remainingAmount >= 0) {
                        "المتبقي: ${Formatters.formatEgp(status.remainingAmount)}"
                    } else {
                        "تجاوز: ${Formatters.formatEgp(-status.remainingAmount)}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (status.remainingAmount < 0 && status.key.isSpendableCategory) {
                        DangerRed
                    } else {
                        normalBlue
                    }
                )
            }

            LinearProgressIndicator(
                progress = { status.usageRatio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "المنفق/المسجل: ${Formatters.formatEgp(status.spentAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "المستهدف: ${Formatters.formatEgp(status.plannedAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
