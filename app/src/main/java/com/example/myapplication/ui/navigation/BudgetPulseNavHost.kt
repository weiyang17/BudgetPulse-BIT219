package com.example.myapplication.ui.navigation

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.myapplication.navigateToTopLevelDestination
import com.example.myapplication.ui.screens.AddEditTransactionScreen
import com.example.myapplication.ui.screens.AiAdvisorScreen
import com.example.myapplication.ui.screens.AnalyticsScreen
import com.example.myapplication.ui.screens.DashboardScreen
import com.example.myapplication.ui.screens.SettingsScreen
import com.example.myapplication.ui.screens.TransactionHistoryScreen
import com.example.myapplication.ui.screens.WelcomeScreen
import com.example.myapplication.ui.viewmodel.BudgetViewModel

@Composable
fun BudgetPulseNavHost(
    navController: NavHostController,
    windowWidthSizeClass: WindowWidthSizeClass,
    viewModel: BudgetViewModel,
    hasCompletedOnboarding: Boolean,
    modifier: Modifier = Modifier,
) {
    val startDestination = remember {
        if (hasCompletedOnboarding) {
            BudgetPulseRoute.Dashboard
        } else {
            BudgetPulseRoute.Welcome
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable<BudgetPulseRoute.Welcome> {
            val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
            WelcomeScreen(
                isDarkTheme = userPreferences.isDarkTheme,
                initialUserName = userPreferences.userName,
                onToggleDarkTheme = {
                    viewModel.setDarkTheme(!userPreferences.isDarkTheme)
                },
                onGetStarted = { enteredName ->
                    viewModel.updateUserName(enteredName)
                    viewModel.setHasCompletedOnboarding(true)
                    navController.graph.setStartDestination(BudgetPulseRoute.Dashboard)
                    navController.navigate(BudgetPulseRoute.Dashboard) {
                        popUpTo<BudgetPulseRoute.Welcome> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable<BudgetPulseRoute.Dashboard> {
            DashboardScreen(
                viewModel = viewModel,
                windowWidthSizeClass = windowWidthSizeClass,
                onAddTransaction = {
                    navController.navigate(BudgetPulseRoute.AddEditTransaction())
                },
                onEditTransaction = { transactionId ->
                    navController.navigate(
                        BudgetPulseRoute.AddEditTransaction(transactionId = transactionId),
                    )
                },
                onViewAllTransactions = {
                    navigateToTopLevelDestination(
                        navController = navController,
                        route = BudgetPulseRoute.TransactionHistory,
                    )
                },
                onAskAiAdvisor = { promptTopic ->
                    viewModel.sendFinancialQuery(
                        userPrompt = promptTopic,
                        includeUserFinancialData = true,
                    )
                    navigateToTopLevelDestination(
                        navController = navController,
                        route = BudgetPulseRoute.AiAdvisor,
                    )
                },
            )
        }

        composable<BudgetPulseRoute.TransactionHistory> {
            TransactionHistoryScreen(
                viewModel = viewModel,
                onBackToDashboard = {
                    navigateToTopLevelDestination(
                        navController = navController,
                        route = BudgetPulseRoute.Dashboard,
                    )
                },
                onAddTransaction = {
                    navController.navigate(BudgetPulseRoute.AddEditTransaction())
                },
                onEditTransaction = { transactionId ->
                    navController.navigate(
                        BudgetPulseRoute.AddEditTransaction(transactionId = transactionId),
                    )
                },
            )
        }

        composable<BudgetPulseRoute.AddEditTransaction> { backStackEntry ->
            val route = backStackEntry.toRoute<BudgetPulseRoute.AddEditTransaction>()
            AddEditTransactionScreen(
                transactionId = route.transactionId,
                viewModel = viewModel,
                onNavigateBack = { navController.navigateUp() },
            )
        }

        composable<BudgetPulseRoute.Analytics> {
            AnalyticsScreen(
                viewModel = viewModel,
                windowWidthSizeClass = windowWidthSizeClass,
            )
        }

        composable<BudgetPulseRoute.AiAdvisor> {
            AiAdvisorScreen(
                viewModel = viewModel,
                windowWidthSizeClass = windowWidthSizeClass,
            )
        }

        composable<BudgetPulseRoute.Settings> {
            SettingsScreen(
                viewModel = viewModel,
                windowWidthSizeClass = windowWidthSizeClass,
                onOpenWelcome = {
                    navController.navigate(BudgetPulseRoute.Welcome) {
                        popUpTo<BudgetPulseRoute.Dashboard> { inclusive = true }
                    }
                },
            )
        }
    }
}
