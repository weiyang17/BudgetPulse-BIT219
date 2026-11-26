package com.example.myapplication.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import java.util.Locale

@Composable
fun AddEditTransactionScreen(
    transactionId: Int,
    viewModel: BudgetViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val existingTransaction by if (transactionId != -1) {
        viewModel.getTransactionById(transactionId).collectAsStateWithLifecycle(initialValue = null)
    } else {
        remember { mutableStateOf(null) }
    }

    AddEditTransactionContent(
        transactionId = transactionId,
        existingTransaction = existingTransaction,
        currencySymbol = userPreferences.currencySymbol,
        onSaveTransaction = { title, amount, isExpense, category, notes, timestamp ->
            val type = if (isExpense) {
                TransactionEntity.TYPE_EXPENSE
            } else {
                TransactionEntity.TYPE_INCOME
            }
            val current = existingTransaction
            if (transactionId != -1 && current != null) {
                viewModel.updateTransaction(
                    current.copy(
                        title = title,
                        amount = amount,
                        type = type,
                        category = category,
                        dateTimestamp = timestamp,
                        notes = notes,
                    ),
                )
            } else {
                viewModel.addTransaction(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    dateTimestamp = timestamp,
                    notes = notes,
                )
            }
            onNavigateBack()
        },
        onDeleteTransaction = { transaction ->
            viewModel.deleteTransaction(transaction)
            onNavigateBack()
        },
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionContent(
    transactionId: Int,
    existingTransaction: TransactionEntity?,
    currencySymbol: String,
    onSaveTransaction: (
        title: String,
        amount: Double,
        isExpense: Boolean,
        category: String,
        notes: String,
        dateTimestamp: Long,
    ) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditMode = transactionId != -1
    var hasLoadedExisting by rememberSaveable(transactionId) { mutableStateOf(false) }
    var title by rememberSaveable(transactionId) { mutableStateOf("") }
    var amount by rememberSaveable(transactionId) { mutableStateOf("") }
    var isExpense by rememberSaveable(transactionId) { mutableStateOf(true) }
    var selectedCategory by rememberSaveable(transactionId) {
        mutableStateOf(TransactionEntity.EXPENSE_CATEGORIES.first())
    }
    var customCategory by rememberSaveable(transactionId) { mutableStateOf("") }
    var notes by rememberSaveable(transactionId) { mutableStateOf("") }
    var dateTimestamp by rememberSaveable(transactionId) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(existingTransaction) {
        if (isEditMode && existingTransaction != null && !hasLoadedExisting) {
            title = existingTransaction.title
            amount = String.format(Locale.US, "%.2f", existingTransaction.amount)
            isExpense = !existingTransaction.isIncome
            val (parsedCategory, parsedCustom) = TransactionEntity.parseStoredCategory(
                storedCategory = existingTransaction.category,
                isIncome = existingTransaction.isIncome,
            )
            selectedCategory = parsedCategory
            customCategory = parsedCustom
            notes = existingTransaction.notes
            dateTimestamp = existingTransaction.dateTimestamp
            hasLoadedExisting = true
        }
    }

    if (showDeleteDialog && existingTransaction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Transaction") },
            text = {
                Text("Are you sure you want to delete \"${existingTransaction.title}\"?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteTransaction(existingTransaction)
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    val availableCategories = TransactionEntity.categoriesForType(isIncome = !isExpense)

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopAppBar(
            title = {
                Text(
                    text = if (isEditMode) {
                        "Edit Transaction"
                    } else {
                        "Add Transaction"
                    },
                )
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                    )
                }
            },
            actions = {
                if (isEditMode && existingTransaction != null) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete transaction",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )

        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilterChip(
                    selected = isExpense,
                    onClick = {
                        if (!isExpense) {
                            isExpense = true
                            if (selectedCategory !in TransactionEntity.EXPENSE_CATEGORIES) {
                                selectedCategory = TransactionEntity.EXPENSE_CATEGORIES.first()
                            }
                        }
                    },
                    label = { Text("Expense") },
                )
                FilterChip(
                    selected = !isExpense,
                    onClick = {
                        if (isExpense) {
                            isExpense = false
                            if (selectedCategory !in TransactionEntity.INCOME_CATEGORIES) {
                                selectedCategory = TransactionEntity.INCOME_CATEGORIES.first()
                            }
                        }
                    },
                    label = { Text("Income") },
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                label = { Text("Title") },
                placeholder = { Text("e.g., Coffee, Salary, Rent") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = "Transaction title icon",
                    )
                },
                isError = titleError != null,
                supportingText = titleError?.let { error -> { Text(error) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it
                    if (amountError != null) amountError = null
                },
                label = { Text("Amount ($currencySymbol)") },
                placeholder = { Text("0.00") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AttachMoney,
                        contentDescription = "Transaction amount icon",
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError != null,
                supportingText = amountError?.let { error -> { Text(error) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    availableCategories.forEach { categoryOption ->
                        FilterChip(
                            selected = selectedCategory == categoryOption,
                            onClick = {
                                selectedCategory = categoryOption
                                if (categoryOption != TransactionEntity.CATEGORY_OTHER) {
                                    customCategory = ""
                                }
                            },
                            label = { Text(categoryOption) },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = selectedCategory == TransactionEntity.CATEGORY_OTHER,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it },
                        label = { Text("Custom Category") },
                        placeholder = { Text("e.g., Scholarship") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = "Custom category icon",
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Add any extra details...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = "Transaction notes icon",
                    )
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val parsedAmount = amount.trim().toDoubleOrNull()
                        var isValid = true
                        if (trimmedTitle.isEmpty()) {
                            titleError = "Please enter a title"
                            isValid = false
                        }
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            amountError = "Enter a valid amount greater than 0"
                            isValid = false
                        }
                        if (isValid && parsedAmount != null) {
                            val formattedCategory = TransactionEntity.formatCategoryForStorage(
                                selectedCategory = selectedCategory,
                                customCategory = customCategory,
                            )
                            onSaveTransaction(
                                trimmedTitle,
                                parsedAmount,
                                isExpense,
                                formattedCategory,
                                notes.trim(),
                                dateTimestamp,
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = "Save transaction",
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(if (isEditMode) "Update" else "Save")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddTransactionPreview() {
    BudgetPulseTheme {
        AddEditTransactionContent(
            transactionId = -1,
            existingTransaction = null,
            currencySymbol = "RM",
            onSaveTransaction = { _, _, _, _, _, _ -> },
            onDeleteTransaction = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditTransactionOtherPreview() {
    BudgetPulseTheme {
        AddEditTransactionContent(
            transactionId = 1,
            existingTransaction = TransactionEntity(
                id = 1,
                title = "Merit Award",
                amount = 1500.0,
                type = TransactionEntity.TYPE_INCOME,
                category = "Other: Scholarship",
                dateTimestamp = 1732400000000L,
                notes = "Semester grant",
            ),
            currencySymbol = "RM",
            onSaveTransaction = { _, _, _, _, _, _ -> },
            onDeleteTransaction = {},
            onNavigateBack = {},
        )
    }
}
