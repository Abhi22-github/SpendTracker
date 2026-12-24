package com.roaa.expensetracker.redesign

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavController
import kotlinx.serialization.Serializable

enum class Tab { Home, Calendar, Budget, Insights }

@Serializable sealed interface Route

// Start
@Serializable data object Welcome : Route
@Serializable data object SetupBudget : Route
@Serializable data object SetupHelp : Route
@Serializable data object PermMessages : Route
/** [isChange] asks for the old PIN first. */
@Serializable data class CreatePin(val isChange: Boolean = false) : Route

/** The four tabs. */
@Serializable data object Main : Route

@Serializable data class Add(val categoryId: Long = 0, val accountId: Long = 0, val day: Long = 0) : Route
@Serializable data class Review(val change: Long = 0) : Route
@Serializable data class Transaction(val id: Long) : Route
@Serializable data object Search : Route
/** [month] is yyyyMM. */
@Serializable data class CategoryDetail(val id: Long, val month: Int) : Route
@Serializable data object EditBudget : Route
@Serializable data object Bills : Route
@Serializable data object Goals : Route
/** An [id] of 0 makes a new one, here and below. */
@Serializable data class EditGoal(val id: Long = 0) : Route
@Serializable data object SettingsHome : Route
@Serializable data object Accounts : Route
@Serializable data class AccountDetail(val id: Long) : Route
@Serializable data class EditAccount(val id: Long = 0) : Route
@Serializable data object Categories : Route
@Serializable data class EditCategory(val id: Long = 0, val type: String) : Route
@Serializable data object Backup : Route

/** Moves between screens. A second tap while a screen is already opening does nothing. */
class Nav(private val controller: NavController) {
    fun open(route: Route) = controller.navigate(route) { launchSingleTop = true }
    fun back() {
        if (controller.previousBackStackEntry != null) controller.popBackStack()
    }

    /** Opens [route] with nothing behind it. */
    fun startAt(route: Route) = controller.navigate(route) { popUpTo(controller.graph.id) { inclusive = true } }

    /** Goes back to the tabs. */
    fun home() {
        if (!controller.popBackStack(Main, inclusive = false)) startAt(Main)
    }

    /** Goes back to [route], or to the tabs when it is not open. */
    fun backTo(route: Route) {
        if (!controller.popBackStack(route, inclusive = false)) home()
    }

    /** Replaces the current screen with [route]. */
    fun replace(route: Route) {
        controller.popBackStack()
        open(route)
    }
}

val LocalNav = staticCompositionLocalOf<Nav> { error("No navigation") }
