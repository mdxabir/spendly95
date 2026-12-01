package com.spendly.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TransactionType {
    EXPENSE, INCOME, TRANSFER
}

class SpendlyConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // Cash, bKash, Nagad, Bank Account, Card, Other
    val openingBalance: Long, // Whole Taka (BDT)
    val iconName: String = "Wallet",
    val colorHex: String = "#32D583",
    val includeInTotal: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    val amount: Long, // Exact integer BDT
    val categoryId: String,
    val categoryName: String,
    val accountId: String, // Source for EXPENSE/TRANSFER, target for INCOME
    val destinationAccountId: String? = null, // Destination for TRANSFER only
    val date: String, // YYYY-MM-DD (Asia/Dhaka)
    val time: String = "12:00",
    val description: String = "",
    val paymentMethod: String = "",
    val tag: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // EXPENSE or INCOME
    val icon: String = "Layers",
    val colorHex: String = "#32D583",
    val isDefault: Boolean = false
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val month: String, // YYYY-MM
    val overallLimit: Long,
    val categoryLimitsJson: String = "{}"
)

@Entity(tableName = "recurring_templates")
data class RecurringTemplateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amount: Long,
    val type: TransactionType,
    val categoryId: String,
    val categoryName: String,
    val accountId: String,
    val frequency: String, // DAILY, WEEKLY, BIWEEKLY, MONTHLY
    val startDate: String,
    val endDate: String? = null,
    val nextDueDate: String,
    val reminderEnabled: Boolean = true,
    val isActive: Boolean = true
)
