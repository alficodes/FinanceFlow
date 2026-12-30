package com.financeflow.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.financeflow.app.AppContainer
import com.financeflow.app.R
import com.financeflow.app.data.model.TransactionType
import com.financeflow.app.ui.components.BottomNavItemData
import com.financeflow.app.ui.components.EditorialBottomBar
import com.financeflow.app.ui.components.FinanceFlowTopBar
import com.financeflow.app.ui.screens.AddEditTransactionScreen
import com.financeflow.app.ui.screens.BudgetsScreen
import com.financeflow.app.ui.screens.DashboardScreen
import com.financeflow.app.ui.screens.SettingsScreen
import com.financeflow.app.ui.screens.SummaryScreen
import com.financeflow.app.ui.screens.TransactionsScreen
import com.financeflow.app.ui.theme.EditorialType
import com.financeflow.app.ui.theme.FinanceFlowTheme
import com.financeflow.app.viewmodel.AddEditTransactionViewModel
import com.financeflow.app.viewmodel.BudgetsViewModel
import com.financeflow.app.viewmodel.DashboardViewModel
import com.financeflow.app.viewmodel.MainViewModel
import com.financeflow.app.viewmodel.SettingsViewModel
import com.financeflow.app.viewmodel.SummaryViewModel
import com.financeflow.app.viewmodel.TransactionsViewModel
import com.financeflow.app.viewmodel.singleViewModelFactory

object Routes {
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val BUDGETS = "budgets"
    const val SUMMARY = "summary"
    const val SETTINGS = "settings"
    const val ENTRY = "entry?txId={txId}&defaultType={defaultType}"

    fun entry(txId: Long? = null, defaultType: TransactionType = TransactionType.EXPENSE): String {
        val safeId = txId ?: -1L
        return "entry?txId=$safeId&defaultType=${defaultType.name}"
    }
}

@Composable
fun FinanceFlowRoot(
    appContainer: AppContainer,
    mainViewModel: MainViewModel
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val colors = FinanceFlowTheme.colors

    // Shared ViewModels scoped to the root so state & filters survive tab switches cleanly
    val dashboardVm: DashboardViewModel = viewModel(
        factory = singleViewModelFactory {
            DashboardViewModel(appContainer.financeRepository, mainViewModel.selectedMonth)
        }
    )
    val transactionsVm: TransactionsViewModel = viewModel(
        factory = singleViewModelFactory {
            TransactionsViewModel(appContainer.financeRepository, mainViewModel.selectedMonth)
        }
    )
    val budgetsVm: BudgetsViewModel = viewModel(
        factory = singleViewModelFactory {
            BudgetsViewModel(appContainer.financeRepository, mainViewModel.selectedMonth)
        }
    )
    val summaryVm: SummaryViewModel = viewModel(
        factory = singleViewModelFactory {
            SummaryViewModel(appContainer.financeRepository, mainViewModel.selectedMonth)
        }
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = singleViewModelFactory {
            SettingsViewModel(
                appContainer.settingsRepository,
                appContainer.financeRepository,
                mainViewModel.selectedMonth
            )
        }
    )

    val navItems = listOf(
        BottomNavItemData(Routes.DASHBOARD, stringResource(R.string.nav_dashboard), Icons.Outlined.Dashboard),
        BottomNavItemData(Routes.TRANSACTIONS, stringResource(R.string.nav_transactions), Icons.AutoMirrored.Outlined.ReceiptLong),
        BottomNavItemData(Routes.BUDGETS, stringResource(R.string.nav_budgets), Icons.Outlined.AccountBalanceWallet),
        BottomNavItemData(Routes.SUMMARY, stringResource(R.string.nav_summary), Icons.Outlined.PieChart),
        BottomNavItemData(Routes.SETTINGS, stringResource(R.string.nav_settings), Icons.Outlined.Settings)
    )

    val isTopLevelRoute = navItems.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = colors.pageBackground,
        topBar = {
            if (isTopLevelRoute) {
                FinanceFlowTopBar()
            }
        },
        bottomBar = {
            if (isTopLevelRoute) {
                EditorialBottomBar(
                    items = navItems,
                    currentRoute = currentRoute,
                    onItemClick = { navigateTopLevel(it.route) }
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = currentRoute == Routes.DASHBOARD || currentRoute == Routes.TRANSACTIONS,
                enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    scaleIn(tween(180, easing = FastOutSlowInEasing), initialScale = 0.92f),
                exit = fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                    scaleOut(tween(140, easing = FastOutSlowInEasing), targetScale = 0.92f)
            ) {
                ExtendedFloatingActionButton(
                    onClick = { navController.navigate(Routes.entry()) },
                    shape = CircleShape,
                    containerColor = colors.primaryButtonBg,
                    contentColor = colors.primaryButtonText,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 4.dp
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.cd_add_entry)
                        )
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.action_add_entry),
                            style = EditorialType.button
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isTopLevelRoute) innerPadding else androidx.compose.foundation.layout.PaddingValues(0.dp))
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                enterTransition = { fadeIn(tween(180, easing = FastOutSlowInEasing)) },
                exitTransition = { fadeOut(tween(140, easing = FastOutSlowInEasing)) },
                popEnterTransition = { fadeIn(tween(180, easing = FastOutSlowInEasing)) },
                popExitTransition = { fadeOut(tween(140, easing = FastOutSlowInEasing)) }
            ) {
                composable(Routes.DASHBOARD) {
                    val state by dashboardVm.uiState.collectAsStateWithLifecycle()
                    DashboardScreen(
                        uiState = state,
                        settings = settings,
                        onPreviousMonth = mainViewModel::selectPreviousMonth,
                        onNextMonth = mainViewModel::selectNextMonth,
                        onAddEntry = { navController.navigate(Routes.entry()) },
                        onEditTransaction = { txId -> navController.navigate(Routes.entry(txId = txId)) },
                        onDeleteTransaction = dashboardVm::deleteTransaction,
                        onViewAllTransactions = { navigateTopLevel(Routes.TRANSACTIONS) },
                        onNavigateToBudgets = { navigateTopLevel(Routes.BUDGETS) },
                        onSelectTrendMonth = dashboardVm::selectTrendMonth
                    )
                }

                composable(Routes.TRANSACTIONS) {
                    val state by transactionsVm.uiState.collectAsStateWithLifecycle()
                    TransactionsScreen(
                        uiState = state,
                        settings = settings,
                        onTabSelected = transactionsVm::setTab,
                        onSortOrderSelected = transactionsVm::setSortOrder,
                        onApplyFilters = transactionsVm::applyFilters,
                        onClearDateFilter = transactionsVm::clearDateFilter,
                        onRemoveCategoryFilter = transactionsVm::removeCategoryFilter,
                        onClearAmountFilter = transactionsVm::clearAmountFilter,
                        onClearAllFilters = transactionsVm::clearAllFilters,
                        onAddEntry = { navController.navigate(Routes.entry()) },
                        onEditTransaction = { txId -> navController.navigate(Routes.entry(txId = txId)) },
                        onDeleteTransaction = transactionsVm::deleteTransaction
                    )
                }

                composable(Routes.BUDGETS) {
                    val state by budgetsVm.uiState.collectAsStateWithLifecycle()
                    BudgetsScreen(
                        uiState = state,
                        settings = settings,
                        onPreviousMonth = mainViewModel::selectPreviousMonth,
                        onNextMonth = mainViewModel::selectNextMonth,
                        onSaveOverallBudget = budgetsVm::saveOverallBudget,
                        onDeleteOverallBudget = budgetsVm::deleteOverallBudget,
                        onSaveCategoryBudget = budgetsVm::saveCategoryBudget,
                        onDeleteCategoryBudget = budgetsVm::deleteCategoryBudget,
                        onCopyFromLastMonth = budgetsVm::requestCopyFromPreviousMonth,
                        onDismissCopyOverwrite = budgetsVm::dismissCopyOverwritePrompt,
                        onConsumeMessage = budgetsVm::consumeMessage
                    )
                }

                composable(Routes.SUMMARY) {
                    val state by summaryVm.uiState.collectAsStateWithLifecycle()
                    SummaryScreen(
                        uiState = state,
                        settings = settings,
                        onPreviousMonth = mainViewModel::selectPreviousMonth,
                        onNextMonth = mainViewModel::selectNextMonth,
                        onToggleAllTime = summaryVm::setAllTime,
                        onSelectType = summaryVm::setSelectedType,
                        onHighlightCategory = summaryVm::highlightCategory,
                        onOpenCategoryTransactions = { catId, type, allTime, month ->
                            transactionsVm.applySummaryNavigationFilter(catId, type, allTime, month)
                            navigateTopLevel(Routes.TRANSACTIONS)
                        },
                        onAddEntry = { navController.navigate(Routes.entry()) }
                    )
                }

                composable(Routes.SETTINGS) {
                    val state by settingsVm.uiState.collectAsStateWithLifecycle()
                    SettingsScreen(
                        uiState = state,
                        onConvertCurrency = settingsVm::convertCurrency,
                        onChangeCurrencyUnit = settingsVm::changeCurrencyUnitOnly,
                        onThemeSelected = settingsVm::setThemeMode,
                        onFirstDaySelected = settingsVm::setFirstDayOfWeek,
                        onMonthFormatSelected = settingsVm::setMonthFormat,
                        onAddCategory = settingsVm::addCategory,
                        onUpdateCategory = settingsVm::updateCategory,
                        onClearCategoryError = settingsVm::clearCategoryError,
                        onRequestDeleteCategory = settingsVm::requestDeleteCategory,
                        onConfirmReassignAndDelete = settingsVm::confirmReassignAndDelete,
                        onDismissCategoryInUse = settingsVm::dismissCategoryInUsePrompt,
                        onLoadSampleData = settingsVm::loadSampleData,
                        onRemoveSampleData = settingsVm::removeSampleData,
                        onClearAllData = settingsVm::clearAllData,
                        onConsumeFeedback = settingsVm::consumeFeedback
                    )
                }

                composable(
                    route = Routes.ENTRY,
                    arguments = listOf(
                        navArgument("txId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        },
                        navArgument("defaultType") {
                            type = NavType.StringType
                            defaultValue = TransactionType.EXPENSE.name
                        }
                    ),
                    enterTransition = {
                        slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 16 } +
                            fadeIn(tween(200, easing = FastOutSlowInEasing))
                    },
                    exitTransition = {
                        fadeOut(tween(150, easing = FastOutSlowInEasing))
                    },
                    popEnterTransition = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing))
                    },
                    popExitTransition = {
                        slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 16 } +
                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                    }
                ) { entry ->
                    val txId = entry.arguments?.getLong("txId")?.takeIf { it > 0L }
                    val defaultType = entry.arguments?.getString("defaultType")
                        ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
                        ?: TransactionType.EXPENSE

                    val entryVm: AddEditTransactionViewModel = viewModel(
                        key = "entry_${txId ?: -1L}_${defaultType.name}",
                        factory = singleViewModelFactory {
                            AddEditTransactionViewModel(
                                financeRepository = appContainer.financeRepository,
                                settingsRepository = appContainer.settingsRepository,
                                editingTransactionId = txId,
                                defaultType = defaultType
                            )
                        }
                    )
                    val state by entryVm.uiState.collectAsStateWithLifecycle()
                    AddEditTransactionScreen(
                        uiState = state,
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onTypeChanged = entryVm::onTypeChanged,
                        onAmountChanged = entryVm::onAmountChanged,
                        onEntryCurrencyChanged = entryVm::onEntryCurrencyChanged,
                        onExchangeRateChanged = entryVm::onExchangeRateChanged,
                        onResetExchangeRate = entryVm::resetExchangeRate,
                        onCategorySelected = entryVm::onCategorySelected,
                        onDateSelected = entryVm::onDateSelected,
                        onNoteChanged = entryVm::onNoteChanged,
                        onOpenAddCategory = entryVm::openAddCategoryDialog,
                        onDismissAddCategory = entryVm::dismissAddCategoryDialog,
                        onCreateCategory = entryVm::addCustomCategory,
                        onSave = entryVm::save,
                        onDelete = entryVm::deleteCurrent
                    )
                }
            }
        }
    }
}
