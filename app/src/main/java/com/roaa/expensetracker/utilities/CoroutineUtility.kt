package com.roaa.expensetracker.utilities

import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

/** Has no real effect: [currentItem] is already evaluated by the caller. Not used at the moment. */
fun launchCoroutine(currentItem: Unit) {
    GlobalScope.launch { currentItem }
}
