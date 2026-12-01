package com.spendly.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.data.local.entity.AccountEntity
import com.spendly.app.data.local.entity.TransactionType
import com.spendly.app.data.preferences.ThemeMode
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.ui.theme.parseHexColor
import com.spendly.app.ui.viewmodel.SpendlyUiState
import com.spendly.app.ui.viewmodel.SpendlyViewModel
import com.spendly.app.util.FinanceUtils
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(
    state: SpendlyUiState,
    viewModel: SpendlyViewModel
) {
    val colors = LocalSpendlyColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAccountDialog by remember { mutableStateOf<AccountEntity?>(null) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showCreateRecurringDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    // Android Storage Access Framework (SAF) Launchers for JSON Backup/Restore & CSV Export/Import
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = viewModel.generateJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                viewModel.showFeedback("Full JSON backup saved successfully.")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content != null) viewModel.restoreJsonBackup(content)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = viewModel.generateCsvExport()
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                viewModel.showFeedback("CSV exported successfully.")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content != null) viewModel.importCsv(content)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "more_header") {
            Text("Settings & More", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Theme Picker
        item(key = "theme_section") {
            SectionCard(title = "Appearance Theme") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.DARK to "Dark", ThemeMode.LIGHT to "Light", ThemeMode.SYSTEM to "System").forEach { (mode, label) ->
                        val active = state.preferences.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accentVibrant else colors.background)
                                .border(1.dp, if (active) colors.accentVibrant else colors.border, RoundedCornerShape(12.dp))
                                .clickable { viewModel.setThemeMode(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (active) colors.background else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Accounts & Opening Balances
        item(key = "accounts_section") {
            SectionCard(
                title = "Accounts & Opening Balances",
                actionLabel = "+ Add",
                onAction = { showCreateAccountDialog = true }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.accounts.forEach { acc ->
                        val stats = state.accountStats[acc.id]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.background)
                                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                                .clickable { showAccountDialog = acc }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${acc.name} (${acc.type})", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Opening: ${FinanceUtils.formatBDT(acc.openingBalance)} · Current: ${FinanceUtils.formatBDT(stats?.balance ?: acc.openingBalance)}",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(onClick = { viewModel.deleteAccount(acc.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Categories
        item(key = "categories_section") {
            SectionCard(
                title = "Categories (${state.categories.size})",
                actionLabel = "+ Add",
                onAction = { showCreateCategoryDialog = true }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.categories.take(8).forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(cat.colorHex)))
                                Text(cat.name, color = colors.textPrimary, fontSize = 13.sp)
                                Text(cat.type, color = colors.textSecondary, fontSize = 10.sp)
                            }
                            if (!cat.isDefault) {
                                TextButton(onClick = { viewModel.deleteCategory(cat.id) }) {
                                    Text("Remove", color = colors.expense, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recurring Templates & Due Confirmations
        item(key = "recurring_section") {
            SectionCard(
                title = "Recurring Expenses & Reminders",
                actionLabel = "+ Schedule",
                onAction = { showCreateRecurringDialog = true }
            ) {
                if (state.recurringTemplates.isEmpty()) {
                    Text(
                        "No recurring bills configured. Reminders notify you without silently debiting accounts.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.recurringTemplates.forEach { tpl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.background)
                                    .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(tpl.title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${FinanceUtils.formatBDT(tpl.amount)} · ${tpl.frequency} · Due ${tpl.nextDueDate}",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { viewModel.confirmRecurring(tpl) }) {
                                        Text("Confirm", color = colors.accentVibrant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { viewModel.deleteRecurring(tpl.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Backup & Restore (SAF)
        item(key = "backup_section") {
            SectionCard(title = "Backup, Restore & Export (SAF)") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "All data stays offline on your device. Uninstalling the app removes its private database unless you export a backup.",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportJsonLauncher.launch("Spendly-Backup-${FinanceUtils.todayDhakaString()}.json") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                        ) { Text("JSON Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Restore JSON", color = colors.textPrimary, fontSize = 12.sp) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportCsvLauncher.launch("Spendly-Transactions-${FinanceUtils.todayDhakaString()}.csv") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Export CSV", color = colors.textPrimary, fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Import CSV", color = colors.textPrimary, fontSize = 12.sp) }
                    }
                }
            }
        }

        // Security & Preferences
        item(key = "security_section") {
            SectionCard(title = "Security & Preferences") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showPinDialog = true }.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("App Lock PIN", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (state.preferences.pinLockEnabled) "Enabled (SHA-256 protected)" else "Disabled",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Text("Configure", color = colors.accentVibrant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recurring Notifications", color = colors.textPrimary, fontSize = 13.sp)
                        Switch(
                            checked = state.preferences.notificationsEnabled,
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Navigation Haptic Feedback", color = colors.textPrimary, fontSize = 13.sp)
                        Switch(
                            checked = state.preferences.hapticsEnabled,
                            onCheckedChange = { viewModel.setHapticsEnabled(it) }
                        )
                    }
                }
            }
        }

        // Danger Zone & About
        item(key = "danger_about") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Clear All Data", color = colors.expense, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Spendly v1.0.0 · Currency: ৳ BDT · Timezone: Asia/Dhaka · Offline Room Storage",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }

    // Edit Opening Balance Dialog
    showAccountDialog?.let { acc ->
        var name by remember(acc) { mutableStateOf(acc.name) }
        var opening by remember(acc) { mutableStateOf(acc.openingBalance.toString()) }
        AlertDialog(
            onDismissRequest = { showAccountDialog = null },
            containerColor = colors.card,
            title = { Text("Edit ${acc.name}", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Updating opening balance adjusts the baseline without creating an income record.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Name") }, singleLine = true)
                    OutlinedTextField(
                        value = opening,
                        onValueChange = { opening = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text("Opening Balance (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAccount(acc.id, name, acc.type, opening.toLongOrNull() ?: acc.openingBalance, acc.colorHex)
                        showAccountDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Update", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    // Create Account Dialog
    if (showCreateAccountDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("Bank Account") }
        var opening by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showCreateAccountDialog = false },
            containerColor = colors.card,
            title = { Text("New Account", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (e.g. Rocket, BRAC Bank)") }, singleLine = true)
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("Type (Cash/bKash/Nagad/Bank/Card)") }, singleLine = true)
                    OutlinedTextField(
                        value = opening,
                        onValueChange = { opening = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Opening Balance (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAccount(null, name, type, opening.toLongOrNull() ?: 0L, "#32D583")
                        showCreateAccountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateAccountDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    // Create Category Dialog
    if (showCreateCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("EXPENSE") }
        AlertDialog(
            onDismissRequest = { showCreateCategoryDialog = false },
            containerColor = colors.card,
            title = { Text("New Category", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EXPENSE", "INCOME").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addCategory(name, type, if (type == "INCOME") "#32D583" else "#F59E0B")
                        showCreateCategoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCategoryDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    // Create Recurring Template Dialog
    if (showCreateRecurringDialog) {
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var freq by remember { mutableStateOf("MONTHLY") }
        AlertDialog(
            onDismissRequest = { showCreateRecurringDialog = false },
            containerColor = colors.card,
            title = { Text("New Recurring Reminder", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (e.g. WiFi Bill, Rent)") }, singleLine = true)
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Amount (৳ BDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("WEEKLY", "MONTHLY").forEach { f ->
                            FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val defaultCat = state.categories.firstOrNull { it.type == "EXPENSE" }
                        val defaultAcc = state.accounts.firstOrNull()
                        viewModel.addRecurringTemplate(
                            title = title,
                            amount = amount.toLongOrNull() ?: 0L,
                            type = TransactionType.EXPENSE,
                            categoryId = defaultCat?.id ?: "cat_other_exp",
                            categoryName = defaultCat?.name ?: "Other",
                            accountId = defaultAcc?.id ?: "acc_cash",
                            frequency = freq,
                            startDate = FinanceUtils.todayDhakaString()
                        )
                        showCreateRecurringDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRecurringDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    // PIN Configuration Dialog
    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = colors.card,
            title = { Text("Configure 4-Digit PIN", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4) pin1 = it.filter { c -> c.isDigit() } },
                        label = { Text("New 4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4) pin2 = it.filter { c -> c.isDigit() } },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    err?.let { Text(it, color = colors.expense, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pin1.length != 4 -> err = "PIN must be 4 digits."
                            pin1 != pin2 -> err = "PINs do not match."
                            else -> {
                                viewModel.setPinLock(pin1)
                                showPinDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
                ) { Text("Enable PIN", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                if (state.preferences.pinLockEnabled) {
                    TextButton(onClick = {
                        viewModel.setPinLock(null)
                        showPinDialog = false
                    }) { Text("Disable PIN", color = colors.expense) }
                } else {
                    TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = colors.textSecondary) }
                }
            }
        )
    }

    // Clear All Data Confirmation
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.card,
            title = { Text("Clear All Data?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently erases all local transactions, budgets, recurring reminders, and custom accounts. Export a JSON backup first if needed.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expense)
                ) { Text("Clear Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = LocalSpendlyColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (actionLabel != null && onAction != null) {
                Text(
                    actionLabel,
                    color = colors.accentVibrant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onAction)
                )
            }
        }
        content()
    }
}
