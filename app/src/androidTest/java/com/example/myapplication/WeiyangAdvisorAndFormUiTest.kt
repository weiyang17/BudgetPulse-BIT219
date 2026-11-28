package com.example.myapplication

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.ui.screens.AddEditTransactionContent
import com.example.myapplication.ui.screens.AiAdvisorContent
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.viewmodel.AdvisorNetworkState
import com.example.myapplication.ui.viewmodel.ChatMessage
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeiyangAdvisorAndFormUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun addTransactionForm_blankInput_displaysValidationError() {
        // Arrange
        var wasSaveInvoked = false
        composeTestRule.setContent {
            BudgetPulseTheme {
                AddEditTransactionContent(
                    transactionId = -1,
                    existingTransaction = null,
                    currencySymbol = "RM",
                    onSaveTransaction = { _, _, _, _, _, _ -> wasSaveInvoked = true },
                    onDeleteTransaction = {},
                    onNavigateBack = {},
                )
            }
        }

        // Act
        composeTestRule
            .onNodeWithText("Save")
            .performScrollTo()
            .performClick()

        // Assert
        composeTestRule
            .onNodeWithText("Please enter a title")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText("Enter a valid amount greater than 0")
            .performScrollTo()
            .assertIsDisplayed()
        assertFalse(wasSaveInvoked)
    }

    @Test
    fun aiAdvisorScreen_rendersHeaderAndTogglesSnapshotChip() {
        // Arrange
        composeTestRule.setContent {
            BudgetPulseTheme {
                AiAdvisorContent(
                    chatMessages = listOf(
                        ChatMessage(
                            id = "welcome_test",
                            text = "Hi! I'm your BudgetPulse AI Financial Advisor.",
                            isFromUser = false,
                        ),
                    ),
                    advisorNetworkState = AdvisorNetworkState.Idle,
                    currentGeminiApiKey = "",
                    windowWidthSizeClass = WindowWidthSizeClass.Compact,
                    onSendQuery = { _, _ -> },
                    onRetryLastQuery = {},
                    onSaveGeminiApiKey = {},
                )
            }
        }

        // Act
        composeTestRule
            .onNodeWithText("AI Financial Advisor")
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText("Attach Financial Snapshot: ON")
            .assertIsDisplayed()
            .performClick()

        // Assert
        composeTestRule
            .onNodeWithText("Attach Financial Snapshot: OFF")
            .assertIsDisplayed()
    }
}
