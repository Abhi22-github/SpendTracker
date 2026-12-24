package com.roaa.expensetracker.composable.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptions

class NavigationManager(val navController: NavController) {
    /** Opens [screen], reusing it when it is already on top. */
    fun navigateTo(screen: Destinations) {
        val navOptions = NavOptions.Builder()
            //.setPopUpTo(RootScreen.MainScreen, inclusive = false) // Pop up to MainScreen
            .setLaunchSingleTop(true)
            .build()

        navController.navigate(screen, navOptions)
    }
//    fun navigateTo(screen: FullScreenNavRoutes) {
//        val navOptions = NavOptions.Builder()
//           // .setPopUpTo(RootScreen.MainScreen, inclusive = false) // Pop up to MainScreen
//            .build()
//
//        navController.navigate(screen, navOptions)
//    }
//    fun navigateTo(screen: SectionScreenNavRoutes) {
//        val navOptions = NavOptions.Builder()
//            //.setPopUpTo(RootScreen.MainScreen, inclusive = false) // Pop up to MainScreen
//            .setLaunchSingleTop(true)
//            .build()
//
//        navController.navigate(screen, navOptions)
//    }

    /** Goes back one screen. */
    fun navigateBack() {
        navController.popBackStack()
    }
}