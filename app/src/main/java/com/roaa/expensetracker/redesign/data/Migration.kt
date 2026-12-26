package com.roaa.expensetracker.redesign.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds the tables of the redesign and leaves the existing ones untouched. The number jumps from 2 to 5
 * because development builds used 3 and 4 before the first release.
 */
val MIGRATION_2_5 = object : Migration(2, 5) {
    override fun migrate(db: SupportSQLiteDatabase) = CREATE_STATEMENTS.forEach(db::execSQL)
}

private val CREATE_STATEMENTS = listOf(
    "CREATE TABLE IF NOT EXISTS `monthly_budget` (`effectiveMonth` INTEGER NOT NULL, `amount` TEXT NOT NULL, `alertPercent` INTEGER NOT NULL, PRIMARY KEY(`effectiveMonth`))",
    "CREATE TABLE IF NOT EXISTS `category_limit` (`categoryId` INTEGER NOT NULL, `effectiveMonth` INTEGER NOT NULL, `amount` TEXT NOT NULL, PRIMARY KEY(`categoryId`, `effectiveMonth`))",
    "CREATE TABLE IF NOT EXISTS `category_order` (`categoryId` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`categoryId`))",
    "CREATE TABLE IF NOT EXISTS `account_extra` (`bankAccountId` INTEGER NOT NULL, `lastDigits` TEXT NOT NULL, `matchMessages` INTEGER NOT NULL, PRIMARY KEY(`bankAccountId`))",
    "CREATE TABLE IF NOT EXISTS `transaction_extra` (`transactionId` INTEGER NOT NULL, `receiptPath` TEXT, `billId` INTEGER, PRIMARY KEY(`transactionId`))",
    "CREATE TABLE IF NOT EXISTS `bill` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `amount` TEXT NOT NULL, `type` TEXT NOT NULL, `repeats` TEXT NOT NULL, `nextDue` INTEGER NOT NULL, `anchorDay` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, `bankAccountId` INTEGER NOT NULL, `remind` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `goal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `icon` INTEGER NOT NULL, `target` TEXT NOT NULL, `finishBy` INTEGER, `addLeftover` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS `goal_contribution` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `amount` TEXT NOT NULL, `date` INTEGER NOT NULL, `leftoverMonth` INTEGER)",
    "CREATE INDEX IF NOT EXISTS `index_goal_contribution_goalId` ON `goal_contribution` (`goalId`)",
    "CREATE TABLE IF NOT EXISTS `pending_expense` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` TEXT NOT NULL, `shop` TEXT NOT NULL, `message` TEXT NOT NULL, `accountDigits` TEXT NOT NULL, `minute` INTEGER NOT NULL, `categoryId` INTEGER NOT NULL, `status` TEXT NOT NULL)",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_pending_expense_amount_accountDigits_minute` ON `pending_expense` (`amount`, `accountDigits`, `minute`)",
    "CREATE TABLE IF NOT EXISTS `shop_category` (`shop` TEXT NOT NULL, `categoryId` INTEGER NOT NULL, PRIMARY KEY(`shop`))",
    "CREATE TABLE IF NOT EXISTS `saved_search` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, `months` INTEGER, `type` TEXT, `minAmount` TEXT, `accountId` INTEGER, `categoryId` INTEGER)",
)
