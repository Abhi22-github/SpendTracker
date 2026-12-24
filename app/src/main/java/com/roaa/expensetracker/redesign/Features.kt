package com.roaa.expensetracker.redesign

import com.roaa.expensetracker.BuildConfig

object Features {
    /**
     * The screens for bank messages are ready, but nothing reads the messages yet. Debug builds show them
     * so the design can be checked. Release builds hide every way in.
     */
    val bankMessages = BuildConfig.DEBUG
}
