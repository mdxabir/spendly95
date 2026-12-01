package com.spendly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.parseHexColor
import com.spendly.app.ui.viewmodel.SpendlyUiState
import com.spendly.app.util.FinanceUtils

@Composable
fun BudgetsScreen(
    state: SpendlyUiState,
    onSelectMonth: (String) -> Unit,
    onSaveOverallBudget: (month: String, limit: Long) -> Unit,
    onSaveCategoryBudget: (month: String, categoryId: String, limit: Long) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var showOverallDialog by remember { mutableStateOf(false) }
    var editingCatPair by remember { mutableStateOf<Pair<String, String>?>(null) }

    val expenseCategories = remember(state.categories) {
        state.categories.filter { it.type == "EXPENSE" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Switcher
        item(key = "month_switcher") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSelectMonth(FinanceUtils.previousMonth(state.selectedMonth)) }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Month", tint = colors.textPrimary)
                }
                Text(
                    FinanceUtils.formatMonthDisplay(state.selectedMonth),
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { onSelectMonth(FinanceUtils.nextMonth(state.selectedMonth)) }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month", tint = colors.textPrimary)
                }
            }
        }

        // Overall Monthly Budget Card
        item(key = "overall_budget_card") {
            val pct = state.budgetUsagePercent
            val barColor = when {
                pct >= 100 -> colors.expense
                pct >= 80 -> colors.warning
                else -> colors.accentVibrant
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Overall Monthly Budget", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showOverallDialog = true }) {
                        Text(if (state.monthlyBudget > 0L) "Edit Limit" else "Set Budget", color = colors.accentVibrant)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Budget", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.monthlyBudget), color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Column {
                        Text("Spent", color = colors.textSecondary, fontSize = 11.sp)
                        Text(FinanceUtils.formatBDT(state.monthlyExpenses), color = colors.expense, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Remaining", color = colors.textSecondary, fontSize = 11.sp)
                        Text(
                            FinanceUtils.formatBDT(state.remainingMonthlyBudget),
                            color = if (state.remainingMonthlyBudget < 0) colors.expense else colors.accentMint,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (pct.coerceIn(0, 100)) / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                    color = barColor,
                    trackColor = colors.background
                )

                Text(
                    text = when {
                        state.monthlyBudget <= 0L -> "No monthly budget configured yet."
                        pct >= 100 -> "Overspending warning: $pct% of monthly budget used."
                        pct >= 80 -> "80% threshold warning: $pct% used."
                        else -> "Usage: $pct%"
                    },
                    color = if (pct >= 100) colors.expense else if (pct >= 80) colors.warning else colors.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        item(key = "cat_budgets_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Category Budgets", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Category limits live within your overall monthly budget (never double-counted).", color = colors.textSecondary, fontSize = 11.sp)
            }
        }

        items(expenseCategories, key = { it.id }) { cat ->
            val limit = state.categoryBudgets[cat.id] ?: 0L
            val spent = state.transactions
                .filter { it.type == TransactionType.EXPENSE && it.categoryId == cat.id && FinanceUtils.isDateInMonth(it.date, state.selectedMonth) }
                .sumOf { it.amount }
            val pct = FinanceUtils.calculateBudgetUsagePercent(spent, limit)
            val barColor = when {
                limit > 0L && pct >= 100 -> colors.expense
                limit > 0L && pct >= 80 -> colors.warning
                else -> parseHexColor(cat.colorHex)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .clickable { editingCatPair = cat.id to cat.name }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(cat.colorHex)))
                        Text(cat.name, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        if (limit > 0L) "Edit" else "+ Set Limit",
                        color = colors.accentVibrant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Spent: ${FinanceUtils.formatBDT(spent)}", color = colors.expense, fontSize = 12.sp)
                    Text(
                        if (limit > 0L) "Limit: ${FinanceUtils.formatBDT(limit)} ($pct%)" else "No cap set",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                if (limit > 0L) {
                    LinearProgressIndicator(
                        progress = { (pct.coerceIn(0, 100)) / 100f },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = colors.background
                    )
                }
            }
        }
    }

    if (showOverallDialog) {
        var limitText by remember { mutableStateOf(if (state.monthlyBudget > 0L) state.monthlyBudget.toString() else "") }
        AlertDialog(
            onDismissRequest = { showOverallDialog = false },
            containerColor = colors.card,
            title = { Text("Monthly Budget (${FinanceUtils.formatMonthDisplay(state.selectedMonth)})", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Budget Amount (৳ BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveOverallBudget(state.selectedMonth, limitText.toLongOrNull() ?: 0L)
                        showOverallDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showOverallDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    editingCatPair?.let { (catId, catName) ->
        val existing = state.categoryBudgets[catId] ?: 0L
        var limitText by remember(catId) { mutableStateOf(if (existing > 0L) existing.toString() else "") }
        AlertDialog(
            onDismissRequest = { editingCatPair = null },
            containerColor = colors.card,
            title = { Text("$catName Budget", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Limit (৳ BDT, 0 to clear)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategoryBudget(state.selectedMonth, catId, limitText.toLongOrNull() ?: 0L)
                        editingCatPair = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingCatPair = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}
