package com.spendly.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.parseHexColor
import com.spendly.app.ui.viewmodel.SpendlyUiState
import com.spendly.app.util.FinanceUtils

@Composable
fun ReportsScreen(
    state: SpendlyUiState,
    onCategoryTap: (categoryId: String) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var rangeDays by remember { mutableIntStateOf(7) }

    val dailyData = remember(state.transactions, rangeDays) {
        val today = FinanceUtils.todayDhaka()
        (rangeDays - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val iso = d.toString()
            val amt = state.transactions
                .filter { it.type == TransactionType.EXPENSE && it.date == iso }
                .sumOf { it.amount }
            iso to amt
        }
    }

    val totalPeriodExpense = remember(dailyData) { dailyData.sumOf { it.second } }
    val avgDailyExpense = remember(totalPeriodExpense, rangeDays) {
        if (rangeDays > 0) totalPeriodExpense / rangeDays else 0L
    }
    val maxDay = remember(dailyData) { (dailyData.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(100L) }

    val prevMonth = remember(state.selectedMonth) { FinanceUtils.previousMonth(state.selectedMonth) }
    val prevMonthExpenses = remember(state.transactions, prevMonth) {
        state.transactions
            .filter { it.type == TransactionType.EXPENSE && FinanceUtils.isDateInMonth(it.date, prevMonth) }
            .sumOf { it.amount }
    }
    val monthDeltaPct = remember(state.monthlyExpenses, prevMonthExpenses) {
        if (prevMonthExpenses > 0L) (((state.monthlyExpenses - prevMonthExpenses) * 100L) / prevMonthExpenses).toInt() else 0
    }

    val categoryBreakdown = remember(state.transactions, state.categories, state.selectedMonth) {
        val grouped = mutableMapOf<String, Triple<String, String, Long>>()
        state.transactions
            .filter { it.type == TransactionType.EXPENSE && FinanceUtils.isDateInMonth(it.date, state.selectedMonth) }
            .forEach { tx ->
                val catHex = state.categories.find { it.id == tx.categoryId }?.colorHex ?: "#32D583"
                val cur = grouped[tx.categoryId]
                grouped[tx.categoryId] = Triple(tx.categoryName, catHex, (cur?.third ?: 0L) + tx.amount)
            }
        grouped.entries.sortedByDescending { it.value.third }
    }

    val highestCategory = categoryBreakdown.firstOrNull()?.value?.first ?: "None"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "reports_header") {
            Text("Reports & Analytics", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Range Toggle (7d / 30d)
        item(key = "range_toggle") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(7 to "Last 7 Days", 30 to "Last 30 Days").forEach { (days, label) ->
                    val active = rangeDays == days
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.accentVibrant else colors.card)
                            .clickable { rangeDays = days }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (active) colors.background else colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Summary Metrics
        item(key = "kpi_row") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text("Avg. Daily Spend", color = colors.textSecondary, fontSize = 11.sp)
                    Text(FinanceUtils.formatBDT(avgDailyExpense), color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Highest: $highestCategory", color = colors.accentMint, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text("vs. Previous Month", color = colors.textSecondary, fontSize = 11.sp)
                    Text(
                        text = if (prevMonthExpenses == 0L) "—" else "${if (monthDeltaPct > 0) "+" else ""}$monthDeltaPct%",
                        color = if (monthDeltaPct > 0) colors.expense else colors.income,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("Prev: ${FinanceUtils.formatBDT(prevMonthExpenses)}", color = colors.textSecondary, fontSize = 11.sp)
                }
            }
        }

        // Daily Bar Chart
        item(key = "daily_chart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Daily Spending ($rangeDays Days)", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(FinanceUtils.formatBDT(totalPeriodExpense), color = colors.expense, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                    val slotW = size.width / dailyData.size
                    val barW = (slotW * 0.6f).coerceAtLeast(4f)
                    dailyData.forEachIndexed { idx, (_, amt) ->
                        val ratio = (amt.toFloat() / maxDay.toFloat()).coerceIn(0.05f, 1f)
                        val h = size.height * ratio
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = if (amt > 0L) colors.accentVibrant else colors.border,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }
        }

        // Monthly Income vs Expense
        item(key = "income_vs_expense") {
            val combined = (state.monthlyIncome + state.monthlyExpenses).coerceAtLeast(1L)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Income vs. Expenses (${FinanceUtils.formatMonthDisplay(state.selectedMonth)})", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Income", color = colors.income, fontSize = 12.sp)
                    Text(FinanceUtils.formatBDT(state.monthlyIncome), color = colors.income, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (state.monthlyIncome.toFloat() / combined.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = colors.income,
                    trackColor = colors.background
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Expenses", color = colors.expense, fontSize = 12.sp)
                    Text(FinanceUtils.formatBDT(state.monthlyExpenses), color = colors.expense, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (state.monthlyExpenses.toFloat() / combined.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = colors.expense,
                    trackColor = colors.background
                )
            }
        }

        // Donut Chart & Category Breakdown (Tap to Drill Down)
        item(key = "donut_breakdown_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Category Breakdown", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Tap a category to open its filtered transactions.", color = colors.textSecondary, fontSize = 11.sp)
            }
        }

        if (categoryBreakdown.isEmpty()) {
            item(key = "empty_reports") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No spending recorded for this month yet.", color = colors.textSecondary, fontSize = 13.sp)
                }
            }
        } else {
            item(key = "donut_canvas") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val totalExp = state.monthlyExpenses.coerceAtLeast(1L)
                    Canvas(modifier = Modifier.size(160.dp)) {
                        var startAngle = -90f
                        categoryBreakdown.forEach { (_, triple) ->
                            val sweep = (triple.third.toFloat() / totalExp.toFloat()) * 360f
                            drawArc(
                                color = parseHexColor(triple.second),
                                startAngle = startAngle,
                                sweepAngle = sweep.coerceAtLeast(2f),
                                useCenter = false,
                                style = Stroke(width = 28f, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Spent", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.monthlyExpenses), color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(categoryBreakdown, key = { it.key }) { (catId, triple) ->
                val pct = FinanceUtils.calculateBudgetUsagePercent(triple.third, state.monthlyExpenses)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .clickable { onCategoryTap(catId) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(11.dp).clip(CircleShape).background(parseHexColor(triple.second)))
                        Text(triple.first, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("${FinanceUtils.formatBDT(triple.third)} ($pct%)", color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
