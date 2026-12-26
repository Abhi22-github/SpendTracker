package com.roaa.expensetracker.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.roaa.expensetracker.database.databaseUtils.RoomConverters
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.BankAmountCorrectionsClass
import com.roaa.expensetracker.model.BudgetDayModelClass
import com.roaa.expensetracker.model.BudgetModelClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.model.TransactionClass
import com.roaa.expensetracker.redesign.data.AccountExtra
import com.roaa.expensetracker.redesign.data.Bill
import com.roaa.expensetracker.redesign.data.CategoryLimit
import com.roaa.expensetracker.redesign.data.CategoryOrder
import com.roaa.expensetracker.redesign.data.Goal
import com.roaa.expensetracker.redesign.data.GoalContribution
import com.roaa.expensetracker.redesign.data.MonthlyBudget
import com.roaa.expensetracker.redesign.data.PendingExpense
import com.roaa.expensetracker.redesign.data.RedesignDao
import com.roaa.expensetracker.redesign.data.SavedSearch
import com.roaa.expensetracker.redesign.data.ShopCategory
import com.roaa.expensetracker.redesign.data.TransactionExtra

@TypeConverters(RoomConverters::class)
@Database(
    entities = [TransactionClass::class, CategoryClass::class, BankAccountsClass::class, BudgetModelClass::class, BudgetDayModelClass::class, BankAmountCorrectionsClass::class,
        MonthlyBudget::class, CategoryLimit::class, CategoryOrder::class, AccountExtra::class, TransactionExtra::class, Bill::class,
        Goal::class, GoalContribution::class, PendingExpense::class, ShopCategory::class, SavedSearch::class],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {

    // below line is to create
    /** Access to transactions. */
    abstract fun transactionDao(): TransactionDao
    /** Access to categories. */
    abstract fun categoryDao(): CategoryDao
    /** Access to bank accounts. */
    abstract fun bankAccountsDao(): BankAccountDao
    /** Access to budgets. */
    abstract fun budgetDao(): BudgetDao
    /** Access to the days of each budget. */
    abstract fun budgetDayDao(): BudgetDayDao
    /** Access to the bank balance corrections. */
    abstract fun dailyBalanceDao(): BankAccountCorrectionsDao
    /** Access to the monthly budgets, bills, goals and other data of the redesign. */
    abstract fun redesignDao(): RedesignDao

    companion object {
        // below line is to create a callback for our room database.
        val prePopulateData: Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // this method is called when database is created
                // and below line is to populate our data.
                // expenses
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Bills',1,26,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('EMI',1,27,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Education',1,20,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Entertainment',1,17,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Food & Drinks',1,1,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Groceries',1,18,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Health',1,14,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Housing',1,10,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Other',1,99,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Personal',1,28,'Expense',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Transportation',1,15,'Expense',1) ")

                // income
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Awards',1,29,'Income',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Coupons',1,30,'Income',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Refunds',1,22,'Income',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Rent',1,10,'Income',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Salary',1,32,'Income',1) ")
                db.execSQL("INSERT INTO category_table(categoryName, categoryColorNumber, categoryIconNumber, categoryType,isActive) VALUES('Other',1,99,'Income',1) ")

                // payment method cash
                db.execSQL("INSERT INTO bank_accounts(initialAmount, currentAmount, bankName, accountAddedDate,accountAddedTimestamp, balanceLastUpdatedDate,balanceLastUpdatedTimeStamp,cardColorNumber,cardIconNumber,accountType,isActive) VALUES('0','0','Cash',20250101,1735689600000,20250101,1735689600000,1,25,'CASH',1) ")
            }
        }
    }
}
