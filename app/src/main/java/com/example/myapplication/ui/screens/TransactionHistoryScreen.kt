package com.example.myapplication.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.theme.LocalBudgetPulseColors
import com.example.myapplication.ui.util.categoryIconAndDescription
import com.example.myapplication.ui.util.formatCurrency
import com.example.myapplication.ui.util.formatTransactionDate
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class TransactionFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expense"),
}

@Composable
fun TransactionHistoryScreen(
    viewModel: BudgetViewModel,
    onBackToDashboard: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    TransactionHistoryContent(
        transactions = transactions,
        currencySymbol = userPreferences.currencySymbol,
        onBackToDashboard = onBackToDashboard,
        onAddTransaction = onAddTransaction,
        onEditTransaction = onEditTransaction,
        onDeleteTransaction = { viewModel.deleteTransaction(it) },
        modifier = modifier,
    )
}

@Composable
fun TransactionHistoryContent(
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    onBackToDashboard: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Int) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilters by rememberSaveable { mutableStateOf(true) }
    var selectedFilterName by rememberSaveable { mutableStateOf(TransactionFilter.ALL.name) }
    val selectedFilter = TransactionFilter.valueOf(selectedFilterName)
    var isAllMonths by rememberSaveable { mutableStateOf(true) }
    val initialCalendar = remember { Calendar.getInstance() }
    var selectedYear by rememberSaveable { mutableIntStateOf(initialCalendar.get(Calendar.YEAR)) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(initialCalendar.get(Calendar.MONTH)) }
    var transactionPendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }

    val selectedMonthLabel = remember(selectedYear, selectedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    val shiftSelectedMonth: (Int) -> Unit = { delta ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        selectedYear = cal.get(Calendar.YEAR)
        selectedMonth = cal.get(Calendar.MONTH)
        isAllMonths = false
    }

    val filteredItems = remember(transactions, selectedFilter, isAllMonths, selectedYear, selectedMonth) {
        val itemCalendar = Calendar.getInstance()
        transactions.filter { item ->
            val matchesType = when (selectedFilter) {
                TransactionFilter.ALL -> true
                TransactionFilter.INCOME -> item.isIncome
                TransactionFilter.EXPENSE -> !item.isIncome
            }
            val matchesMonth = if (isAllMonths) {
                true
            } else {
                itemCalendar.timeInMillis = item.dateTimestamp
                itemCalendar.get(Calendar.YEAR) == selectedYear &&
                    itemCalendar.get(Calendar.MONTH) == selectedMonth
            }
            matchesType && matchesMonth
        }
    }

    val semanticColors = LocalBudgetPulseColors.current

    transactionPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { transactionPendingDelete = null },
            title = { Text("Delete Transaction") },
            text = {
                Text("Are you sure you want to delete \"${pending.title}\"? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(pending)
                        transactionPendingDelete = null
                    },
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionPendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(onClick = onBackToDashboard) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Dashboard",
                    )
                }
                Column {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${filteredItems.size} ${if (filteredItems.size == 1) "record" else "records"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row {
                IconButton(onClick = { showFilters = !showFilters }) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = if (showFilters) {
                            "Hide transaction filters"
                        } else {
                            "Show transaction filters"
                        },
                    )
                }
                IconButton(onClick = onAddTransaction) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add new transaction",
                    )
                }
            }
        }

        AnimatedVisibility(visible = showFilters) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = filter == selectedFilter,
                            onClick = { selectedFilterName = filter.name },
                            label = { Text(filter.label) },
                        )
                    }
                }

                MonthFilterBar(
                    isAllMonths = isAllMonths,
                    selectedMonthLabel = selectedMonthLabel,
                    onToggleAllMonths = { isAllMonths = !isAllMonths },
                    onSelectCurrentMonthFilter = { isAllMonths = false },
                    onPreviousMonth = { shiftSelectedMonth(-1) },
                    onNextMonth = { shiftSelectedMonth(1) },
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = "Empty transaction history icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = when {
                        transactions.isEmpty() -> "No transactions recorded yet"
                        !isAllMonths && selectedFilter == TransactionFilter.ALL ->
                            "No transactions found in $selectedMonthLabel"
                        !isAllMonths ->
                            "No ${selectedFilter.label.lowercase()} transactions in $selectedMonthLabel"
                        else ->
                            "No ${selectedFilter.label.lowercase()} transactions found"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "Tap the + button to record a new income or expense.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val (icon, iconDescription) = categoryIconAndDescription(
                        category = item.category,
                        isIncome = item.isIncome,
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditTransaction(item.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = iconDescription,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${item.category} • ${formatTransactionDate(item.dateTimestamp)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (item.notes.isNotBlank()) {
                                        Text(
                                            text = item.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatCurrency(
                                        amount = item.amount,
                                        currencySymbol = currencySymbol,
                                        showSign = true,
                                        isIncome = item.isIncome,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (item.isIncome) {
                                        semanticColors.income
                                    } else {
                                        semanticColors.expense
                                    },
                                )
                                IconButton(onClick = { transactionPendingDelete = item }) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${item.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthFilterBar(
    isAllMonths: Boolean,
    selectedMonthLabel: String,
    onToggleAllMonths: () -> Unit,
    onSelectCurrentMonthFilter: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = isAllMonths,
            onClick = onToggleAllMonths,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = if (isAllMonths) {
                        "Showing all months"
                    } else {
                        "Filter by all months"
                    },
                    modifier = Modifier.size(16.dp),
                )
            },
            label = {
                Text(
                    text = "All Months",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
        )

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = if (!isAllMonths) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            },
            contentColor = if (!isAllMonths) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectCurrentMonthFilter)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                    )
                }

                Text(
                    text = selectedMonthLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (!isAllMonths) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TransactionHistoryScreenPreview() {
    BudgetPulseTheme {
        TransactionHistoryContent(
            transactions = listOf(
                TransactionEntity(
                    id = 1,
                    title = "Monthly Salary",
                    amount = 3200.0,
                    type = TransactionEntity.TYPE_INCOME,
                    category = "Salary",
                    dateTimestamp = 1732500000000L,
                ),
                TransactionEntity(
                    id = 2,
                    title = "Groceries & Market",
                    amount = 84.50,
                    type = TransactionEntity.TYPE_EXPENSE,
                    category = "Food",
                    dateTimestamp = 1732400000000L,
                    notes = "Weekly produce",
                ),
            ),
            currencySymbol = "RM",
            onBackToDashboard = {},
            onAddTransaction = {},
            onEditTransaction = {},
            onDeleteTransaction = {},
        )
    }
}
