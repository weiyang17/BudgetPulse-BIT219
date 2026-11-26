package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import java.util.Locale

@Composable
fun MonthlyBudgetLimitDialog(
    currentLimit: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var budgetLimitInput by rememberSaveable(currentLimit) {
        mutableStateOf(String.format(Locale.US, "%.2f", currentLimit))
    }
    var budgetLimitError by rememberSaveable(currentLimit) {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Monthly Budget Limit") },
        text = {
            OutlinedTextField(
                value = budgetLimitInput,
                onValueChange = { updated ->
                    budgetLimitInput = updated
                    if (budgetLimitError != null) {
                        budgetLimitError = null
                    }
                },
                label = { Text("Limit ($currencySymbol)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = budgetLimitError != null,
                supportingText = budgetLimitError?.let { error -> { Text(error) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = budgetLimitInput.trim().toDoubleOrNull()
                    if (parsed == null || !parsed.isFinite() || parsed <= 0.0) {
                        budgetLimitError = "Enter an amount greater than 0"
                    } else {
                        onConfirm(parsed)
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
