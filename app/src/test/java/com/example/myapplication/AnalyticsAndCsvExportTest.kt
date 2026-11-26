package com.example.myapplication

import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.viewmodel.AnalyticsPeriod
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.util.CsvExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class AnalyticsAndCsvExportTest {

    private val utcZone: ZoneId = ZoneId.of("UTC")

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 30): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(utcZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun filterTransactionsByPeriod_filtersDailyMonthlyYearlyAccurately() {
        val sample = listOf(
            TransactionEntity(1, "Lunch", 15.0, TransactionEntity.TYPE_EXPENSE, "Food & Dining", millis(2026, 11, 26, 12, 0)),
            TransactionEntity(2, "Bus", 5.0, TransactionEntity.TYPE_EXPENSE, "Transport", millis(2026, 11, 10, 8, 15)),
            TransactionEntity(3, "Salary", 3000.0, TransactionEntity.TYPE_INCOME, "Salary", millis(2026, 5, 1, 9, 0)),
            TransactionEntity(4, "Old Rent", 900.0, TransactionEntity.TYPE_EXPENSE, "Bills & Utilities", millis(2025, 11, 26, 9, 0)),
        )
        val anchor = millis(2026, 11, 26, 15, 0)

        val daily = BudgetViewModel.filterTransactionsByPeriod(sample, AnalyticsPeriod.DAILY, anchor, utcZone)
        val monthly = BudgetViewModel.filterTransactionsByPeriod(sample, AnalyticsPeriod.MONTHLY, anchor, utcZone)
        val yearly = BudgetViewModel.filterTransactionsByPeriod(sample, AnalyticsPeriod.YEARLY, anchor, utcZone)

        assertEquals(listOf(1), daily.map { it.id })
        assertEquals(listOf(1, 2), monthly.map { it.id })
        assertEquals(listOf(1, 2, 3), yearly.map { it.id })
    }

    @Test
    fun computeCategoryBreakdowns_preservesFixedAndCustomOtherLabels() {
        val sample = listOf(
            TransactionEntity(1, "Vet", 120.0, TransactionEntity.TYPE_EXPENSE, "Other: Pet Care", millis(2026, 11, 26)),
            TransactionEntity(2, "Dog Food", 80.0, TransactionEntity.TYPE_EXPENSE, "Other: Pet Care", millis(2026, 11, 26)),
            TransactionEntity(3, "Groceries", 200.0, TransactionEntity.TYPE_EXPENSE, "Food & Dining", millis(2026, 11, 26)),
            TransactionEntity(4, "Cashback", 50.0, TransactionEntity.TYPE_INCOME, "Other: Cashback", millis(2026, 11, 26)),
        )

        val expenseBreakdowns = BudgetViewModel.computeCategoryBreakdowns(sample, TransactionEntity.TYPE_EXPENSE)
        val incomeBreakdowns = BudgetViewModel.computeCategoryBreakdowns(sample, TransactionEntity.TYPE_INCOME)

        assertEquals(2, expenseBreakdowns.size)
        assertTrue(expenseBreakdowns.any { it.category == "Other: Pet Care" && it.amount == 200.0 && it.ratio == 0.5f })
        assertTrue(expenseBreakdowns.any { it.category == "Food & Dining" && it.amount == 200.0 && it.ratio == 0.5f })

        assertEquals(1, incomeBreakdowns.size)
        assertEquals("Other: Cashback", incomeBreakdowns.first().category)
        assertEquals(50.0, incomeBreakdowns.first().amount, 0.001)
    }

    @Test
    fun formatTransactionsToCsv_formatsHeadersDatesAndEscapesCommasAndQuotes() {
        val sample = listOf(
            TransactionEntity(
                id = 7,
                title = "Cafe, \"Special\" Roast",
                amount = 18.5,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = millis(2026, 11, 26, 14, 5),
                notes = "With friends, great \"coffee\"",
            ),
        )

        val csv = CsvExportHelper.formatTransactionsToCsv(sample, utcZone)
        val lines = csv.trimEnd('\r', '\n').split("\r\n")

        assertEquals(2, lines.size)
        assertEquals("ID,Date,Title,Type,Category,Amount,Notes", lines[0])
        assertEquals(
            "7,2026-11-26 14:05,\"Cafe, \"\"Special\"\" Roast\",EXPENSE,Food & Dining,18.50,\"With friends, great \"\"coffee\"\"\"",
            lines[1],
        )
    }

    @Test
    fun buildDefaultFileName_generatesExpectedNames() {
        val anchor = millis(2026, 11, 26)
        assertEquals("BudgetPulse_Report_2026-11-26.csv", CsvExportHelper.buildDefaultFileName(AnalyticsPeriod.DAILY, anchor, utcZone))
        assertEquals("BudgetPulse_Report_2026-11.csv", CsvExportHelper.buildDefaultFileName(AnalyticsPeriod.MONTHLY, anchor, utcZone))
        assertEquals("BudgetPulse_Report_2026.csv", CsvExportHelper.buildDefaultFileName(AnalyticsPeriod.YEARLY, anchor, utcZone))
        assertEquals("BudgetPulse_Report_2026.csv", CsvExportHelper.buildDefaultFileName(null, anchor, utcZone))
    }
}
