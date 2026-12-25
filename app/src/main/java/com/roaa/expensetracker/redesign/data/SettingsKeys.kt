package com.roaa.expensetracker.redesign.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey

/** 0 means not chosen, which counts as the 1st. */
val MONTH_START_DAY = longPreferencesKey("month_start_day")
val READ_BANK_MESSAGES = booleanPreferencesKey("read_bank_messages")
val BILL_REMINDERS = booleanPreferencesKey("bill_reminders")
/** On until it is turned off. */
val SUGGEST_CATEGORY = booleanPreferencesKey("suggest_category")
val GOALS_EXPLAINED = booleanPreferencesKey("goals_explained")
val OLD_BUDGET_CONVERTED = booleanPreferencesKey("old_budget_converted")
val LAST_BACKUP = longPreferencesKey("last_backup")

/** Account of the last income. The one of the last expense is LAST_USED_BANK_ID. */
val LAST_INCOME_ACCOUNT = longPreferencesKey("last_income_account")

/** Position of the side in InsightsSide that was open last. */
val INSIGHTS_SIDE = longPreferencesKey("insights_side")
