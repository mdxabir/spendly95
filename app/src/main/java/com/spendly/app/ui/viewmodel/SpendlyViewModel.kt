package com.spendly.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spendly.app.SpendlyApp
import com.spendly.app.data.local.entity.*
import com.spendly.app.data.preferences.AppPreferencesState
import com.spendly.app.data.preferences.ThemeMode
import com.spendly.app.util.FinanceUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class AccountStats(
    val balance: Long,
    val totalIncome: Long,
    val totalExpense: Long
)

data class SpendlyUiState(
    val isReady: Boolean = false,
    val preferences: AppPreferencesState = AppPreferencesState(),
    val selectedMonth: String = FinanceUtils.currentMonthDhaka(),
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val recurringTemplates: List<RecurringTemplateEntity> = emptyList(),
    val accountBalances: Map<String, Long> = emptyMap(),
    val accountStats: Map<String, AccountStats> = emptyMap(),
    val totalBalance: Long = 0L,
    val todayExpenses: Long = 0L,
    val monthlyExpenses: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyBudget: Long = 0L,
    val categoryBudgets: Map<String, Long> = emptyMap(),
    val feedbackMessage: String? = null
) {
    val monthlyNetCashFlow: Long get() = monthlyIncome - monthlyExpenses
    val remainingMonthlyBudget: Long get() = monthlyBudget - monthlyExpenses
    val budgetUsagePercent: Int get() = FinanceUtils.calculateBudgetUsagePercent(monthlyExpenses, monthlyBudget)
}

class SpendlyViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as SpendlyApp).repository
    private val selectedMonthFlow = MutableStateFlow(FinanceUtils.currentMonthDhaka())
    private val feedbackFlow = MutableStateFlow<String?>(null)
    private val isSavingGuard = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
        }
    }

    private val coreDataFlow = combine(
        repo.accountsFlow,
        repo.transactionsFlow,
        repo.categoriesFlow,
        repo.budgetsFlow,
        repo.recurringFlow
    ) { accounts, transactions, categories, budgets, recurring ->
        CoreData(accounts, transactions, categories, budgets, recurring)
    }

    val uiState: StateFlow<SpendlyUiState> = combine(
        coreDataFlow,
        repo.preferences.preferencesFlow,
        selectedMonthFlow,
        feedbackFlow
    ) { core, prefs, month, feedback ->
        val balances = FinanceUtils.calculateAccountBalances(core.accounts, core.transactions)
        val totalBalance = FinanceUtils.calculateTotalBalance(core.accounts, balances)

        val stats = mutableMapOf<String, AccountStats>()
        core.accounts.forEach { acc ->
            val inc = core.transactions.filter { it.type == TransactionType.INCOME && it.accountId == acc.id }.sumOf { it.amount }
            val exp = core.transactions.filter { it.type == TransactionType.EXPENSE && it.accountId == acc.id }.sumOf { it.amount }
            stats[acc.id] = AccountStats(
                balance = balances[acc.id] ?: acc.openingBalance,
                totalIncome = inc,
                totalExpense = exp
            )
        }

        val today = FinanceUtils.todayDhakaString()
        var todayExp = 0L
        var monthExp = 0L
        var monthInc = 0L

        core.transactions.forEach { tx ->
            when (tx.type) {
                TransactionType.EXPENSE -> {
                    if (tx.date == today) todayExp += tx.amount
                    if (FinanceUtils.isDateInMonth(tx.date, month)) monthExp += tx.amount
                }
                TransactionType.INCOME -> {
                    if (FinanceUtils.isDateInMonth(tx.date, month)) monthInc += tx.amount
                }
                TransactionType.TRANSFER -> Unit // Excluded from income/expense/cashflow
            }
        }

        val activeBudget = core.budgets.find { it.month == month }
        val categoryBudgetMap = parseCategoryBudgets(activeBudget?.categoryLimitsJson)

        SpendlyUiState(
            isReady = true,
            preferences = prefs,
            selectedMonth = month,
            accounts = core.accounts,
            transactions = core.transactions,
            categories = core.categories,
            budgets = core.budgets,
            recurringTemplates = core.recurring,
            accountBalances = balances,
            accountStats = stats,
            totalBalance = totalBalance,
            todayExpenses = todayExp,
            monthlyExpenses = monthExp,
            monthlyIncome = monthInc,
            monthlyBudget = activeBudget?.overallLimit ?: 0L,
            categoryBudgets = categoryBudgetMap,
            feedbackMessage = feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SpendlyUiState())

    private fun parseCategoryBudgets(jsonStr: String?): Map<String, Long> {
        if (jsonStr.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(jsonStr)
            val map = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optLong(k, 0L)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun selectMonth(month: String) {
        selectedMonthFlow.value = month
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun showFeedback(msg: String) {
        feedbackFlow.value = msg
    }

    fun completeOnboarding(
        accountId: String?,
        openingBalance: Long,
        monthlyBudget: Long,
        themeMode: ThemeMode
    ) {
        viewModelScope.launch {
            if (accountId != null && openingBalance >= 0L) {
                val acc = uiState.value.accounts.find { it.id == accountId }
                if (acc != null) {
                    repo.upsertAccount(acc.copy(openingBalance = openingBalance))
                }
            }
            if (monthlyBudget > 0L) {
                repo.saveBudget(FinanceUtils.currentMonthDhaka(), monthlyBudget, emptyMap())
            }
            repo.preferences.setThemeMode(themeMode)
            repo.preferences.setOnboardingCompleted(true)
        }
    }

    /**
     * Save or edit expense/income with atomic double-tap protection.
     */
    fun saveTransaction(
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
        tag: String,
        onSaved: () -> Unit = {}
    ) {
        if (amount <= 0L) {
            showFeedback("Please enter a valid amount greater than ৳0.")
            return
        }
        if (!isSavingGuard.compareAndSet(false, true)) return

        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val existing = existingId?.let { id -> uiState.value.transactions.find { it.id == id } }
                repo.upsertTransaction(
                    TransactionEntity(
                        id = existing?.id ?: "tx_${UUID.randomUUID()}",
                        type = type,
                        amount = amount,
                        categoryId = categoryId,
                        categoryName = categoryName,
                        accountId = accountId,
                        destinationAccountId = null,
                        date = date.ifBlank { FinanceUtils.todayDhakaString() },
                        time = time.ifBlank { FinanceUtils.currentTimeDhakaString() },
                        description = description.trim().ifBlank { categoryName },
                        paymentMethod = paymentMethod.trim(),
                        tag = tag.trim(),
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now
                    )
                )
                showFeedback(if (existing != null) "Transaction updated." else "Transaction saved.")
                onSaved()
            } finally {
                isSavingGuard.set(false)
            }
        }
    }

    /**
     * Save or edit inter-account money transfer with same-account protection & double-tap guard.
     */
    fun saveTransfer(
        existingId: String?,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        date: String,
        time: String,
        description: String,
        onSaved: () -> Unit = {}
    ) {
        if (amount <= 0L) {
            showFeedback("Transfer amount must be greater than ৳0.")
            return
        }
        if (fromAccountId == toAccountId) {
            showFeedback("Source and destination accounts must be different.")
            return
        }
        if (!isSavingGuard.compareAndSet(false, true)) return

        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val existing = existingId?.let { id -> uiState.value.transactions.find { it.id == id } }
                val fromName = uiState.value.accounts.find { it.id == fromAccountId }?.name ?: "Account"
                val toName = uiState.value.accounts.find { it.id == toAccountId }?.name ?: "Account"
                repo.upsertTransaction(
                    TransactionEntity(
                        id = existing?.id ?: "tx_trf_${UUID.randomUUID()}",
                        type = TransactionType.TRANSFER,
                        amount = amount,
                        categoryId = "cat_transfer",
                        categoryName = "Transfer",
                        accountId = fromAccountId,
                        destinationAccountId = toAccountId,
                        date = date.ifBlank { FinanceUtils.todayDhakaString() },
                        time = time.ifBlank { FinanceUtils.currentTimeDhakaString() },
                        description = description.trim().ifBlank { "Transfer: $fromName -> $toName" },
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now
                    )
                )
                showFeedback("Transfer recorded.")
                onSaved()
            } finally {
                isSavingGuard.set(false)
            }
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repo.deleteTransaction(id)
            showFeedback("Transaction deleted.")
        }
    }

    fun saveAccount(
        existingId: String?,
        name: String,
        type: String,
        openingBalance: Long,
        colorHex: String
    ) {
        if (name.isBlank()) {
            showFeedback("Account name cannot be empty.")
            return
        }
        viewModelScope.launch {
            val existing = existingId?.let { id -> uiState.value.accounts.find { it.id == id } }
            repo.upsertAccount(
                AccountEntity(
                    id = existing?.id ?: "acc_${UUID.randomUUID()}",
                    name = name.trim(),
                    type = type,
                    openingBalance = openingBalance,
                    iconName = existing?.iconName ?: "Wallet",
                    colorHex = colorHex,
                    includeInTotal = existing?.includeInTotal ?: true,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            showFeedback(if (existing != null) "Account updated." else "Account added.")
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            val res = repo.deleteAccount(accountId)
            showFeedback(res.fold(onSuccess = { "Account deleted." }, onFailure = { it.message ?: "Delete failed." }))
        }
    }

    fun addCategory(name: String, type: String, colorHex: String) {
        if (name.isBlank()) {
            showFeedback("Category name cannot be empty.")
            return
        }
        viewModelScope.launch {
            repo.upsertCategory(
                CategoryEntity(
                    id = "cat_${UUID.randomUUID()}",
                    name = name.trim(),
                    type = type,
                    colorHex = colorHex,
                    isDefault = false
                )
            )
            showFeedback("Category added.")
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repo.deleteCategory(categoryId)
            showFeedback(res.fold(onSuccess = { "Category deleted." }, onFailure = { it.message ?: "Delete failed." }))
        }
    }

    fun saveOverallBudget(month: String, limit: Long) {
        viewModelScope.launch {
            val currentCats = parseCategoryBudgets(uiState.value.budgets.find { it.month == month }?.categoryLimitsJson)
            repo.saveBudget(month, limit.coerceAtLeast(0L), currentCats)
            showFeedback("Monthly budget updated.")
        }
    }

    fun saveCategoryBudget(month: String, categoryId: String, limit: Long) {
        viewModelScope.launch {
            val existing = uiState.value.budgets.find { it.month == month }
            val overall = existing?.overallLimit ?: uiState.value.monthlyBudget
            val updatedMap = parseCategoryBudgets(existing?.categoryLimitsJson).toMutableMap()
            if (limit <= 0L) updatedMap.remove(categoryId) else updatedMap[categoryId] = limit
            repo.saveBudget(month, overall, updatedMap)
            showFeedback("Category budget saved.")
        }
    }

    fun addRecurringTemplate(
        title: String,
        amount: Long,
        type: TransactionType,
        categoryId: String,
        categoryName: String,
        accountId: String,
        frequency: String,
        startDate: String
    ) {
        if (title.isBlank() || amount <= 0L) {
            showFeedback("Enter a valid title and amount.")
            return
        }
        viewModelScope.launch {
            val date = startDate.ifBlank { FinanceUtils.todayDhakaString() }
            repo.upsertRecurring(
                RecurringTemplateEntity(
                    id = "rec_${UUID.randomUUID()}",
                    title = title.trim(),
                    amount = amount,
                    type = type,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    accountId = accountId,
                    frequency = frequency,
                    startDate = date,
                    nextDueDate = date,
                    reminderEnabled = true,
                    isActive = true
                )
            )
            showFeedback("Recurring reminder created.")
        }
    }

    fun confirmRecurring(template: RecurringTemplateEntity) {
        viewModelScope.launch {
            repo.confirmRecurringPayment(template)
            showFeedback("Recorded ${template.title} (${FinanceUtils.formatBDT(template.amount)}).")
        }
    }

    fun deleteRecurring(id: String) {
        viewModelScope.launch {
            repo.deleteRecurring(id)
            showFeedback("Recurring template removed.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.preferences.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setNotificationsEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setHapticsEnabled(enabled) }
    }

    fun setPinLock(pin: String?) {
        viewModelScope.launch {
            if (pin.isNullOrBlank()) {
                repo.preferences.setPinLock(false, "")
                showFeedback("App PIN lock disabled.")
            } else {
                repo.preferences.setPinLock(true, FinanceUtils.hashPin(pin))
                showFeedback("4-digit PIN lock enabled.")
            }
        }
    }

    suspend fun generateJsonBackup(): String = repo.exportJsonBackup()

    suspend fun generateCsvExport(): String = repo.exportTransactionsCsv()

    fun restoreJsonBackup(content: String) {
        viewModelScope.launch {
            val res = repo.restoreJsonBackup(content)
            showFeedback(res.fold(onSuccess = { it }, onFailure = { it.message ?: "Restore failed." }))
        }
    }

    fun importCsv(content: String) {
        viewModelScope.launch {
            val res = repo.importTransactionsCsv(content)
            showFeedback(res.fold(onSuccess = { it }, onFailure = { it.message ?: "Import failed." }))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllData()
            showFeedback("All data cleared and reset to defaults.")
        }
    }

    private data class CoreData(
        val accounts: List<AccountEntity>,
        val transactions: List<TransactionEntity>,
        val categories: List<CategoryEntity>,
        val budgets: List<BudgetEntity>,
        val recurring: List<RecurringTemplateEntity>
    )
}
