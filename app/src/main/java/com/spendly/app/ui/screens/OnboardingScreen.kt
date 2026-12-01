package com.spendly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.spendly.app.data.preferences.ThemeMode
import com.spendly.app.ui.theme.LocalSpendlyColors

@Composable
fun OnboardingScreen(
    accounts: List<AccountEntity>,
    onComplete: (accountId: String?, openingBalance: Long, monthlyBudget: Long, themeMode: ThemeMode) -> Unit
) {
    val colors = LocalSpendlyColors.current
    var step by remember { mutableIntStateOf(1) }
    var openingBalanceText by remember { mutableStateOf("") }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var monthlyBudgetText by remember { mutableStateOf("20000") }
    var selectedTheme by remember { mutableStateOf(ThemeMode.DARK) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..3).forEach { s ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (s == step) 28.dp else 12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (s <= step) colors.accentVibrant else colors.border)
                    )
                }
            }
            TextButton(
                onClick = { onComplete(selectedAccountId, 0L, 0L, selectedTheme) }
            ) {
                Text("Skip", color = colors.textSecondary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (step) {
                1 -> {
                    Text("Welcome to Spendly", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Enter your starting balance and choose a primary wallet. Opening balances are stored separately from income to avoid double counting.",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                    OutlinedTextField(
                        value = openingBalanceText,
                        onValueChange = { openingBalanceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Initial Balance (৳ BDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Assign opening balance to:", color = colors.textSecondary, fontSize = 12.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.take(4).chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { acc ->
                                    val active = acc.id == selectedAccountId
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) colors.activePill else colors.card)
                                            .border(1.dp, if (active) colors.accentVibrant else colors.border, RoundedCornerShape(14.dp))
                                            .clickable { selectedAccountId = acc.id }
                                            .padding(14.dp)
                                    ) {
                                        Text(acc.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Text("Monthly Spending Budget", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Set a monthly limit in Bangladeshi Taka. Spendly alerts you at 80% usage and warns at 100%.",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                    OutlinedTextField(
                        value = monthlyBudgetText,
                        onValueChange = { monthlyBudgetText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Monthly Budget (৳ BDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                3 -> {
                    Text("Choose Your Theme", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Spendly defaults to a deep black-green dark mode, with full light and system support.",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                    listOf(
                        ThemeMode.DARK to "Dark Forest (Recommended)",
                        ThemeMode.LIGHT to "Clean Light",
                        ThemeMode.SYSTEM to "Follow System Theme"
                    ).forEach { (mode, label) ->
                        val active = selectedTheme == mode
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) colors.activePill else colors.card)
                                .border(1.dp, if (active) colors.accentVibrant else colors.border, RoundedCornerShape(16.dp))
                                .clickable { selectedTheme = mode }
                                .padding(16.dp)
                        ) {
                            Text(label, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Back", color = colors.textPrimary)
                }
            }
            Button(
                onClick = {
                    if (step < 3) {
                        step += 1
                    } else {
                        onComplete(
                            selectedAccountId,
                            openingBalanceText.toLongOrNull() ?: 0L,
                            monthlyBudgetText.toLongOrNull() ?: 0L,
                            selectedTheme
                        )
                    }
                },
                modifier = Modifier.weight(1.5f).height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentVibrant, contentColor = colors.background)
            ) {
                Text(if (step < 3) "Continue" else "Start Using Spendly", fontWeight = FontWeight.Bold)
            }
        }
    }
}
