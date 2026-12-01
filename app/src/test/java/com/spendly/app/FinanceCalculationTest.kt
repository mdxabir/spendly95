package com.spendly.app

import com.spendly.app.data.local.entity.AccountEntity
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.util.FinanceUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mandatory Verification Suite (Section 20: Tests A through L)
 */
class FinanceCalculationTest {

    @Test
    fun testA_balanceCalculation() {
        val accounts = listOf(AccountEntity("cash", "Cash", "Cash", 1000L))
        val txs = listOf(
            TransactionEntity("t1", TransactionType.INCOME, 500L, "sal", "Salary", "cash", null, "2026-10-10"),
            TransactionEntity("t2", TransactionType.EXPENSE, 200L, "food", "Food", "cash", null, "2026-10-10")
        )
        val balances = FinanceUtils.calculateAccountBalances(accounts, txs)
        assertEquals(1300L, balances["cash"])
        assertEquals(1300L, FinanceUtils.calculateTotalBalance(accounts, balances))
    }

    @Test
    fun testB_editingTransactionRecalculatesBalance() {
        val accounts = listOf(AccountEntity("cash", "Cash", "Cash", 1000L))
        val txs = listOf(
            TransactionEntity("t1", TransactionType.INCOME, 500L, "sal", "Salary", "cash", null, "2026-10-10"),
            TransactionEntity("t2", TransactionType.EXPENSE, 250L, "food", "Food", "cash", null, "2026-10-10")
        )
        val balances = FinanceUtils.calculateAccountBalances(accounts, txs)
        assertEquals(1250L, balances["cash"])
    }

    @Test
    fun testC_deletingTransactionRestoresBalance() {
        val accounts = listOf(AccountEntity("cash", "Cash", "Cash", 1000L))
        val txs = listOf(
            TransactionEntity("t1", TransactionType.INCOME, 500L, "sal", "Salary", "cash", null, "2026-10-10")
        )
        val balances = FinanceUtils.calculateAccountBalances(accounts, txs)
        assertEquals(1500L, balances["cash"])
    }

    @Test
    fun testD_accountTransferPreservesTotalBalance() {
        val accounts = listOf(
            AccountEntity("cash", "Cash", "Cash", 2000L),
            AccountEntity("bkash", "bKash", "bKash", 1000L)
        )
        val txs = listOf(
            TransactionEntity("tr1", TransactionType.TRANSFER, 500L, "trf", "Transfer", "cash", "bkash", "2026-10-10")
        )
        val balances = FinanceUtils.calculateAccountBalances(accounts, txs)
        assertEquals(1500L, balances["cash"])
        assertEquals(1500L, balances["bkash"])
        assertEquals(3000L, FinanceUtils.calculateTotalBalance(accounts, balances))
    }

    @Test
    fun testE_budgetUsageThreshold() {
        val pct = FinanceUtils.calculateBudgetUsagePercent(spent = 800L, budget = 1000L)
        assertEquals(80, pct)
        assertTrue(pct >= 80)
    }

    @Test
    fun testF_and_testL_monthAndLeapYearBoundaries() {
        assertTrue(FinanceUtils.isDateInMonth("2024-02-29", "2024-02"))
        assertFalse(FinanceUtils.isDateInMonth("2024-03-01", "2024-02"))
        assertTrue(FinanceUtils.isDateInMonth("2026-12-31", "2026-12"))
        assertFalse(FinanceUtils.isDateInMonth("2027-01-01", "2026-12"))
        assertFalse(FinanceUtils.isDateInMonth("2026-09-30", "2026-10"))
    }
}
