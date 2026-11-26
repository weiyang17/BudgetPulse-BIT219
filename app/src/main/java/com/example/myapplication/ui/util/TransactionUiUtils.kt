package com.example.myapplication.ui.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.viewmodel.AnalyticsPeriod
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatCurrency(
    amount: Double,
    currencySymbol: String,
    showSign: Boolean = false,
    isIncome: Boolean = true,
): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val formattedNumber = formatter.format(abs(amount))
    val sign = when {
        showSign -> if (isIncome) "+" else "-"
        amount < 0 -> "-"
        else -> ""
    }
    return "$sign$currencySymbol $formattedNumber"
}

fun formatTransactionDate(timestamp: Long): String {
    val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return formatter.format(Date(timestamp))
}

fun formatAnalyticsPeriodLabel(
    period: AnalyticsPeriod,
    dateMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val localDate = Instant.ofEpochMilli(dateMillis).atZone(zoneId).toLocalDate()
    val pattern = when (period) {
        AnalyticsPeriod.DAILY -> "EEE, MMM dd, yyyy"
        AnalyticsPeriod.MONTHLY -> "MMMM yyyy"
        AnalyticsPeriod.YEARLY -> "yyyy"
    }
    return localDate.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

fun isCurrentAnalyticsPeriod(
    period: AnalyticsPeriod,
    dateMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
): Boolean {
    val selectedDate = Instant.ofEpochMilli(dateMillis).atZone(zoneId).toLocalDate()
    val today = LocalDate.now(zoneId)
    return when (period) {
        AnalyticsPeriod.DAILY -> selectedDate == today
        AnalyticsPeriod.MONTHLY -> selectedDate.year == today.year && selectedDate.month == today.month
        AnalyticsPeriod.YEARLY -> selectedDate.year == today.year
    }
}

fun categoryIconAndDescription(
    category: String,
    isIncome: Boolean,
): Pair<ImageVector, String> {
    val normalized = category.trim().lowercase(Locale.getDefault())
    if (normalized == "other" || normalized.startsWith(TransactionEntity.CATEGORY_OTHER_PREFIX.lowercase(Locale.getDefault()))) {
        return Icons.Filled.Category to "Other category icon"
    }
    if (isIncome) {
        return when (normalized) {
            "salary", "paycheck" -> Icons.Filled.Payments to "Salary income icon"
            "allowance" -> Icons.Filled.AccountBalanceWallet to "Allowance income icon"
            "freelance", "work", "business" -> Icons.Filled.Work to "Freelance income icon"
            "investment" -> Icons.AutoMirrored.Filled.TrendingUp to "Investment income icon"
            else -> Icons.Filled.AttachMoney to "Income transaction icon"
        }
    }
    return when (normalized) {
        "food", "food & dining", "groceries", "dining" ->
            Icons.Filled.Fastfood to "Food and dining expense icon"
        "transport", "travel", "commute" ->
            Icons.Filled.DirectionsBus to "Transport expense icon"
        "housing", "rent", "home" ->
            Icons.Filled.Home to "Housing expense icon"
        "bills", "utilities", "bills & utilities" ->
            Icons.Filled.Receipt to "Bills and utilities expense icon"
        "shopping" ->
            Icons.Filled.ShoppingBag to "Shopping expense icon"
        "entertainment" ->
            Icons.Filled.Movie to "Entertainment expense icon"
        "education" ->
            Icons.Filled.School to "Education expense icon"
        "health", "medical" ->
            Icons.Filled.LocalHospital to "Health expense icon"
        else ->
            Icons.Filled.Receipt to "Expense transaction icon"
    }
}
