package com.roaa.expensetracker.composable.utils

import java.util.Locale

/** Returns this text with its first letter in upper case. */
fun String.titleCase():String = this.replaceFirstChar {
    if (it.isLowerCase()) {
        it.titlecase(Locale.getDefault())
    } else {
        it.toString()
    }
}