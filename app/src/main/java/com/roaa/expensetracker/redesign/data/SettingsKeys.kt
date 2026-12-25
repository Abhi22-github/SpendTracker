package com.roaa.expensetracker.redesign.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey

/** 0 means not chosen, which counts as the 1st. */
val MONTH_START_DAY = longPreferencesKey("month_start_day")
val READ_BANK_MESSAGES = booleanPreferencesKey("read_bank_messages")
val BILL_REMINDERS = booleanPreferencesKey("bill_reminders")
val FILL_USUAL_CATEGORY = booleanPreferencesKey("fill_usual_category")
val GOALS_EXPLAINED = booleanPreferencesKey("goals_explained")
val OLD_BUDGET_CONVERTED = booleanPreferencesKey("old_budget_converted")
val LAST_BACKUP = longPreferencesKey("last_backup")

/** Whether Insights was last left on its calendar. */
val INSIGHTS_CALENDAR = booleanPreferencesKey("insights_calendar")
