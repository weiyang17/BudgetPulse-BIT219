package com.example.myapplication

import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.util.CsvExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class MelvinAnalyticsAndExportTest {

    private val utcZone: ZoneId = ZoneId.of("UTC")

    private fun utcMillis(hour: Int = 10, minute: Int = 0): Long {
        return LocalDateTime.of(2026, 11, 28, hour, minute)
            .atZone(utcZone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun categoryExpenseBreakdown_calculatesExactCategoryTotalsAndPercentages() {
        // Arrange
        val timestamp = utcMillis(hour = 12, minute = 0)
        val transactions = listOf(
            TransactionEntity(
                id = 1,
                title = "Supermarket Groceries",
                amount = 150.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 2,
                title = "Dinner with Friends",
                amount = 100.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 3,
                title = "Monthly Transit Pass",
                amount = 150.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Transport",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 4,
                title = "Apartment Electricity Bill",
                amount = 400.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Bills & Utilities",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 5,
                title = "Fiber Internet Bill",
                amount = 200.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Bills & Utilities",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 6,
                title = "Monthly Salary",
                amount = 3500.00,
                type = TransactionEntity.TYPE_INCOME,
                category = "Salary",
                dateTimestamp = timestamp,
            ),
        )

        // Act
        val breakdowns = BudgetViewModel.computeCategoryBreakdowns(
            transactions = transactions,
            type = TransactionEntity.TYPE_EXPENSE,
        )
        val breakdownByCategory = breakdowns.associateBy { it.category }

        // Assert
        assertEquals(3, breakdowns.size)

        val billsBreakdown = breakdownByCategory["Bills & Utilities"]
        val foodBreakdown = breakdownByCategory["Food & Dining"]
        val transportBreakdown = breakdownByCategory["Transport"]

        assertNotNull(billsBreakdown)
        assertNotNull(foodBreakdown)
        assertNotNull(transportBreakdown)

        assertEquals(600.00, billsBreakdown!!.amount, 0.001)
        assertEquals(60.0f, billsBreakdown.ratio * 100f, 0.01f)

        assertEquals(250.00, foodBreakdown!!.amount, 0.001)
        assertEquals(25.0f, foodBreakdown.ratio * 100f, 0.01f)

        assertEquals(150.00, transportBreakdown!!.amount, 0.001)
        assertEquals(15.0f, transportBreakdown.ratio * 100f, 0.01f)

        assertEquals(1000.00, breakdowns.sumOf { it.amount }, 0.001)
        assertEquals(100.0f, breakdowns.sumOf { (it.ratio * 100f).toDouble() }.toFloat(), 0.01f)
    }

    @Test
    fun csvExportFormatter_formatsTransactionsIntoValidCsvRows() {
        // Arrange
        val transactions = listOf(
            TransactionEntity(
                id = 10,
                title = "Nasi Lemak, \"Special\" Set",
                amount = 14.50,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = utcMillis(hour = 8, minute = 30),
                notes = "Breakfast, extra \"sambal\"",
            ),
            TransactionEntity(
                id = 11,
                title = "Grab Ride",
                amount = 22.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Transport",
                dateTimestamp = utcMillis(hour = 18, minute = 15),
                notes = "Campus to station",
            ),
        )

        // Act
        val csvOutput = CsvExportHelper.formatTransactionsToCsv(
            transactions = transactions,
            zoneId = utcZone,
        )
        val rows = csvOutput.trimEnd('\r', '\n').split("\r\n")

        // Assert
        assertEquals(3, rows.size)
        assertEquals("ID,Date,Title,Type,Category,Amount,Notes", rows[0])
        assertEquals(
            "10,2026-11-28 08:30,\"Nasi Lemak, \"\"Special\"\" Set\",EXPENSE,Food & Dining,14.50,\"Breakfast, extra \"\"sambal\"\"\"",
            rows[1],
        )
        assertEquals(
            "11,2026-11-28 18:15,Grab Ride,EXPENSE,Transport,22.00,Campus to station",
            rows[2],
        )
    }
}
