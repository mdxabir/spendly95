package com.spendly.app.data.repository

import androidx.room.withTransaction
import com.spendly.app.data.local.SpendlyDatabase
import com.spendly.app.data.local.entity.*
import com.spendly.app.data.preferences.UserPreferences
import com.spendly.app.util.FinanceUtils
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

class SpendlyRepository(
    private val db: SpendlyDatabase,
    val preferences: UserPreferences
) {
    val accountsFlow = db.accountDao().getAllAccountsFlow()
    val transactionsFlow = db.transactionDao().getAllTransactionsFlow()
    val categoriesFlow = db.categoryDao().getAllCategoriesFlow()
    val budgetsFlow = db.budgetDao().getAllBudgetsFlow()
    val recurringFlow = db.recurringDao().getActiveRecurringFlow()

    suspend fun seedDefaultsIfEmpty() {
        if (db.accountDao().count() == 0) {
            db.accountDao().insertAll(defaultAccounts())
        }
        if (db.categoryDao().count() == 0) {
            db.categoryDao().insertAll(defaultCategories())
        }
    }

    suspend fun upsertAccount(account: AccountEntity) = db.accountDao().upsert(account)

    suspend fun deleteAccount(accountId: String): Result<Unit> {
        val totalAccounts = db.accountDao().count()
        if (totalAccounts <= 1) {
            return Result.failure(IllegalStateException("At least one account is required."))
        }
        val txCount = db.transactionDao().countForAccount(accountId)
        if (txCount > 0) {
            return Result.failure(IllegalStateException("Cannot delete an account that has transactions."))
        }
        db.accountDao().deleteById(accountId)
        return Result.success(Unit)
    }

    suspend fun upsertTransaction(tx: TransactionEntity) {
        db.withTransaction {
            db.transactionDao().upsert(tx)
        }
    }

    suspend fun deleteTransaction(id: String) {
        db.withTransaction {
            db.transactionDao().deleteById(id)
        }
    }

    suspend fun upsertCategory(category: CategoryEntity) = db.categoryDao().upsert(category)

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val txCount = db.transactionDao().countForCategory(categoryId)
        if (txCount > 0) {
            return Result.failure(IllegalStateException("Cannot delete a category currently used by transactions."))
        }
        db.categoryDao().deleteById(categoryId)
        return Result.success(Unit)
    }

    suspend fun saveBudget(month: String, overallLimit: Long, categoryLimits: Map<String, Long>) {
        val json = JSONObject()
        categoryLimits.forEach { (k, v) -> if (v > 0L) json.put(k, v) }
        db.budgetDao().upsert(
            BudgetEntity(
                month = month,
                overallLimit = overallLimit,
                categoryLimitsJson = json.toString()
            )
        )
    }

    suspend fun upsertRecurring(template: RecurringTemplateEntity) = db.recurringDao().upsert(template)

    suspend fun deleteRecurring(id: String) = db.recurringDao().deleteById(id)

    /**
     * Confirming a due recurring item atomically records the transaction and advances nextDueDate.
     */
    suspend fun confirmRecurringPayment(template: RecurringTemplateEntity) {
        val today = FinanceUtils.todayDhakaString()
        val time = FinanceUtils.currentTimeDhakaString()
        val nextDate = try {
            val base = LocalDate.parse(template.nextDueDate)
            when (template.frequency) {
                "DAILY" -> base.plusDays(1)
                "WEEKLY" -> base.plusWeeks(1)
                "BIWEEKLY" -> base.plusWeeks(2)
                else -> base.plusMonths(1)
            }.toString()
        } catch (_: Exception) {
            FinanceUtils.todayDhaka().plusMonths(1).toString()
        }

        db.withTransaction {
            db.transactionDao().upsert(
                TransactionEntity(
                    id = "tx_rec_${UUID.randomUUID()}",
                    type = template.type,
                    amount = template.amount,
                    categoryId = template.categoryId,
                    categoryName = template.categoryName,
                    accountId = template.accountId,
                    date = today,
                    time = time,
                    description = template.title,
                    paymentMethod = "Recurring",
                    tag = "Recurring"
                )
            )
            db.recurringDao().upsert(template.copy(nextDueDate = nextDate))
        }
    }

    /**
     * Full JSON Backup (Accounts, Categories, Transactions, Budgets, Recurring Templates)
     */
    suspend fun exportJsonBackup(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("currency", "BDT")
        root.put("timezone", "Asia/Dhaka")
        root.put("exportedAt", System.currentTimeMillis())

        val accountsArr = JSONArray()
        db.accountDao().getAllAccountsOnce().forEach { a ->
            accountsArr.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("type", a.type)
                put("openingBalance", a.openingBalance)
                put("iconName", a.iconName)
                put("colorHex", a.colorHex)
                put("includeInTotal", a.includeInTotal)
                put("createdAt", a.createdAt)
            })
        }
        root.put("accounts", accountsArr)

        val categoriesArr = JSONArray()
        db.categoryDao().getAllCategoriesOnce().forEach { c ->
            categoriesArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("type", c.type)
                put("icon", c.icon)
                put("colorHex", c.colorHex)
                put("isDefault", c.isDefault)
            })
        }
        root.put("categories", categoriesArr)

        val txArr = JSONArray()
        db.transactionDao().getAllTransactionsOnce().forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type.name)
                put("amount", t.amount)
                put("categoryId", t.categoryId)
                put("categoryName", t.categoryName)
                put("accountId", t.accountId)
                put("destinationAccountId", t.destinationAccountId ?: JSONObject.NULL)
                put("date", t.date)
                put("time", t.time)
                put("description", t.description)
                put("paymentMethod", t.paymentMethod)
                put("tag", t.tag)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            })
        }
        root.put("transactions", txArr)

        val budgetsArr = JSONArray()
        db.budgetDao().getAllBudgetsOnce().forEach { b ->
            budgetsArr.put(JSONObject().apply {
                put("month", b.month)
                put("overallLimit", b.overallLimit)
                put("categoryLimitsJson", b.categoryLimitsJson)
            })
        }
        root.put("budgets", budgetsArr)

        val recurringArr = JSONArray()
        db.recurringDao().getAllRecurringOnce().forEach { r ->
            recurringArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("amount", r.amount)
                put("type", r.type.name)
                put("categoryId", r.categoryId)
                put("categoryName", r.categoryName)
                put("accountId", r.accountId)
                put("frequency", r.frequency)
                put("startDate", r.startDate)
                put("endDate", r.endDate ?: JSONObject.NULL)
                put("nextDueDate", r.nextDueDate)
                put("reminderEnabled", r.reminderEnabled)
                put("isActive", r.isActive)
            })
        }
        root.put("recurring", recurringArr)

        return root.toString(2)
    }

    /**
     * Validated atomic JSON restore preventing accidental corruption or duplicate transactions.
     */
    suspend fun restoreJsonBackup(jsonStr: String): Result<String> {
        return try {
            val root = JSONObject(jsonStr)
            val accountsArr = root.getJSONArray("accounts")
            val txArr = root.getJSONArray("transactions")

            val accounts = mutableListOf<AccountEntity>()
            for (i in 0 until accountsArr.length()) {
                val o = accountsArr.getJSONObject(i)
                accounts.add(
                    AccountEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        type = o.optString("type", "Other"),
                        openingBalance = o.getLong("openingBalance"),
                        iconName = o.optString("iconName", "Wallet"),
                        colorHex = o.optString("colorHex", "#32D583"),
                        includeInTotal = o.optBoolean("includeInTotal", true),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val categories = mutableListOf<CategoryEntity>()
            if (root.has("categories")) {
                val catArr = root.getJSONArray("categories")
                for (i in 0 until catArr.length()) {
                    val o = catArr.getJSONObject(i)
                    categories.add(
                        CategoryEntity(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            type = o.optString("type", "EXPENSE"),
                            icon = o.optString("icon", "Layers"),
                            colorHex = o.optString("colorHex", "#32D583"),
                            isDefault = o.optBoolean("isDefault", false)
                        )
                    )
                }
            }

            val transactions = mutableListOf<TransactionEntity>()
            for (i in 0 until txArr.length()) {
                val o = txArr.getJSONObject(i)
                val amount = o.getLong("amount")
                if (amount <= 0L) continue
                val dest = if (o.isNull("destinationAccountId")) null else o.optString("destinationAccountId").ifBlank { null }
                transactions.add(
                    TransactionEntity(
                        id = o.getString("id"),
                        type = TransactionType.valueOf(o.getString("type")),
                        amount = amount,
                        categoryId = o.optString("categoryId", "cat_other_exp"),
                        categoryName = o.optString("categoryName", "Other"),
                        accountId = o.getString("accountId"),
                        destinationAccountId = dest,
                        date = o.getString("date"),
                        time = o.optString("time", "12:00"),
                        description = o.optString("description", ""),
                        paymentMethod = o.optString("paymentMethod", ""),
                        tag = o.optString("tag", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val budgets = mutableListOf<BudgetEntity>()
            if (root.has("budgets")) {
                val bArr = root.getJSONArray("budgets")
                for (i in 0 until bArr.length()) {
                    val o = bArr.getJSONObject(i)
                    budgets.add(
                        BudgetEntity(
                            month = o.getString("month"),
                            overallLimit = o.getLong("overallLimit"),
                            categoryLimitsJson = o.optString("categoryLimitsJson", "{}")
                        )
                    )
                }
            }

            val recurring = mutableListOf<RecurringTemplateEntity>()
            if (root.has("recurring")) {
                val rArr = root.getJSONArray("recurring")
                for (i in 0 until rArr.length()) {
                    val o = rArr.getJSONObject(i)
                    recurring.add(
                        RecurringTemplateEntity(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            amount = o.getLong("amount"),
                            type = TransactionType.valueOf(o.getString("type")),
                            categoryId = o.optString("categoryId", "cat_other_exp"),
                            categoryName = o.optString("categoryName", "Other"),
                            accountId = o.getString("accountId"),
                            frequency = o.optString("frequency", "MONTHLY"),
                            startDate = o.getString("startDate"),
                            endDate = if (o.isNull("endDate")) null else o.optString("endDate").ifBlank { null },
                            nextDueDate = o.getString("nextDueDate"),
                            reminderEnabled = o.optBoolean("reminderEnabled", true),
                            isActive = o.optBoolean("isActive", true)
                        )
                    )
                }
            }

            db.withTransaction {
                if (accounts.isNotEmpty()) db.accountDao().insertAll(accounts)
                if (categories.isNotEmpty()) db.categoryDao().insertAll(categories)
                if (transactions.isNotEmpty()) db.transactionDao().insertAllReplace(transactions)
                if (budgets.isNotEmpty()) db.budgetDao().insertAll(budgets)
                if (recurring.isNotEmpty()) db.recurringDao().insertAll(recurring)
            }

            Result.success("Restored ${accounts.size} accounts and ${transactions.size} transactions.")
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid Spendly JSON backup: ${e.message}"))
        }
    }

    /**
     * CSV Export for spreadsheets & reporting
     */
    suspend fun exportTransactionsCsv(): String {
        val accounts = db.accountDao().getAllAccountsOnce().associateBy { it.id }
        val transactions = db.transactionDao().getAllTransactionsOnce()
        val sb = StringBuilder()
        sb.appendLine("ID,Type,Amount_BDT,Category,Account,DestinationAccount,Date,Time,Description,PaymentMethod,Tag")
        for (tx in transactions) {
            val accName = accounts[tx.accountId]?.name ?: tx.accountId
            val destName = tx.destinationAccountId?.let { accounts[it]?.name ?: it } ?: ""
            sb.appendLine(
                listOf(
                    tx.id,
                    tx.type.name,
                    tx.amount.toString(),
                    tx.categoryName,
                    accName,
                    destName,
                    tx.date,
                    tx.time,
                    tx.description,
                    tx.paymentMethod,
                    tx.tag
                ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
            )
        }
        return sb.toString()
    }

    /**
     * Validated CSV import preventing duplicate IDs.
     */
    suspend fun importTransactionsCsv(csvContent: String): Result<String> {
        return try {
            val lines = csvContent.lines().filter { it.isNotBlank() }
            if (lines.size <= 1) return Result.failure(IllegalArgumentException("CSV file has no transaction rows."))
            val accounts = db.accountDao().getAllAccountsOnce()
            val defaultAccountId = accounts.firstOrNull()?.id ?: "acc_cash"
            val imported = mutableListOf<TransactionEntity>()

            for (line in lines.drop(1)) {
                val cols = parseCsvRow(line)
                if (cols.size < 7) continue
                val id = cols[0].ifBlank { "tx_csv_${UUID.randomUUID()}" }
                val type = try { TransactionType.valueOf(cols[1].uppercase()) } catch (_: Exception) { continue }
                val amount = cols[2].toLongOrNull() ?: continue
                if (amount <= 0L) continue
                val categoryName = cols[3].ifBlank { "Other" }
                val accMatch = accounts.find { it.name.equals(cols[4], ignoreCase = true) || it.id == cols[4] }
                val destMatch = if (cols[5].isNotBlank()) accounts.find { it.name.equals(cols[5], ignoreCase = true) || it.id == cols[5] } else null
                val date = cols[6]
                val time = cols.getOrElse(7) { "12:00" }.ifBlank { "12:00" }
                val desc = cols.getOrElse(8) { "" }
                val method = cols.getOrElse(9) { "" }
                val tag = cols.getOrElse(10) { "" }

                imported.add(
                    TransactionEntity(
                        id = id,
                        type = type,
                        amount = amount,
                        categoryId = "cat_imported_${categoryName.lowercase().replace(" ", "_")}",
                        categoryName = categoryName,
                        accountId = accMatch?.id ?: defaultAccountId,
                        destinationAccountId = destMatch?.id,
                        date = date,
                        time = time,
                        description = desc,
                        paymentMethod = method,
                        tag = tag
                    )
                )
            }
            db.transactionDao().insertAllIgnoreDuplicates(imported)
            Result.success("Imported ${imported.size} validated transactions (duplicates skipped).")
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("CSV import failed: ${e.message}"))
        }
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    suspend fun clearAllData() {
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.budgetDao().deleteAll()
            db.recurringDao().deleteAll()
            db.accountDao().deleteAll()
            db.categoryDao().deleteAll()
            db.accountDao().insertAll(defaultAccounts())
            db.categoryDao().insertAll(defaultCategories())
        }
        preferences.clearAll()
    }

    companion object {
        fun defaultAccounts(): List<AccountEntity> = listOf(
            AccountEntity("acc_cash", "Cash", "Cash", 0L, "Banknote", "#32D583"),
            AccountEntity("acc_bkash", "bKash", "bKash", 0L, "Smartphone", "#E2136E"),
            AccountEntity("acc_nagad", "Nagad", "Nagad", 0L, "Zap", "#F7941D"),
            AccountEntity("acc_bank", "Bank Account", "Bank Account", 0L, "Building2", "#4E95FF"),
            AccountEntity("acc_card", "Card", "Card", 0L, "CreditCard", "#A855F7"),
            AccountEntity("acc_other", "Other", "Other", 0L, "Wallet", "#64748B")
        )

        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity("cat_food", "Food", "EXPENSE", "Utensils", "#F59E0B", true),
            CategoryEntity("cat_trans", "Transportation", "EXPENSE", "Car", "#3B82F6", true),
            CategoryEntity("cat_edu", "Education", "EXPENSE", "GraduationCap", "#10B981", true),
            CategoryEntity("cat_shop", "Shopping", "EXPENSE", "ShoppingBag", "#EC4899", true),
            CategoryEntity("cat_cloth", "Clothing", "EXPENSE", "Shirt", "#8B5CF6", true),
            CategoryEntity("cat_mobile", "Mobile & Internet", "EXPENSE", "Wifi", "#06B6D4", true),
            CategoryEntity("cat_health", "Health", "EXPENSE", "HeartPulse", "#EF4444", true),
            CategoryEntity("cat_fam", "Family", "EXPENSE", "Users", "#F97316", true),
            CategoryEntity("cat_ent", "Entertainment", "EXPENSE", "Gamepad2", "#6366F1", true),
            CategoryEntity("cat_biz_exp", "Business", "EXPENSE", "Briefcase", "#14B8A6", true),
            CategoryEntity("cat_other_exp", "Other", "EXPENSE", "Layers", "#64748B", true),
            CategoryEntity("cat_tuition", "Tuition", "INCOME", "BookOpen", "#3B82F6", true),
            CategoryEntity("cat_salary", "Salary", "INCOME", "Briefcase", "#10B981", true),
            CategoryEntity("cat_biz_inc", "Business", "INCOME", "TrendingUp", "#F59E0B", true),
            CategoryEntity("cat_freelance", "Freelancing", "INCOME", "Laptop", "#8B5CF6", true),
            CategoryEntity("cat_gift", "Gift", "INCOME", "Gift", "#EC4899", true),
            CategoryEntity("cat_other_inc", "Other", "INCOME", "PlusCircle", "#64748B", true)
        )
    }
}
