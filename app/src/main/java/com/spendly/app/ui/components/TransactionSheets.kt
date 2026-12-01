package com.spendly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.AccountEntity
import com.spendly.app.data.local.entity.CategoryEntity
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.parseHexColor
import com.spendly.app.util.FinanceUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    initialType: TransactionType,
    editingTransaction: TransactionEntity?,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    accountBalances: Map<String, Long>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        type: TransactionType,
        amount: Long,
        categoryId: String,
        categoryName: String,
        accountId: String,
        date: String,
        time: String,
        description: String,
        paymentMethod: String,
        tag: String
    ) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var type by remember(editingTransaction, initialType) {
        mutableStateOf(
            when {
                editingTransaction != null && editingTransaction.type != TransactionType.TRANSFER -> editingTransaction.type
                initialType == TransactionType.INCOME -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            }
        )
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.amount?.toString() ?: "")
    }
    var selectedAccountId by remember(editingTransaction, accounts) {
        mutableStateOf(editingTransaction?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    val matchingCategories = remember(categories, type) {
        categories.filter { it.type == type.name }
    }
    var selectedCategoryId by remember(editingTransaction, type, matchingCategories) {
        mutableStateOf(
            editingTransaction?.categoryId?.takeIf { id -> matchingCategories.any { it.id == id } }
                ?: matchingCategories.firstOrNull()?.id.orEmpty()
        )
    }
    var dateText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.date ?: FinanceUtils.todayDhakaString())
    }
    var timeText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.time ?: FinanceUtils.currentTimeDhakaString())
    }
    var description by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.description ?: "")
    }
    var paymentMethod by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.paymentMethod ?: "")
    }
    var tag by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.tag ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingTransaction != null) "Edit Transaction" else "Record Transaction",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            // Expense / Income Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(TransactionType.EXPENSE to "Expense", TransactionType.INCOME to "Income").forEach { (t, label) ->
                    val active = type == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active) {
                                    if (t == TransactionType.EXPENSE) colors.expense.copy(alpha = 0.2f)
                                    else colors.income.copy(alpha = 0.2f)
                                } else colors.background
                            )
                            .clickable { type = t }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) {
                                if (t == TransactionType.EXPENSE) colors.expense else colors.income
                            } else colors.textSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Large Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Amount (৳ BDT)") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.accentVibrant) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick BDT Shortcuts
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(50L, 100L, 500L, 1000L, 5000L).forEach { delta ->
                    AssistChip(
                        onClick = {
                            val current = amountText.toLongOrNull() ?: 0L
                            amountText = (current + delta).toString()
                        },
                        label = { Text("+৳$delta", color = colors.accentMint, fontSize = 12.sp) }
                    )
                }
            }

            // Account Selection
            Text(
                text = if (type == TransactionType.INCOME) "Deposit Into Account" else "Pay From Account",
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val selected = acc.id == selectedAccountId
                    val bal = accountBalances[acc.id] ?: acc.openingBalance
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.activePill else colors.background)
                            .border(1.dp, if (selected) colors.accentVibrant else colors.border, RoundedCornerShape(14.dp))
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(acc.name, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(FinanceUtils.formatBDT(bal), color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
            }

            // Category Selection
            Text("Category", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                matchingCategories.forEach { cat ->
                    val selected = cat.id == selectedCategoryId
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.activePill else colors.background)
                            .border(1.dp, if (selected) colors.accentVibrant else colors.border, RoundedCornerShape(14.dp))
                            .clickable { selectedCategoryId = cat.id }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(cat.colorHex))
                        )
                        Text(cat.name, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Date & Time
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = timeText,
                    onValueChange = { timeText = it },
                    label = { Text("Time") },
                    singleLine = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = { paymentMethod = it },
                    label = { Text("Payment Method") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text("Tag") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            errorMsg?.let {
                Text(it, color = colors.expense, fontSize = 12.sp)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        val cat = matchingCategories.find { it.id == selectedCategoryId }
                        when {
                            amt <= 0L -> errorMsg = "Enter a valid amount greater than ৳0."
                            selectedAccountId.isBlank() -> errorMsg = "Select an account."
                            cat == null -> errorMsg = "Select a category."
                            else -> onSave(
                                editingTransaction?.id,
                                type,
                                amt,
                                cat.id,
                                cat.name,
                                selectedAccountId,
                                dateText,
                                timeText,
                                description,
                                paymentMethod,
                                tag
                            )
                        }
                    },
                    modifier = Modifier.weight(1.6f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) {
                    Text(if (editingTransaction != null) "Save Changes" else "Save Transaction", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSheet(
    editingTransfer: TransactionEntity?,
    accounts: List<AccountEntity>,
    accountBalances: Map<String, Long>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        date: String,
        time: String,
        description: String
    ) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var fromId by remember(editingTransfer, accounts) {
        mutableStateOf(editingTransfer?.accountId ?: accounts.firstOrNull()?.id.orEmpty())
    }
    var toId by remember(editingTransfer, accounts) {
        mutableStateOf(
            editingTransfer?.destinationAccountId
                ?: accounts.firstOrNull { it.id != fromId }?.id.orEmpty()
        )
    }
    var amountText by remember(editingTransfer) {
        mutableStateOf(editingTransfer?.amount?.toString() ?: "")
    }
    var dateText by remember(editingTransfer) {
        mutableStateOf(editingTransfer?.date ?: FinanceUtils.todayDhakaString())
    }
    var description by remember(editingTransfer) {
        mutableStateOf(editingTransfer?.description ?: "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingTransfer != null) "Edit Account Transfer" else "Transfer Between Accounts",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Transfer Amount (৳ BDT)") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.accentVibrant) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.fillMaxWidth()
            )

            Text("From Account (Source)", color = colors.textSecondary, fontSize = 12.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val selected = acc.id == fromId
                    val bal = accountBalances[acc.id] ?: acc.openingBalance
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.activePill else colors.background)
                            .border(1.dp, if (selected) colors.accentVibrant else colors.border, RoundedCornerShape(14.dp))
                            .clickable {
                                fromId = acc.id
                                if (toId == acc.id) {
                                    toId = accounts.firstOrNull { it.id != acc.id }?.id.orEmpty()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(acc.name, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(FinanceUtils.formatBDT(bal), color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
            }

            Text("To Account (Destination)", color = colors.textSecondary, fontSize = 12.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val isSame = acc.id == fromId
                    val selected = acc.id == toId && !isSame
                    val bal = accountBalances[acc.id] ?: acc.openingBalance
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.activePill else colors.background)
                            .border(
                                1.dp,
                                if (selected) colors.transfer else colors.border,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = !isSame) { toId = acc.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            acc.name,
                            color = if (isSame) colors.textSecondary.copy(alpha = 0.4f) else colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            FinanceUtils.formatBDT(bal),
                            color = colors.textSecondary.copy(alpha = if (isSame) 0.4f else 1f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Transfers adjust both accounts without affecting total balance, income, or expenses.",
                color = colors.textSecondary,
                fontSize = 11.sp
            )

            errorMsg?.let {
                Text(it, color = colors.expense, fontSize = 12.sp)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        when {
                            amt <= 0L -> errorMsg = "Enter a valid transfer amount."
                            fromId.isBlank() || toId.isBlank() -> errorMsg = "Select both accounts."
                            fromId == toId -> errorMsg = "Cannot transfer to the same account."
                            else -> onSave(
                                editingTransfer?.id,
                                fromId,
                                toId,
                                amt,
                                dateText,
                                FinanceUtils.currentTimeDhakaString(),
                                description
                            )
                        }
                    },
                    modifier = Modifier.weight(1.6f).height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) {
                    Text("Execute Transfer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
