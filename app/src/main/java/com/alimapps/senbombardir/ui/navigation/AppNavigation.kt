package com.alimapps.senbombardir.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alimapps.senbombardir.domain.model.ActivationPlan
import com.alimapps.senbombardir.ui.screen.add.game.AddGameScreen
import com.alimapps.senbombardir.ui.screen.add.game.AddGameViewModel
import com.alimapps.senbombardir.ui.screen.game.GameScreen
import com.alimapps.senbombardir.ui.screen.game.GameViewModel
import com.alimapps.senbombardir.ui.screen.home.HomeScreen
import com.alimapps.senbombardir.domain.model.AppLanguage
import com.alimapps.senbombardir.ui.screen.activation.ActivationScreen
import com.alimapps.senbombardir.ui.screen.activation.ActivationViewModel
import com.alimapps.senbombardir.ui.screen.language.LanguageBottomSheet
import com.alimapps.senbombardir.ui.screen.results.GameResultsScreen
import com.alimapps.senbombardir.ui.screen.results.GameResultsViewModel
import com.alimapps.senbombardir.ui.screen.settings.SettingsScreen
import com.alimapps.senbombardir.ui.screen.soundsettings.SoundSettingsScreen
import com.alimapps.senbombardir.utils.orDefault
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.alimapps.senbombardir.utils.analytics.Analytics
import com.alimapps.senbombardir.utils.analytics.AnalyticsEvent
import com.alimapps.senbombardir.utils.analytics.AnalyticsParam
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    selectedLanguage: AppLanguage?,
    onLanguageSelected: (AppLanguage) -> Unit,
    onActivationPlanSelected: (ActivationPlan) -> Unit,
    onRestorePurchasesClicked: () -> Unit,
) {
    val navController = rememberNavController()
    val analytics: Analytics = koinInject()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val bottomNavItems = listOf(
        BottomNavItem.Home,
        BottomNavItem.Settings,
    )

    // Language is picked in the onboarding on first launch; here the sheet is only opened from Settings.
    var showLanguageSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        bottomBar = {
            if (bottomNavItems.any { bottomNavItem -> bottomNavItem.route == currentRoute }) {
                NavigationBar(
                    containerColor = Color.White,
                ) {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (item.iconVector != null) {
                                    Icon(
                                        imageVector = item.iconVector,
                                        contentDescription = item.route
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(item.iconRes),
                                        contentDescription = item.route
                                    )
                                }
                            },
                            label = { Text(text = stringResource(id = item.label), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = BottomNavItem.Home.route,
                enterTransition = { slideInHorizontally(initialOffsetX = { 1000 }) + fadeIn() },
                exitTransition = { slideOutHorizontally(targetOffsetX = { -1000 }) + fadeOut() },
                popEnterTransition = { slideInHorizontally(initialOffsetX = { -1000 }) + fadeIn() },
                popExitTransition = { slideOutHorizontally(targetOffsetX = { 1000 }) + fadeOut() },
            ) {
                composable(
                    route = BottomNavItem.Home.route,
                    enterTransition = { fadeIn(tween(300)) },
                    exitTransition = { fadeOut(tween(300)) },
                    popEnterTransition = { fadeIn(tween(300)) },
                    popExitTransition = { fadeOut(tween(300)) },
                ) {
                    HomeScreen(navController = navController)
                }
                composable(
                    route = BottomNavItem.Settings.route,
                    enterTransition = { fadeIn(tween(300)) },
                    exitTransition = { fadeOut(tween(300)) },
                    popEnterTransition = { fadeIn(tween(300)) },
                    popExitTransition = { fadeOut(tween(300)) },
                ) {
                    SettingsScreen(
                        navController = navController,
                        onLanguageClick = { showLanguageSheet = true },
                    )
                }

                composable(NavigationItem.AddGame.route) { backStackEntry ->
                    val gameId = backStackEntry.arguments?.getString("gameId")?.toLongOrNull()
                    AddGameScreen(
                        navController = navController,
                        viewModel = koinViewModel<AddGameViewModel> { parametersOf(gameId) }
                    )
                }
                composable(NavigationItem.Game.route) { backStackEntry ->
                    val gameId = backStackEntry.arguments?.getString("gameId")?.toLongOrNull().orDefault()
                    GameScreen(
                        navController = navController,
                        viewModel = koinViewModel<GameViewModel> { parametersOf(gameId) }
                    )
                }
                composable(NavigationItem.GameResults.route) { backStackEntry ->
                    val gameId = backStackEntry.arguments?.getString("gameId")?.toLongOrNull().orDefault()
                    GameResultsScreen(
                        navController = navController,
                        viewModel = koinViewModel<GameResultsViewModel> { parametersOf(gameId) }
                    )
                }
                composable(NavigationItem.SoundSettings.route) {
                    SoundSettingsScreen(navController = navController)
                }
                composable(
                    route = NavigationItem.Activation.route,
                    arguments = listOf(
                        navArgument("source") { type = NavType.StringType; nullable = true },
                        navArgument("fromLimit") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { backStackEntry ->
                    val source = backStackEntry.arguments?.getString("source") ?: "unknown"
                    val fromLimit = backStackEntry.arguments?.getBoolean("fromLimit") ?: false
                    ActivationScreen(
                        navController = navController,
                        viewModel = koinViewModel<ActivationViewModel> { parametersOf(source, fromLimit) },
                        onActivationPlanSelected = onActivationPlanSelected,
                        onRestorePurchasesClicked = onRestorePurchasesClicked,
                        showOneDay = true,
                    )
                }
            }

            if (showLanguageSheet) {
                LanguageBottomSheet(
                    sheetState = sheetState,
                    selectedLanguage = selectedLanguage,
                    onDismiss = { showLanguageSheet = false },
                    onLanguageSelected = { language ->
                        onLanguageSelected(language)
                        showLanguageSheet = false
                    },
                    onLanguageRequested = { language ->
                        analytics.track(
                            AnalyticsEvent.LANGUAGE_REQUESTED,
                            AnalyticsParam.LANGUAGE to language,
                            AnalyticsParam.SOURCE to AnalyticsSource.SETTINGS,
                        )
                    },
                )
            }
        }
    }
}