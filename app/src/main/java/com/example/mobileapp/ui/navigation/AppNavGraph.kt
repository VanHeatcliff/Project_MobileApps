package com.example.mobileapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.ui.components.BottomTab
import com.example.mobileapp.ui.screens.home.HomeRoute
import com.example.mobileapp.ui.screens.partners.PartnerRecommendationsRoute
import com.example.mobileapp.ui.screens.plants.PlantRecommendationsRoute
import com.example.mobileapp.ui.screens.preferences.GardenPreferencesRoute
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
    const val GARDEN_RESULTS = "garden_results"
    const val PLANT_RECOMMENDATIONS = "plant_recommendations"
    const val PARTNER_RECOMMENDATIONS = "partner_recommendations"
}

@Composable
fun AppNavGraph(navController: NavHostController = rememberNavController()) {
    val goToHome: () -> Unit = {
        navController.navigate(Routes.HOME) {
            // Back from Home should exit the app, not return to onboarding/Sign In.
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
                onSignedIn = {
                    navController.navigate(Routes.GARDEN_PREFERENCES)
                },
                onForgotPassword = { /* TODO: forgot-password screen (design pending) */ },
                onCreateAccount = {
                    navController.navigate(Routes.REGISTER)
                },
            )
        }
        composable(Routes.REGISTER) {
            RegisterRoute(
                onRegistered = {
                    navController.navigate(Routes.GARDEN_PREFERENCES)
                },
                onSignInClick = {
                    navController.popBackStack()
                },
            )
        }
        composable(Routes.GARDEN_PREFERENCES) {
            GardenPreferencesRoute(
                onContinue = goToHome,
                onSkip = goToHome,
            )
        }
        composable(Routes.HOME) {
            HomeRoute(
                onTabSelected = { tab ->
                    when (tab) {
                        BottomTab.Results -> navController.navigate(Routes.GARDEN_RESULTS)
                        BottomTab.Plants -> navController.navigate(Routes.PLANT_RECOMMENDATIONS)
                        BottomTab.Partners -> navController.navigate(Routes.PARTNER_RECOMMENDATIONS)
                        BottomTab.Designer -> Unit
                    }
                },
                onSettingsClick = { /* TODO: settings screen (design pending) */ },
                onProfileClick = { /* TODO: profile screen (design pending) */ },
                onDesignGenerated = {
                    navController.navigate(Routes.GARDEN_RESULTS)
                },
            )
        }
        composable(Routes.GARDEN_RESULTS) {
            GardenResultsRoute(
                onTabSelected = { tab ->
                    when (tab) {
                        BottomTab.Designer -> navController.popBackStack(Routes.HOME, inclusive = false)
                        BottomTab.Plants -> navController.navigate(Routes.PLANT_RECOMMENDATIONS) {
                            launchSingleTop = true
                        }
                        BottomTab.Partners -> navController.navigate(Routes.PARTNER_RECOMMENDATIONS) {
                            launchSingleTop = true
                        }
                        BottomTab.Results -> Unit
                    }
                },
                onRegenerate = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onViewPlantDetails = {
                    navController.navigate(Routes.PLANT_RECOMMENDATIONS)
                },
            )
        }
        composable(Routes.PLANT_RECOMMENDATIONS) {
            PlantRecommendationsRoute(
                onTabSelected = { tab ->
                    when (tab) {
                        BottomTab.Designer -> navController.popBackStack(Routes.HOME, inclusive = false)
                        BottomTab.Results -> navController.navigate(Routes.GARDEN_RESULTS) {
                            launchSingleTop = true
                        }
                        BottomTab.Partners -> navController.navigate(Routes.PARTNER_RECOMMENDATIONS) {
                            launchSingleTop = true
                        }
                        BottomTab.Plants -> Unit
                    }
                },
                onGenerateGarden = {
                    navController.navigate(Routes.GARDEN_RESULTS) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.PARTNER_RECOMMENDATIONS) {
            PartnerRecommendationsRoute(
                onTabSelected = { tab ->
                    when (tab) {
                        BottomTab.Designer -> navController.popBackStack(Routes.HOME, inclusive = false)
                        BottomTab.Plants -> navController.navigate(Routes.PLANT_RECOMMENDATIONS) {
                            launchSingleTop = true
                        }
                        BottomTab.Results -> navController.navigate(Routes.GARDEN_RESULTS) {
                            launchSingleTop = true
                        }
                        BottomTab.Partners -> Unit
                    }
                },
                onSkip = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
            )
        }
    }
}
