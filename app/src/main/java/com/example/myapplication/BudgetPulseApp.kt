package com.example.myapplication

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.navigation.BudgetPulseNavHost
import com.example.myapplication.ui.navigation.BudgetPulseRoute
import com.example.myapplication.ui.navigation.TopLevelDestination
import com.example.myapplication.ui.theme.BudgetPulseTheme
import com.example.myapplication.ui.viewmodel.BudgetViewModel
import com.example.myapplication.ui.viewmodel.BudgetViewModelFactory

@Composable
fun BudgetPulseApp(
    windowSizeClass: WindowSizeClass,
    modifier: Modifier = Modifier,
    budgetViewModel: BudgetViewModel = viewModel(
        factory = BudgetViewModelFactory(
            transactionRepository = (LocalContext.current.applicationContext as BudgetPulseApplication)
                .container.transactionRepository,
            userPreferencesRepository = (LocalContext.current.applicationContext as BudgetPulseApplication)
                .container.userPreferencesRepository,
            aiAdvisorRepository = (LocalContext.current.applicationContext as BudgetPulseApplication)
                .container.aiAdvisorRepository,
        ),
    ),
) {
    val userPreferences by budgetViewModel.userPreferences.collectAsStateWithLifecycle()
    val isPreferencesLoaded by budgetViewModel.isPreferencesLoaded.collectAsStateWithLifecycle()

    BudgetPulseTheme(
        darkTheme = userPreferences.isDarkTheme,
        dynamicColor = userPreferences.useDynamicColor,
    ) {
        if (!isPreferencesLoaded) {
            Surface(
                modifier = modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {}
            return@BudgetPulseTheme
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        val isTopLevelScreen = TopLevelDestination.entries.any { destination ->
            currentDestination.isRouteSelected(destination.route)
        }
        val showAddFab = currentDestination.isRouteSelected(BudgetPulseRoute.Dashboard) ||
            currentDestination.isRouteSelected(BudgetPulseRoute.TransactionHistory)

        val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
        val showNavigationRail = useNavigationRail && isTopLevelScreen
        val showNavigationBar = !useNavigationRail && isTopLevelScreen

        val onSelectTopLevelDestination: (TopLevelDestination) -> Unit = { destination ->
            navigateToTopLevelDestination(navController, destination.route)
        }

        val onNavigateToAddTransaction: () -> Unit = {
            navController.navigate(BudgetPulseRoute.AddEditTransaction())
        }

        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = showNavigationRail) {
                    BudgetPulseNavigationRail(
                        currentDestination = currentDestination,
                        onSelectDestination = onSelectTopLevelDestination,
                        onAddTransaction = onNavigateToAddTransaction,
                    )
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    modifier = Modifier.weight(1f),
                    bottomBar = {
                        if (showNavigationBar) {
                            BudgetPulseNavigationBar(
                                currentDestination = currentDestination,
                                onSelectDestination = onSelectTopLevelDestination,
                            )
                        }
                    },
                    floatingActionButton = {
                        if (!useNavigationRail && showAddFab) {
                            FloatingActionButton(
                                onClick = onNavigateToAddTransaction,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add new transaction",
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    BudgetPulseNavHost(
                        navController = navController,
                        windowWidthSizeClass = windowSizeClass.widthSizeClass,
                        viewModel = budgetViewModel,
                        hasCompletedOnboarding = userPreferences.hasCompletedOnboarding,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetPulseNavigationBar(
    currentDestination: NavDestination?,
    onSelectDestination: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any {
                it.hasRoute(destination.route::class)
            } == true
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = destination.contentDescription,
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun BudgetPulseNavigationRail(
    currentDestination: NavDestination?,
    onSelectDestination: (TopLevelDestination) -> Unit,
    onAddTransaction: () -> Unit,
) {
    NavigationRail(
        header = {
            FloatingActionButton(
                onClick = onAddTransaction,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add new transaction",
                )
            }
        },
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination?.hierarchy?.any {
                it.hasRoute(destination.route::class)
            } == true
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = destination.contentDescription,
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

fun navigateToTopLevelDestination(
    navController: NavHostController,
    route: BudgetPulseRoute,
) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavDestination?.isRouteSelected(route: BudgetPulseRoute): Boolean {
    return this?.hierarchy?.any { it.hasRoute(route::class) } == true
}
