package com.tide.ui.nav

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.tide.ui.design.TideMotion
import android.content.Intent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tide.IntentActions
import com.tide.domain.model.Settings
import com.tide.ui.activity.ActivityScreen
import com.tide.ui.add.AddExpenseSheet
import com.tide.ui.budgets.BudgetsScreen
import com.tide.ui.categories.CategoriesScreen
import com.tide.ui.design.Tide
import com.tide.ui.design.rememberReduceMotion
import com.tide.ui.habits.HabitsScreen
import com.tide.ui.home.HomeScreen
import com.tide.ui.insights.InsightsScreen
import com.tide.ui.onboarding.OnboardingScreen
import com.tide.ui.login.LoginScreen
import com.tide.ui.profile.ProfileScreen
import com.tide.ui.settings.GestureGuideScreen
import com.tide.ui.settings.QuickAddSettingsScreen
import com.tide.ui.settings.SettingsScreen
import com.tide.ui.txn.TxnDetailScreen

private data class AddRequest(val category: String?)

/** Root of the UI: toast host, navigation graph, floating nav and the Add expense sheet. */
@Composable
fun TideRoot(settings: Settings?, pendingIntent: Intent?, onIntentHandled: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Tide.colors.paper)) {
        if (settings != null) {
            ToastHost { TideContent(settings, pendingIntent, onIntentHandled) }
        }
    }
}

private fun NavHostController.navigateTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TideContent(settings: Settings, pendingIntent: Intent?, onIntentHandled: () -> Unit) {
    val nav = rememberNavController()
    // The start destination is read once, after settings have loaded.
    val startRoute = remember {
        when {
            !settings.loginDone -> Routes.LOGIN
            settings.onboardingDone -> Routes.HOME
            else -> Routes.ONBOARDING
        }
    }
    var addRequest by remember { mutableStateOf<AddRequest?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val reduce = rememberReduceMotion()
    val fadeMs = if (reduce) 1 else TideMotion.Standard

    LaunchedEffect(pendingIntent, settings.onboardingDone) {
        val i = pendingIntent ?: return@LaunchedEffect
        if (!settings.onboardingDone) return@LaunchedEffect
        when (i.action) {
            IntentActions.ADD_EXPENSE -> addRequest = AddRequest(i.getStringExtra(IntentActions.EXTRA_CATEGORY))
            IntentActions.REVIEW -> nav.navigateTab(Routes.activity(Routes.FILTER_NEEDS_TAGGING))
            IntentActions.BUDGETS -> nav.navigateTab(Routes.BUDGETS)
            IntentActions.OPEN_TXN -> {
                val id = i.getLongExtra(IntentActions.EXTRA_TXN_ID, -1L)
                if (id >= 0) nav.navigate(Routes.txn(id))
            }
        }
        onIntentHandled()
    }

    val openAdd = { addRequest = AddRequest(null) }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(fadeMs, easing = TideMotion.Out)) + slideInVertically(tween(fadeMs, easing = TideMotion.Out)) { if (reduce) 0 else 36 } },
            exitTransition = { fadeOut(tween(if (reduce) 1 else 120, easing = TideMotion.In)) },
            popEnterTransition = { fadeIn(tween(fadeMs, easing = TideMotion.Out)) },
            popExitTransition = { fadeOut(tween(if (reduce) 1 else 140, easing = TideMotion.In)) + slideOutVertically(tween(fadeMs, easing = TideMotion.In)) { if (reduce) 0 else 36 } },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                    onOpenReview = { nav.navigateTab(Routes.activity(Routes.FILTER_NEEDS_TAGGING)) },
                    onOpenActivity = { nav.navigateTab(Routes.activity()) },
                    onOpenTxn = { nav.navigate(Routes.txn(it)) },
                    onOpenHabits = { nav.navigate(Routes.HABITS) },
                    onOpenOnboarding = { nav.navigate(Routes.ONBOARDING) },
                    onAddExpense = openAdd,
                )
            }
            composable(
                route = Routes.ACTIVITY,
                arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = Routes.FILTER_ALL }),
            ) { entry ->
                ActivityScreen(
                    initialFilter = entry.arguments?.getString("filter") ?: Routes.FILTER_ALL,
                    onOpenTxn = { nav.navigate(Routes.txn(it)) },
                    onAddExpense = openAdd,
                )
            }
            composable(Routes.BUDGETS) {
                BudgetsScreen(onOpenCategories = { nav.navigate(Routes.CATEGORIES) })
            }
            composable(Routes.INSIGHTS) {
                InsightsScreen(onOpenHabits = { nav.navigate(Routes.HABITS) })
            }
            composable(
                route = Routes.TXN,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                PushedScreen { TxnDetailScreen(txnId = entry.arguments?.getLong("id") ?: -1L, onBack = { nav.popBackStack() }) }
            }
            composable(Routes.HABITS) { PushedScreen { HabitsScreen(onBack = { nav.popBackStack() }) } }
            composable(Routes.CATEGORIES) { PushedScreen { CategoriesScreen(onBack = { nav.popBackStack() }) } }
            composable(Routes.SETTINGS) {
                PushedScreen {
                    SettingsScreen(
                        onBack = { nav.popBackStack() },
                        onOpenHabits = { nav.navigate(Routes.HABITS) },
                        onOpenCategories = { nav.navigate(Routes.CATEGORIES) },
                        onOpenOnboarding = { nav.navigate(Routes.ONBOARDING) },
                        onOpenQuickAdd = { nav.navigate(Routes.QUICK_ADD) },
                        onOpenLogin = { nav.navigate(Routes.LOGIN) },
                        onOpenProfile = { nav.navigate(Routes.PROFILE) },
                        onSignedOut = { nav.navigate(Routes.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } } },
                    )
                }
            }
            composable(Routes.LOGIN) {
                PushedScreen {
                    LoginScreen(
                        onDone = { signedIn, needsProfile ->
                            val fromSettings = nav.previousBackStackEntry != null
                            val next = if (settings.onboardingDone) Routes.HOME else Routes.ONBOARDING
                            when {
                                signedIn && needsProfile ->
                                    nav.navigate(Routes.PROFILE_SETUP) { popUpTo(Routes.LOGIN) { inclusive = true } }
                                fromSettings -> nav.popBackStack()
                                else -> nav.navigate(next) { popUpTo(Routes.LOGIN) { inclusive = true } }
                            }
                        },
                    )
                }
            }
            composable(Routes.PROFILE_SETUP) {
                PushedScreen {
                    ProfileScreen(
                        setup = true,
                        onDone = {
                            if (nav.previousBackStackEntry != null) {
                                nav.popBackStack()
                            } else {
                                val next = if (settings.onboardingDone) Routes.HOME else Routes.ONBOARDING
                                nav.navigate(next) { popUpTo(Routes.PROFILE_SETUP) { inclusive = true } }
                            }
                        },
                        onBack = { nav.popBackStack() },
                    )
                }
            }
            composable(Routes.PROFILE) {
                PushedScreen {
                    ProfileScreen(
                        setup = false, onDone = { nav.popBackStack() }, onBack = { nav.popBackStack() },
                        onSignedOut = { nav.navigate(Routes.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } } },
                    )
                }
            }
            composable(Routes.QUICK_ADD) {
                PushedScreen { QuickAddSettingsScreen(onBack = { nav.popBackStack() }, onOpenGestures = { nav.navigate(Routes.GESTURES) }) }
            }
            composable(Routes.GESTURES) {
                PushedScreen { GestureGuideScreen(onBack = { nav.popBackStack() }) }
            }
            composable(Routes.ONBOARDING) {
                PushedScreen {
                    OnboardingScreen(
                        onFinish = {
                            if (nav.previousBackStackEntry == null) {
                                nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                            } else {
                                nav.popBackStack()
                            }
                        },
                    )
                }
            }
        }

        if (Routes.isMain(currentRoute)) {
            TideBottomNav(
                currentBase = Routes.baseOf(currentRoute),
                onSelect = { base ->
                    val route = if (base == Routes.ACTIVITY_BASE) Routes.activity() else base
                    nav.navigateTab(route)
                },
                onAdd = openAdd,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }

        addRequest?.let { req ->
            AddExpenseSheet(initialCategory = req.category, onDismiss = { addRequest = null })
        }
    }
}

/** Pushed screens (written by the detail screens part) sit inside the system bars. */
@Composable
private fun PushedScreen(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Tide.colors.paper).statusBarsPadding().navigationBarsPadding()) {
        content()
    }
}
