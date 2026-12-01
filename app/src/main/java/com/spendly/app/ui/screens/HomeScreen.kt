package com.spendly.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.parseHexColor
import com.spendly.app.ui.viewmodel.SpendlyUiState
import com.spendly.app.util.FinanceUtils
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    state: SpendlyUiState,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllTransactions: () -> Unit,
    onOpenReports: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val colors = LocalSpendlyColors.current
    val todayDateDisplay = remember { FinanceUtils.formatDateDisplay(FinanceUtils.todayDhakaString()) }

    val weeklyBars = remember(state.transactions) {
        val today = FinanceUtils.todayDhaka()
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val iso = d.toString()
            val label = if (offset == 0) "Today" else d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            val total = state.transactions
                .filter { it.type == TransactionType.EXPENSE && it.date == iso }
                .sumOf { it.amount }
            Triple(iso, label, total)
        }
    }
    val maxBar = remember(weeklyBars) { (weeklyBars.maxOfOrNull { it.third } ?: 0L).coerceAtLeast(100L) }

    val topCategories = remember(state.transactions, state.categories, state.selectedMonth) {
        val map = mutableMapOf<String, Pair<String, Long>>()
        state.transactions.filter {
            it.type == TransactionType.EXPENSE && FinanceUtils.isDateInMonth(it.date, state.selectedMonth)
        }.forEach { tx ->
            val current = map[tx.categoryId]
            map[tx.categoryId] = (tx.categoryName) to ((current?.second ?: 0L) + tx.amount)
        }
        map.entries.sortedByDescending { it.value.second }.take(4)
    }

    val budgetProgress by animateFloatAsState(
        targetValue = (state.budgetUsagePercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(600),
        label = "homeBudgetProgress"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("৳", color = colors.accentVibrant, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column {
                        Text("Spendly", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("$todayDateDisplay · Asia/Dhaka", color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = colors.textSecondary)
                }
            }
        }

        // Financial Summary Hero Card
        item(key = "summary_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Total Available Balance", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = FinanceUtils.formatBDT(state.totalBalance),
                    color = if (state.totalBalance < 0) colors.expense else colors.textPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                HorizontalDivider(color = colors.border)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Today's Expenses", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.todayExpenses), color = colors.expense, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Monthly Net Cash Flow", color = colors.textSecondary, fontSize = 11.sp)
                        Text(
                            FinanceUtils.formatBDT(state.monthlyNetCashFlow, showPlus = true),
                            color = if (state.monthlyNetCashFlow >= 0) colors.income else colors.expense,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Month Income", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.monthlyIncome), color = colors.income, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column {
                        Text("Month Expenses", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.monthlyExpenses), color = colors.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Remaining Budget", color = colors.textSecondary, fontSize = 11.sp)
                        Text(
                            if (state.monthlyBudget > 0) FinanceUtils.formatBDT(state.remainingMonthlyBudget) else "Not set",
                            color = if (state.monthlyBudget > 0 && state.remainingMonthlyBudget < 0) colors.expense else colors.accentMint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Quick Actions
        item(key = "quick_actions") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    title = "Expense",
                    icon = Icons.Rounded.ArrowDownward,
                    tint = colors.expense,
                    modifier = Modifier.weight(1f),
                    onClick = onAddExpense
                )
                QuickActionTile(
                    title = "Income",
                    icon = Icons.Rounded.ArrowUpward,
                    tint = colors.income,
                    modifier = Modifier.weight(1f),
                    onClick = onAddIncome
                )
                QuickActionTile(
                    title = "Transfer",
                    icon = Icons.Rounded.SwapHoriz,
                    tint = colors.transfer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTransfer
                )
            }
        }

        // Budget Progress Card
        if (state.monthlyBudget > 0L) {
            item(key = "budget_progress") {
                val pct = state.budgetUsagePercent
                val barColor = when {
                    pct >= 100 -> colors.expense
                    pct >= 80 -> colors.warning
                    else -> colors.accentVibrant
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Monthly Budget ($pct%)", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${FinanceUtils.formatBDT(state.monthlyExpenses)} / ${FinanceUtils.formatBDT(state.monthlyBudget)}",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { budgetProgress },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)),
                        color = barColor,
                        trackColor = colors.background
                    )
                    if (pct >= 100) {
                        Text("Overspending warning: monthly budget limit reached or exceeded.", color = colors.expense, fontSize = 11.sp)
                    } else if (pct >= 80) {
                        Text("Alert: you have used $pct% of your monthly budget.", color = colors.warning, fontSize = 11.sp)
                    }
                }
            }
        }

        // Weekly Spending Chart (Compose Canvas)
        item(key = "weekly_chart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Weekly Spending", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Last 7 days (Asia/Dhaka)", color = colors.textSecondary, fontSize = 11.sp)
                    }
                    TextButton(onClick = onOpenReports) {
                        Text("Reports", color = colors.accentVibrant, fontSize = 12.sp)
                    }
                }

                Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                    val slotWidth = size.width / weeklyBars.size
                    val barWidth = slotWidth * 0.48f
                    weeklyBars.forEachIndexed { idx, (_, _, amount) ->
                        val ratio = (amount.toFloat() / maxBar.toFloat()).coerceIn(0.06f, 1f)
                        val barH = size.height * ratio
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = if (idx == weeklyBars.lastIndex) colors.accentVibrant
                            else if (amount > 0L) colors.accentVibrant.copy(alpha = 0.45f)
                            else colors.border,
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    weeklyBars.forEachIndexed { idx, (_, label, _) ->
                        Text(
                            text = label,
                            color = if (idx == weeklyBars.lastIndex) colors.accentVibrant else colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = if (idx == weeklyBars.lastIndex) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Individual Account Balances
        item(key = "accounts_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Accounts & Wallets", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.accounts.forEach { acc ->
                        val bal = state.accountBalances[acc.id] ?: acc.openingBalance
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.card)
                                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(acc.name, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Box(Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(acc.colorHex)))
                            }
                            Text(FinanceUtils.formatBDT(bal), color = if (bal < 0) colors.expense else colors.accentVibrant, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(acc.type, color = colors.textSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Category-wise Spending Summary
        if (topCategories.isNotEmpty()) {
            item(key = "top_categories") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Top Spending Categories", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    topCategories.forEach { (catId, pair) ->
                        val catColor = state.categories.find { it.id == catId }?.colorHex ?: "#32D583"
                        val pct = FinanceUtils.calculateBudgetUsagePercent(pair.second, state.monthlyExpenses)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(pair.first, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text("${FinanceUtils.formatBDT(pair.second)} ($pct%)", color = colors.textSecondary, fontSize = 12.sp)
                            }
                            LinearProgressIndicator(
                                progress = { (pct.coerceIn(0, 100)) / 100f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = parseHexColor(catColor),
                                trackColor = colors.background
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions Header
        item(key = "recent_header") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Transactions", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenAllTransactions) {
                    Text("View All", color = colors.accentVibrant, fontSize = 12.sp)
                }
            }
        }

        if (state.transactions.isEmpty()) {
            item(key = "recent_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No transactions recorded yet. Tap + to add your first entry.", color = colors.textSecondary, fontSize = 13.sp)
                }
            }
        } else {
            items(state.transactions.take(5), key = { it.id }) { tx ->
                TransactionRowCard(
                    tx = tx,
                    accountName = state.accounts.find { it.id == tx.accountId }?.name ?: "Account",
                    destAccountName = tx.destinationAccountId?.let { id -> state.accounts.find { it.id == id }?.name },
                    onClick = { onTransactionClick(tx) }
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSpendlyColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Text(title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    accountName: String,
    destAccountName: String?,
    onClick: () -> Unit
) {
    val colors = LocalSpendlyColors.current
    val amountColor = when (tx.type) {
        TransactionType.EXPENSE -> colors.expense
        TransactionType.INCOME -> colors.income
        TransactionType.TRANSFER -> colors.transfer
    }
    val prefix = when (tx.type) {
        TransactionType.EXPENSE -> "-"
        TransactionType.INCOME -> "+"
        TransactionType.TRANSFER -> ""
    }
    val subtitle = if (tx.type == TransactionType.TRANSFER && destAccountName != null) {
        "$accountName -> $destAccountName · ${FinanceUtils.formatRelativeDate(tx.date)}"
    } else {
        "${tx.categoryName} · $accountName · ${FinanceUtils.formatRelativeDate(tx.date)}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = tx.description.ifBlank { tx.categoryName },
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = prefix + FinanceUtils.formatBDT(tx.amount),
            color = amountColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
