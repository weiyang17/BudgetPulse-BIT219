package com.example.myapplication

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.data.local.TransactionEntity
import com.example.myapplication.data.local.UserPreferences
import com.example.myapplication.data.local.UserPreferencesRepository
import com.example.myapplication.data.repository.AiAdvisorRepository
import com.example.myapplication.data.repository.FinancialSnapshot
import com.example.myapplication.data.repository.TransactionRepository
import com.example.myapplication.ui.screens.SettingsContent
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MelvinNavigationAndSettingsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Test
    fun bottomNavigation_tappingAnalyticsAndSettings_switchesDisplayedScreen() {
        // Arrange
        val fakeTransactionRepository = InMemoryTransactionRepository()
        val fakePreferencesDataStore = InMemoryPreferencesDataStore(
            initialPreferences = preferencesOf(
                booleanPreferencesKey("has_completed_onboarding") to true,
            ),
        )
        val testViewModel = BudgetViewModel(
            transactionRepository = fakeTransactionRepository,
            userPreferencesRepository = UserPreferencesRepository(fakePreferencesDataStore),
            aiAdvisorRepository = StubAiAdvisorRepository(),
        )
        runBlocking {
            testViewModel.isPreferencesLoaded.first { it }
            testViewModel.userPreferences.first { it.hasCompletedOnboarding }
        }
        val compactWindowSizeClass = WindowSizeClass.calculateFromSize(
            DpSize(width = 411.dp, height = 891.dp),
        )

        composeTestRule.setContent {
            BudgetPulseApp(
                windowSizeClass = compactWindowSizeClass,
                budgetViewModel = testViewModel,
            )
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule
                .onAllNodes(hasText("Analytics") and hasClickAction())
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        // Act: Tap the Analytics bottom navigation tab
        composeTestRule
            .onNode(hasText("Analytics") and hasClickAction())
            .performClick()

        // Assert: Analytics screen header is displayed
        composeTestRule
            .onNode(hasText("Analytics") and hasNoClickAction())
            .assertIsDisplayed()

        // Act: Tap the Settings bottom navigation tab
        composeTestRule
            .onNode(hasText("Settings") and hasClickAction())
            .performClick()

        // Assert: Settings screen header is displayed
        composeTestRule
            .onNode(hasText("Settings") and hasNoClickAction())
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText("Profile, appearance, budget preferences & reports")
            .assertIsDisplayed()
    }

    @Test
    fun settingsScreen_togglingDarkThemeSwitch_updatesCheckedState() {
        // Arrange
        composeTestRule.setContent {
            var isDarkTheme by remember { mutableStateOf(false) }

            BudgetPulseTheme(darkTheme = isDarkTheme) {
                SettingsContent(
                    userPreferences = UserPreferences(isDarkTheme = isDarkTheme),
                    transactionCount = 0,
                    windowWidthSizeClass = WindowWidthSizeClass.Compact,
                    onUserNameChange = {},
                    onDarkThemeChange = { enabled -> isDarkTheme = enabled },
                    onDynamicColorChange = {},
                    onCurrencySymbolChange = {},
                    onMonthlyBudgetLimitChange = {},
                    onExportCsv = {},
                    onOpenWelcome = {},
                )
            }
        }

        val darkThemeSwitch = composeTestRule.onNode(
            isToggleable() and hasContentDescription("Toggle Dark Theme"),
        )
        darkThemeSwitch.assertIsDisplayed()
        darkThemeSwitch.assertIsOff()

        // Act: Toggle Dark Theme ON
        darkThemeSwitch.performClick()

        // Assert: Switch checked state is ON
        darkThemeSwitch.assertIsOn()

        // Act: Toggle Dark Theme back OFF
        darkThemeSwitch.performClick()

        // Assert: Switch checked state is OFF
        darkThemeSwitch.assertIsOff()
    }
}

private class InMemoryTransactionRepository : TransactionRepository {
    private val transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())

    override fun getAllTransactions(): Flow<List<TransactionEntity>> = transactions

    override fun getTransactionById(id: Int): Flow<TransactionEntity?> =
        transactions.map { list -> list.find { it.id == id } }

    override suspend fun insertTransaction(transaction: TransactionEntity) {
        transactions.value = transactions.value + transaction
    }

    override suspend fun updateTransaction(transaction: TransactionEntity) {
        transactions.value = transactions.value.map {
            if (it.id == transaction.id) transaction else it
        }
    }

    override suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactions.value = transactions.value.filterNot { it.id == transaction.id }
    }
}

private class InMemoryPreferencesDataStore(
    initialPreferences: Preferences,
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initialPreferences)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences,
    ): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

private class StubAiAdvisorRepository : AiAdvisorRepository {
    override suspend fun getFinancialAdvice(
        userPrompt: String,
        financialContext: String?,
        apiKey: String,
        financialSnapshot: FinancialSnapshot?,
    ): String = "Stub financial advice"
}
