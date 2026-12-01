package com.spendly.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.spendly.app.data.local.entity.TransactionEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.ui.components.AddEditTransactionSheet
import com.spendly.app.ui.components.TransferSheet
import com.spendly.app.ui.navigation.FloatingBottomNavBar
import com.spendly.app.ui.navigation.NavDestination
import com.spendly.app.ui.screens.*
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.SpendlyTheme
import com.spendly.app.ui.viewmodel.SpendlyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: SpendlyViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            SpendlyTheme(themeMode = state.preferences.themeMode) {
                if (!state.isReady) {
                    Box(modifier = Modifier.fillMaxSize())
                } else {
                    var isUnlocked by rememberSaveable { mutableStateOf(false) }
                    val needsPin = state.preferences.pinLockEnabled && state.preferences.pinHash.isNotBlank() && !isUnlocked

                    when {
                        needsPin -> {
                            PinLockScreen(
                                expectedPinHash = state.preferences.pinHash,
                                onUnlocked = { isUnlocked = true }
                            )
                        }
                        !state.preferences.hasCompletedOnboarding -> {
                            OnboardingScreen(
                                accounts = state.accounts,
                                onComplete = { accId, opening, budget, theme ->
                                    viewModel.completeOnboarding(accId, opening, budget, theme)
                                }
                            )
                        }
                        else -> {
                            SpendlyMainScaffold(state = state, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendlyMainScaffold(
    state: com.spendly.app.ui.viewmodel.SpendlyUiState,
    viewModel: SpendlyViewModel
) {
    val colors = LocalSpendlyColors.current
    var currentTab by rememberSaveable { mutableStateOf(NavDestination.HOME) }
    var reportDrillCategoryId by rememberSaveable { mutableStateOf<String?>(null) }

    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var editingTransfer by remember { mutableStateOf<TransactionEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearFeedback()
        }
    }

    // Back gesture returns from any tab to Home before exiting
    BackHandler(enabled = currentTab != NavDestination.HOME) {
        currentTab = NavDestination.HOME
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (currentTab) {
            NavDestination.HOME -> HomeScreen(
                state = state,
                onAddExpense = {
                    editingTx = null
                    addSheetType = TransactionType.EXPENSE
                    showAddSheet = true
                },
                onAddIncome = {
                    editingTx = null
                    addSheetType = TransactionType.INCOME
                    showAddSheet = true
                },
                onOpenTransfer = {
                    editingTransfer = null
                    showTransferSheet = true
                },
                onOpenSettings = { currentTab = NavDestination.MORE },
                onOpenAllTransactions = { currentTab = NavDestination.TRANSACTIONS },
                onOpenReports = { currentTab = NavDestination.REPORTS },
                onTransactionClick = { tx ->
                    if (tx.type == TransactionType.TRANSFER) {
                        editingTransfer = tx
                        showTransferSheet = true
                    } else {
                        editingTx = tx
                        addSheetType = tx.type
                        showAddSheet = true
                    }
                }
            )

            NavDestination.TRANSACTIONS -> TransactionsScreen(
                state = state,
                initialCategoryFilter = reportDrillCategoryId,
                onClearInitialCategoryFilter = { reportDrillCategoryId = null },
                onEditTransaction = { tx ->
                    if (tx.type == TransactionType.TRANSFER) {
                        editingTransfer = tx
                        showTransferSheet = true
                    } else {
                        editingTx = tx
                        addSheetType = tx.type
                        showAddSheet = true
                    }
                },
                onDeleteTransaction = { viewModel.deleteTransaction(it) }
            )

            NavDestination.REPORTS -> ReportsScreen(
                state = state,
                onCategoryTap = { catId ->
                    reportDrillCategoryId = catId
                    currentTab = NavDestination.TRANSACTIONS
                }
            )

            NavDestination.BUDGETS -> BudgetsScreen(
                state = state,
                onSelectMonth = { viewModel.selectMonth(it) },
                onSaveOverallBudget = { m, limit -> viewModel.saveOverallBudget(m, limit) },
                onSaveCategoryBudget = { m, catId, limit -> viewModel.saveCategoryBudget(m, catId, limit) }
            )

            NavDestination.MORE -> MoreScreen(state = state, viewModel = viewModel)
        }

        // Floating Add Transaction FAB on Home & Transactions
        if (currentTab == NavDestination.HOME || currentTab == NavDestination.TRANSACTIONS) {
            FloatingActionButton(
                onClick = {
                    editingTx = null
                    addSheetType = TransactionType.EXPENSE
                    showAddSheet = true
                },
                shape = CircleShape,
                containerColor = colors.accentVibrant,
                contentColor = colors.background,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 108.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Transaction")
            }
        }

        // Snackbar above floating nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
        )

        // Custom Floating Capsule Navigation Bar
        FloatingBottomNavBar(
            selectedDestination = currentTab,
            onDestinationSelected = { currentTab = it },
            hapticsEnabled = state.preferences.hapticsEnabled,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showAddSheet) {
        AddEditTransactionSheet(
            initialType = addSheetType,
            editingTransaction = editingTx,
            accounts = state.accounts,
            categories = state.categories,
            accountBalances = state.accountBalances,
            onDismiss = {
                showAddSheet = false
                editingTx = null
            },
            onSave = { existingId, type, amount, catId, catName, accId, date, time, desc, method, tag ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    type = type,
                    amount = amount,
                    categoryId = catId,
                    categoryName = catName,
                    accountId = accId,
                    date = date,
                    time = time,
                    description = desc,
                    paymentMethod = method,
                    tag = tag,
                    onSaved = {
                        showAddSheet = false
                        editingTx = null
                    }
                )
            }
        )
    }

    if (showTransferSheet) {
        TransferSheet(
            editingTransfer = editingTransfer,
            accounts = state.accounts,
            accountBalances = state.accountBalances,
            onDismiss = {
                showTransferSheet = false
                editingTransfer = null
            },
            onSave = { existingId, fromId, toId, amount, date, time, desc ->
                viewModel.saveTransfer(
                    existingId = existingId,
                    fromAccountId = fromId,
                    toAccountId = toId,
                    amount = amount,
                    date = date,
                    time = time,
                    description = desc,
                    onSaved = {
                        showTransferSheet = false
                        editingTransfer = null
                    }
                )
            }
        )
    }
}
