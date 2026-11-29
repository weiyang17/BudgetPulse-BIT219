package com.example.myapplication

import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class WeiyangDataLogicTest {

    private fun localMillis(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun netBalanceCalculation_incomeMinusExpenses_returnsExactBalance() {
        // Arrange
        val timestamp = localMillis(2026, Calendar.NOVEMBER, 28)
        val transactions = listOf(
            TransactionEntity(
                id = 1,
                title = "Monthly Salary",
                amount = 3200.00,
                type = TransactionEntity.TYPE_INCOME,
                category = "Salary",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 2,
                title = "Freelance UI Project",
                amount = 450.50,
                type = TransactionEntity.TYPE_INCOME,
                category = "Freelance",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 3,
                title = "Apartment Rent",
                amount = 1100.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Bills & Utilities",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 4,
                title = "Weekly Groceries",
                amount = 285.25,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = timestamp,
            ),
            TransactionEntity(
                id = 5,
                title = "MRT Pass",
                amount = 64.75,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Transport",
                dateTimestamp = timestamp,
            ),
        )
        val expectedNetBalance = (3200.00 + 450.50) - (1100.00 + 285.25 + 64.75) // 2200.50

        // Act
        val actualNetBalance = BudgetViewModel.calculateNetBalance(transactions)

        // Assert
        assertEquals(expectedNetBalance, actualNetBalance, 0.001)
    }

    @Test
    fun monthlyBudgetProgress_calculatesUsagePercentageAndRemaining_accurately() {
        // Arrange
        val nowMillis = localMillis(2026, Calendar.NOVEMBER, 28)
        val monthlyBudgetLimit = 2000.00
        val transactions = listOf(
            TransactionEntity(
                id = 1,
                title = "Groceries",
                amount = 450.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Food & Dining",
                dateTimestamp = localMillis(2026, Calendar.NOVEMBER, 5),
            ),
            TransactionEntity(
                id = 2,
                title = "Electricity & Water",
                amount = 300.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Bills & Utilities",
                dateTimestamp = localMillis(2026, Calendar.NOVEMBER, 14),
            ),
            TransactionEntity(
                id = 3,
                title = "Previous Period Laptop Bag",
                amount = 500.00,
                type = TransactionEntity.TYPE_EXPENSE,
                category = "Shopping",
                dateTimestamp = localMillis(2025, Calendar.OCTOBER, 20),
            ),
            TransactionEntity(
                id = 4,
                title = "November Salary",
                amount = 3500.00,
                type = TransactionEntity.TYPE_INCOME,
                category = "Salary",
                dateTimestamp = localMillis(2026, Calendar.NOVEMBER, 1),
            ),
        )

        // Act
        val currentMonthExpenses = BudgetViewModel.computeCurrentMonthExpenses(
            transactions = transactions,
            nowMillis = nowMillis,
        )
        val budgetProgress = BudgetViewModel.calculateMonthlyBudgetProgress(
            monthlyExpenses = currentMonthExpenses,
            monthlyBudgetLimit = monthlyBudgetLimit,
        )

        // Assert
        assertEquals(750.00, currentMonthExpenses, 0.001)
        assertEquals(37.5, budgetProgress.usagePercentage, 0.001)
        assertEquals(1250.00, budgetProgress.remainingBudget, 0.001)
    }
}
