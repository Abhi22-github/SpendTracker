package com.roaa.expensetracker.composable.utils

enum class DistributionMethod(val number: Int, val type: String) {
    DEFAULT(1, "Default"),
    DISTRIBUTION(2, "Even Distribution"),
    SPILLOVER(3, "Spillover");

    companion object {
        /** Returns the display name for [number], or "Default" when it is unknown. */
        fun fromNumber(number: Int): String {
            return DistributionMethod.values().firstOrNull { it.number == number }?.type
                ?: "Default"
        }

        /** Returns the method for [number], or [DEFAULT] when it is unknown. */
        fun fromNumberToObject(number: Int): DistributionMethod {
            return DistributionMethod.values().firstOrNull { it.number == number }
                ?: DistributionMethod.DEFAULT
        }

        /** Returns the number of the method called [type], or 1 when it is unknown. */
        fun fromType(type: String): Int {
            return DistributionMethod.values().firstOrNull { it.type == type }?.number ?: 1
        }
    }
}
