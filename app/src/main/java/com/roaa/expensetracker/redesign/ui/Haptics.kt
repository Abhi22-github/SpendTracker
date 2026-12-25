package com.roaa.expensetracker.redesign.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

// All of these follow the touch feedback setting of the phone

/** Light, for every key of a number pad. */
fun View.vibrateKey() = performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

/** Something was saved or unlocked. */
fun View.vibrateDone() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) performHapticFeedback(HapticFeedbackConstants.CONFIRM)
}

/** Stronger, for a wrong PIN. */
fun View.vibrateWrong() =
    performHapticFeedback(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
