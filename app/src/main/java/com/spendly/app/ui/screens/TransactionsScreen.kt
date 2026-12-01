package com.spendly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.viewmodel.SpendlyUiState
import com.spendly.app.util.FinanceUtils

@Composable
fun TransactionsScreen(
    state: SpendlyUiState,
    initialCategoryFilter: String? = null,
    onClearInitialCategoryFilter: () -> Unit = {},
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (String) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var accountFilterId by remember { mutableStateOf<String?>(null) }
    var categoryFilterId by remember(initialCategoryFilter) { mutableStateOf(initialCategoryFilter) }
    var sortOption by remember { mutableStateOf("NEWEST") }

    var detailTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var confirmDeleteTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val filtered = remember(state.transactions, searchQuery, typeFilter, accountFilterId, categoryFilterId, sortOption) {
        state.transactions.filter { tx ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.categoryName.lowercase().contains(q) ||
                tx.tag.lowercase().contains(q) ||
                tx.paymentMethod.lowercase().contains(q)
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesAccount = accountFilterId == null ||
                tx.accountId == accountFilterId ||
                tx.destinationAccountId == accountFilterId
            val matchesCategory = categoryFilterId == null || tx.categoryId == categoryFilterId
            matchesQuery && matchesType && matchesAccount && matchesCategory
        }.let { list ->
            when (sortOption) {
                "OLDEST" -> list.sortedWith(compareBy({ it.date }, { it.time }))
                "HIGHEST" -> list.sortedByDescending { it.amount }
                "LOWEST" -> list.sortedBy { it.amount }
                else -> list.sortedWith(compareByDescending<TransactionEntity> { it.date }.thenByDescending { it.time })
            }
        }
    }

    val groupedByDate = remember(filtered) {
        filtered.groupBy { it.date }.entries.toList()
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Text("Transactions", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        item(key = "search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search description, category, or tag...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "type_and_sort_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipItem("All", typeFilter == null) { typeFilter = null }
                    FilterChipItem("Expense", typeFilter == TransactionType.EXPENSE) { typeFilter = TransactionType.EXPENSE }
                    FilterChipItem("Income", typeFilter == TransactionType.INCOME) { typeFilter = TransactionType.INCOME }
                    FilterChipItem("Transfer", typeFilter == TransactionType.TRANSFER) { typeFilter = TransactionType.TRANSFER }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipItem("All Wallets", accountFilterId == null) { accountFilterId = null }
                    state.accounts.forEach { acc ->
                        FilterChipItem(acc.name, accountFilterId == acc.id) { accountFilterId = acc.id }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("NEWEST" to "Newest", "OLDEST" to "Oldest", "HIGHEST" to "Highest ৳", "LOWEST" to "Lowest ৳").forEach { (key, label) ->
                        FilterChipItem(label, sortOption == key) { sortOption = key }
                    }
                    if (categoryFilterId != null) {
                        val catName = state.categories.find { it.id == categoryFilterId }?.name ?: "Category"
                        FilterChipItem("Category: $catName ×", true) {
                            categoryFilterId = null
                            onClearInitialCategoryFilter()
                        }
                    }
                }
            }
        }

        item(key = "filtered_totals") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Filtered Income", color = colors.textSecondary, fontSize = 11.sp)
                    Text(FinanceUtils.formatBDT(filteredIncome), color = colors.income, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Filtered Expenses", color = colors.textSecondary, fontSize = 11.sp)
                    Text(FinanceUtils.formatBDT(filteredExpense), color = colors.expense, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        if (groupedByDate.isEmpty()) {
            item(key = "empty_list") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No transactions match your current filters.", color = colors.textSecondary, fontSize = 13.sp)
                }
            }
        } else {
            groupedByDate.forEach { (dateStr, dayItems) ->
                val dayNet = dayItems.sumOf {
                    when (it.type) {
                        TransactionType.INCOME -> it.amount
                        TransactionType.EXPENSE -> -it.amount
                        TransactionType.TRANSFER -> 0L
                    }
                }
                item(key = "header_$dateStr") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(FinanceUtils.formatRelativeDate(dateStr), color = colors.accentMint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Net: ${FinanceUtils.formatBDT(dayNet, showPlus = true)}", color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
                items(dayItems, key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        accountName = state.accounts.find { it.id == tx.accountId }?.name ?: "Account",
                        destAccountName = tx.destinationAccountId?.let { id -> state.accounts.find { it.id == id }?.name },
                        onClick = { detailTx = tx }
                    )
                }
            }
        }
    }

    // Transaction Details Dialog
    detailTx?.let { tx ->
        val accName = state.accounts.find { it.id == tx.accountId }?.name ?: "Account"
        val destName = tx.destinationAccountId?.let { id -> state.accounts.find { it.id == id }?.name }
        AlertDialog(
            onDismissRequest = { detailTx = null },
            containerColor = colors.card,
            title = { Text(tx.description.ifBlank { tx.categoryName }, color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Amount: ${FinanceUtils.formatBDT(tx.amount)}", color = colors.accentVibrant, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Type: ${tx.type.name}", color = colors.textSecondary, fontSize = 13.sp)
                    Text("Category: ${tx.categoryName}", color = colors.textSecondary, fontSize = 13.sp)
                    Text("Account: $accName", color = colors.textSecondary, fontSize = 13.sp)
                    if (destName != null) {
                        Text("Destination: $destName", color = colors.textSecondary, fontSize = 13.sp)
                    }
                    Text("Date: ${FinanceUtils.formatDateDisplay(tx.date)} · ${tx.time}", color = colors.textSecondary, fontSize = 13.sp)
                    if (tx.paymentMethod.isNotBlank()) Text("Method: ${tx.paymentMethod}", color = colors.textSecondary, fontSize = 13.sp)
                    if (tx.tag.isNotBlank()) Text("Tag: ${tx.tag}", color = colors.textSecondary, fontSize = 13.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailTx = null
                        onEditTransaction(tx)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Edit", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        detailTx = null
                        confirmDeleteTx = tx
                    }
                ) { Text("Delete", color = colors.expense) }
            }
        )
    }

    // Delete Confirmation Dialog
    confirmDeleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTx = null },
            containerColor = colors.card,
            title = { Text("Delete Transaction?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Delete this ${FinanceUtils.formatBDT(tx.amount)} record? Affected account balances and budgets will update immediately.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx.id)
                        confirmDeleteTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expense)
                ) { Text("Confirm Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTx = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalSpendlyColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentVibrant else colors.card)
            .border(1.dp, if (selected) colors.accentVibrant else colors.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.background else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
