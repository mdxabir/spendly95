package com.spendly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.ui.theme.LocalSpendlyColors
import com.spendly.app.util.FinanceUtils

@Composable
fun PinLockScreen(
    expectedPinHash: String,
    onUnlocked: () -> Unit
) {
    val colors = LocalSpendlyColors.current
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun appendDigit(d: String) {
        if (enteredPin.length >= 4) return
        val next = enteredPin + d
        enteredPin = next
        errorText = null
        if (next.length == 4) {
            if (FinanceUtils.hashPin(next) == expectedPinHash || expectedPinHash.isBlank()) {
                onUnlocked()
            } else {
                errorText = "Incorrect PIN. Try again."
                enteredPin = ""
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(16.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.card)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = colors.accentVibrant, modifier = Modifier.size(30.dp))
            }
            Text("Spendly is Locked", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Enter your 4-digit PIN", color = colors.textSecondary, fontSize = 13.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 8.dp)) {
                (0..3).forEach { idx ->
                    val filled = idx < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) colors.accentVibrant else colors.card)
                            .border(1.dp, if (filled) colors.accentVibrant else colors.border, CircleShape)
                    )
                }
            }
            errorText?.let {
                Text(it, color = colors.expense, fontSize = 12.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.widthIn(max = 300.dp)) {
            listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL")
            ).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { key ->
                        if (key.isEmpty()) {
                            Spacer(Modifier.weight(1f).height(64.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.card)
                                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                                    .clickable {
                                        if (key == "DEL") {
                                            if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                        } else {
                                            appendDigit(key)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "DEL") {
                                    Icon(Icons.Rounded.Backspace, contentDescription = "Delete", tint = colors.textSecondary)
                                } else {
                                    Text(key, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
