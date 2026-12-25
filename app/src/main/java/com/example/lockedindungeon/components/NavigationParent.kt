package com.example.lockedindungeon.components

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.lockedindungeon.screens.BlockingListScreen
import com.example.lockedindungeon.screens.HomeScreen
import com.example.lockedindungeon.viewmodels.HomeViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.example.lockedindungeon.data.local.entities.TargetType
import com.example.lockedindungeon.screens.BlockingConfigurationScreen
import com.example.lockedindungeon.screens.LoginScreen
import com.example.lockedindungeon.screens.NotificationScreen
import com.example.lockedindungeon.screens.SettingsScreen
import com.example.lockedindungeon.screens.SignupScreen
import com.example.lockedindungeon.screens.UsageScreen
import com.example.lockedindungeon.viewmodels.BlockingConfigurationViewmodel
import com.example.lockedindungeon.viewmodels.BlockingListViewModel
import com.example.lockedindungeon.viewmodels.LoginViewmodel
import com.example.lockedindungeon.viewmodels.NfcUnlockDialogViewmodel
import com.example.lockedindungeon.viewmodels.SettingsViewmodel
import com.example.lockedindungeon.viewmodels.SignupViewmodel
import com.example.lockedindungeon.viewmodels.UsageViewModel
import com.example.lockedindungeon.viewmodels.WriteTagViewModel
import com.example.lockedindungeon.utils.auth.IdentityManager
import kotlinx.serialization.Serializable

import com.example.lockedindungeon.screens.FriendScreen
import com.example.lockedindungeon.viewmodels.FriendViewModel
import androidx.compose.material.icons.filled.People
import com.example.lockedindungeon.screens.DummyScreenForTesting

@Composable
fun NavigationParent(
    controller: NavHostController ,
    modifier: Modifier = Modifier,
    isNotificationEnabled : Boolean = true,
    onRequestNotificationPermission : () -> Unit = {}
) {
    val startRoute = NavigationRoute.HomeScreenRoute

    val homeViewModel : HomeViewModel = hiltViewModel()
    val friendViewModel : FriendViewModel = hiltViewModel()
    val usageViewModel : UsageViewModel = hiltViewModel()
    val blockingConfigurationViewmodel : BlockingConfigurationViewmodel = hiltViewModel()
    val blockingListViewmodel : BlockingListViewModel = hiltViewModel()
    val settingsViewmodel : SettingsViewmodel = hiltViewModel()
    val signupViewmodel : SignupViewmodel = hiltViewModel()
    val loginViewmodel : LoginViewmodel = hiltViewModel()
    // shared by home and settings, so MainActivity can hand a tapped card to either
    val writeTagViewModel : WriteTagViewModel = hiltViewModel()
    val nfcUnlockDialogViewmodel : NfcUnlockDialogViewmodel = hiltViewModel()
    NavHost(controller, startDestination = startRoute, modifier = modifier) {
        composable<NavigationRoute.HomeScreenRoute> {
            HomeScreen(
                viewModel = homeViewModel,
                writeTagViewModel = writeTagViewModel,
                nfcUnlockDialogViewmodel = nfcUnlockDialogViewmodel,
                isNotificationEnabled = isNotificationEnabled,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onNavigateToLogin = {
                    controller.navigate(NavigationRoute.LoginRoute) { launchSingleTop = true }
                }
            )
        }
        composable<NavigationRoute.FriendScreenRoute> {
            FriendScreen(viewModel = friendViewModel)
        }
        composable<NavigationRoute.BlockingListScreenRoute> {
            BlockingListScreen(viewModel = blockingListViewmodel, navigateToBlockingConfigurationScreen = {packageName, type -> controller.navigate(
                NavigationRoute.BlockingConfigurationRoute(packageName, type))})
        }

        composable<NavigationRoute.UsageScreenRoute> {
            UsageScreen(
                viewmodel = usageViewModel,
                navigateToBlockingConfigurationScreen = {
                    packageName, type -> controller.navigate(NavigationRoute.BlockingConfigurationRoute(packageName, type))
                }
            )
        }

        composable<NavigationRoute.BlockingConfigurationRoute> {
            backStackEntry ->
            val route = backStackEntry.toRoute<NavigationRoute.BlockingConfigurationRoute>()
            BlockingConfigurationScreen(
                packageName = route.packageName,
                onNavigateBack = {controller.navigateUp()},
                targetType = route.targetType,
                viewModel = blockingConfigurationViewmodel
            )
        }

        composable<NavigationRoute.SettingsScreenRoute> {
            backstackEntry ->
                SettingsScreen(
                    viewmodel = settingsViewmodel,
                    writeTagViewModel = writeTagViewModel,
                    onNavigateToLogin = {
                        controller.navigate(NavigationRoute.LoginRoute) { launchSingleTop = true }
                    }
                )
        }

        composable<NavigationRoute.SignUpRoute> {
            SignupScreen(
                viewmodel = signupViewmodel,
                onNavigateToLogin = { controller.popBackStack() },
                onSignedUp = {
                    // account created, drop the user on the login form
                    if (!controller.popBackStack()) {
                        controller.navigate(NavigationRoute.LoginRoute) { launchSingleTop = true }
                    }
                }
            )
        }

        composable<NavigationRoute.LoginRoute> {
            LoginScreen(
                viewmodel = loginViewmodel,
                onNavigateToSignup = {
                    controller.navigate(NavigationRoute.SignUpRoute) { launchSingleTop = true }
                },
                onLoggedIn = {
                    if (!controller.popBackStack()) {
                        controller.navigate(NavigationRoute.HomeScreenRoute) { launchSingleTop = true }
                    }
                }
            )
        }

        composable<NavigationRoute.NotificationScreenRoute> {
            NotificationScreen(
                onNavigateBack = { controller.navigateUp() }
            )
        }

        composable<NavigationRoute.TestingScreenRoute> {
            DummyScreenForTesting(

            )
        }



    }
}

@Composable
fun ParentNavigationBar(controller : NavHostController, modifier: Modifier = Modifier){

//    ngecek history navigasi buat tau yang terakhir dikunjungin yang class mana
    val navBackStackEntry by controller.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isLoggedIn by IdentityManager.isLoggedIn.collectAsStateWithLifecycle()

    // everything except friends works offline, but friends needs a session
    val visibleRoutes = NavigationBarRouteObject.entries.filter { routeObject ->
        isLoggedIn || routeObject.route != NavigationRoute.FriendScreenRoute
    }

    // logged out while standing on a tab that just disappeared: send the user home
    LaunchedEffect(isLoggedIn) {
        val onFriendScreen = currentDestination?.hasRoute(NavigationRoute.FriendScreenRoute::class) == true
        if (!isLoggedIn && onFriendScreen) {
            controller.navigate(NavigationRoute.HomeScreenRoute) {
                popUpTo(NavigationRoute.HomeScreenRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavigationBar(windowInsets = NavigationBarDefaults.windowInsets) {
        visibleRoutes.forEach {
            NavigationBarItem(
                selected = currentDestination?.hasRoute(it.route::class) ?: true,
                icon = { Icon(it.icon, it.description) },
                onClick = { controller.navigate(it.route) },
                label = { Text(it.description) }
            )
        }
    }
}

enum class NavigationBarRouteObject(
    val icon : ImageVector,
    val description : String,
    val route : NavigationRoute
) {
    HomeScreenRouteObject(Icons.Default.Home, "Home", NavigationRoute.HomeScreenRoute),
    FriendScreenRouteObject(Icons.Default.People, "Friends", NavigationRoute.FriendScreenRoute),
    BlockingListScreenRouteObject(Icons.Default.Menu, "Blocked", NavigationRoute.BlockingListScreenRoute),
    UsageScreenRouteObject(Icons.Default.BarChart, "Usage", NavigationRoute.UsageScreenRoute),
    SettingsScreenRouteObject(Icons.Default.Settings, "Settings", NavigationRoute.SettingsScreenRoute),
    TestingScreenRouteObject(Icons.Default.Settings, description = "Dummy Test", NavigationRoute.TestingScreenRoute)
}

@Serializable
sealed interface NavigationRoute {

    @Serializable
    object SignUpRoute : NavigationRoute
    @Serializable
    object LoginRoute : NavigationRoute
    @Serializable
    object HomeScreenRoute : NavigationRoute
    @Serializable
    object NotificationScreenRoute : NavigationRoute
    @Serializable
    object FriendScreenRoute : NavigationRoute
    @Serializable
    object BlockingListScreenRoute : NavigationRoute
    @Serializable
    object UsageScreenRoute : NavigationRoute
    @Serializable
    data class BlockingConfigurationRoute(val packageName : String, val targetType : TargetType) : NavigationRoute
    @Serializable
    object SettingsScreenRoute : NavigationRoute

    @Serializable
    object TestingScreenRoute : NavigationRoute
}