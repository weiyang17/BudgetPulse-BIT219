package com.example.myapplication.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes for BudgetPulse.
 */
@Serializable
sealed interface BudgetPulseRoute {

    @Serializable
    data object Welcome : BudgetPulseRoute

    @Serializable
    data object Dashboard : BudgetPulseRoute

    @Serializable
    data object TransactionHistory : BudgetPulseRoute

    @Serializable
    data class AddEditTransaction(
        val transactionId: Int = -1,
    ) : BudgetPulseRoute

    @Serializable
    data object Analytics : BudgetPulseRoute

    @Serializable
    data object AiAdvisor : BudgetPulseRoute

    @Serializable
    data object Settings : BudgetPulseRoute
}

/**
 * Primary top-level destinations displayed in the adaptive NavigationBar / NavigationRail.
 */
enum class TopLevelDestination(
    val route: BudgetPulseRoute,
    val label: String,
    val contentDescription: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DASHBOARD(
        route = BudgetPulseRoute.Dashboard,
        label = "Dashboard",
        contentDescription = "Navigate to Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
    ),
    TRANSACTION_HISTORY(
        route = BudgetPulseRoute.TransactionHistory,
        label = "History",
        contentDescription = "Navigate to Transaction History",
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
    ),
    ANALYTICS(
        route = BudgetPulseRoute.Analytics,
        label = "Analytics",
        contentDescription = "Navigate to Analytics",
        selectedIcon = Icons.Filled.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
    ),
    AI_ADVISOR(
        route = BudgetPulseRoute.AiAdvisor,
        label = "AI Advisor",
        contentDescription = "Navigate to AI Financial Advisor",
        selectedIcon = Icons.Filled.SmartToy,
        unselectedIcon = Icons.Outlined.SmartToy,
    ),
    SETTINGS(
        route = BudgetPulseRoute.Settings,
        label = "Settings",
        contentDescription = "Navigate to Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
}
