package com.example.mobileapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.screens.history.HistoryRoute
import com.example.mobileapp.ui.screens.home.HomeRoute
import com.example.mobileapp.ui.screens.partners.PartnerRecommendationsRoute
import com.example.mobileapp.ui.screens.plants.PlantRecommendationsRoute
import com.example.mobileapp.ui.screens.preferences.GardenPreferencesRoute
import com.example.mobileapp.ui.screens.profile.ProfileRoute
import com.example.mobileapp.ui.screens.register.RegisterRoute
import com.example.mobileapp.ui.screens.results.GardenResultsRoute
import com.example.mobileapp.ui.screens.signin.SignInRoute
import com.example.mobileapp.ui.screens.welcome.WelcomeRoute

object Routes {
    const val WELCOME = "welcome"
    const val SIGN_IN = "sign_in"
    const val REGISTER = "register"
    const val GARDEN_PREFERENCES = "garden_preferences"
    const val HOME = "home"
    const val HISTORY = "history"
    const val GARDEN_RESULTS = "garden_results"
    const val PLANT_RECOMMENDATIONS = "plant_recommendations"
    const val PARTNER_RECOMMENDATIONS = "partner_recommendations"
    const val PROFILE = "profile"
}

@Composable
fun AppNavGraph(navController: NavHostController = rememberNavController()) {
    val navigateToTab: (BottomTab) -> Unit = { tab ->
        val targetRoute = when (tab) {
            BottomTab.Plants -> Routes.PLANT_RECOMMENDATIONS
            BottomTab.History -> Routes.HISTORY
            BottomTab.Designer -> Routes.GARDEN_PREFERENCES
            BottomTab.Partners -> Routes.PARTNER_RECOMMENDATIONS
            BottomTab.Profile -> Routes.PROFILE
        }
        navController.navigate(targetRoute) {
            launchSingleTop = true
        }
    }

    val enterMainApp: () -> Unit = {
        navController.navigate(Routes.GARDEN_PREFERENCES) {
            popUpTo(Routes.WELCOME) { inclusive = true }
        }
    }

    NavHost(navController = navController, startDestination = Routes.WELCOME) {
        composable(Routes.WELCOME) {
            WelcomeRoute(
                onStartNow = {
                    navController.navigate(Routes.SIGN_IN)
                },
            )
        }
        composable(Routes.SIGN_IN) {
            SignInRoute(
                onSignedIn = enterMainApp,
                onForgotPassword = { /* TODO: forgot-password screen (design pending) */ },
                onCreateAccount = {
                    navController.navigate(Routes.REGISTER)
                },
            )
        }
        composable(Routes.REGISTER) {
            RegisterRoute(
                onRegistered = enterMainApp,
                onSignInClick = {
                    navController.popBackStack()
                },
            )
        }
        composable(Routes.GARDEN_PREFERENCES) {
            GardenPreferencesRoute(
                onContinue = {
                    navController.navigate(Routes.HOME)
                },
                onSkip = {
                    navController.navigate(Routes.HOME)
                },
                onTabSelected = navigateToTab,
            )
        }
        composable(Routes.HOME) {
            HomeRoute(
                onTabSelected = navigateToTab,
                onSettingsClick = { navigateToTab(BottomTab.Profile) },
                onProfileClick = { navigateToTab(BottomTab.Profile) },
                onDesignGenerated = {
                    navController.navigate(Routes.GARDEN_RESULTS)
                },
            )
        }
        composable(Routes.HISTORY) {
            HistoryRoute(
                onTabSelected = navigateToTab,
                onOpenDesignDetail = {
                    navController.navigate(Routes.GARDEN_RESULTS)
                },
                onResumeConversation = {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.GARDEN_RESULTS) {
            GardenResultsRoute(
                onTabSelected = navigateToTab,
                onRegenerate = {
                    navController.navigate(Routes.HOME) {
                        launchSingleTop = true
                    }
                },
                onViewPlantDetails = {
                    navigateToTab(BottomTab.Plants)
                },
            )
        }
        composable(Routes.PLANT_RECOMMENDATIONS) {
            PlantRecommendationsRoute(
                onTabSelected = navigateToTab,
                onGenerateGarden = {
                    navController.navigate(Routes.GARDEN_RESULTS) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.PARTNER_RECOMMENDATIONS) {
            PartnerRecommendationsRoute(
                onTabSelected = navigateToTab,
                onSkip = {
                    navigateToTab(BottomTab.Designer)
                },
            )
        }
        composable(Routes.PROFILE) {
            ProfileRoute(
                onTabSelected = navigateToTab,
                onEditPreferences = {
                    navigateToTab(BottomTab.Designer)
                },
                onOpenHistory = {
                    navigateToTab(BottomTab.History)
                },
                onSignedOut = {
                    navController.navigate(Routes.SIGN_IN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
    }
}
