package com.spendly.app.util

import com.spendly.app.data.local.entity.AccountEntity
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object FinanceUtils {
    val DHAKA_ZONE: ZoneId = ZoneId.of("Asia/Dhaka")
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val DISPLAY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val DISPLAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun todayDhaka(): LocalDate = LocalDate.now(DHAKA_ZONE)

    fun todayDhakaString(): String = todayDhaka().format(DATE_FORMATTER)

    fun currentTimeDhakaString(): String = LocalTime.now(DHAKA_ZONE).format(TIME_FORMATTER)

    fun currentMonthDhaka(): String = todayDhakaString().substring(0, 7)

    fun formatDateDisplay(isoDate: String): String {
        return try {
            LocalDate.parse(isoDate, DATE_FORMATTER).format(DISPLAY_DATE_FORMATTER)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatRelativeDate(isoDate: String): String {
        val today = todayDhaka()
        val yesterday = today.minusDays(1)
        return when (isoDate) {
            today.format(DATE_FORMATTER) -> "Today"
            yesterday.format(DATE_FORMATTER) -> "Yesterday"
            else -> formatDateDisplay(isoDate)
        }
    }

    fun formatMonthDisplay(yearMonthStr: String): String {
        return try {
            YearMonth.parse(yearMonthStr).format(DISPLAY_MONTH_FORMATTER)
        } catch (_: Exception) {
            yearMonthStr
        }
    }

    fun previousMonth(yearMonthStr: String): String {
        return try {
            YearMonth.parse(yearMonthStr).minusMonths(1).toString()
        } catch (_: Exception) {
            yearMonthStr
        }
    }

    fun nextMonth(yearMonthStr: String): String {
        return try {
            YearMonth.parse(yearMonthStr).plusMonths(1).toString()
        } catch (_: Exception) {
            yearMonthStr
        }
    }

    /**
     * Exact integer BDT formatting with South Asian digit grouping (e.g. 125000 -> "৳ 1,25,000")
     */
    fun formatBDT(amount: Long, showPlus: Boolean = false): String {
        val isNegative = amount < 0L
        val formatted = formatIndianGrouping(abs(amount))
        return when {
            isNegative -> "-৳ $formatted"
            showPlus && amount > 0L -> "+৳ $formatted"
            else -> "৳ $formatted"
        }
    }

    private fun formatIndianGrouping(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    /**
     * Authoritative Account Balance Calculation:
     * Opening + Income - Expense + Transfers Received - Transfers Sent
     */
    fun calculateAccountBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<String, Long> {
        val balances = accounts.associate { it.id to it.openingBalance }.toMutableMap()
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) + tx.amount
                }
                TransactionType.EXPENSE -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - tx.amount
                }
                TransactionType.TRANSFER -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - tx.amount
                    tx.destinationAccountId?.let { destId ->
                        balances[destId] = (balances[destId] ?: 0L) + tx.amount
                    }
                }
            }
        }
        return balances
    }

    /**
     * Authoritative Overall Balance: Sum of all included account balances.
     */
    fun calculateTotalBalance(
        accounts: List<AccountEntity>,
        accountBalances: Map<String, Long>
    ): Long {
        return accounts
            .filter { it.includeInTotal }
            .sumOf { accountBalances[it.id] ?: it.openingBalance }
    }

    /**
     * Start-inclusive, end-exclusive calendar month check in Asia/Dhaka format.
     */
    fun isDateInMonth(isoDate: String, yearMonthStr: String): Boolean {
        return try {
            val date = LocalDate.parse(isoDate, DATE_FORMATTER)
            val ym = YearMonth.parse(yearMonthStr)
            val start = ym.atDay(1)
            val endExclusive = ym.plusMonths(1).atDay(1)
            !date.isBefore(start) && date.isBefore(endExclusive)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Compute budget usage percentage using exact integer arithmetic (0 when budget <= 0).
     */
    fun calculateBudgetUsagePercent(spent: Long, budget: Long): Int {
        if (budget <= 0L) return 0
        return ((spent * 100L) / budget).toInt()
    }

    /**
     * Salted SHA-256 hash so PIN is never stored in plain text.
     */
    fun hashPin(pin: String): String {
        val salted = "${pin}_spendly_bdt_salt_v1"
        val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
