package com.roaa.expensetracker.redesign.system

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.roaa.expensetracker.database.relations.TransactionWithDetails
import com.roaa.expensetracker.redesign.data.isExpense
import com.roaa.expensetracker.redesign.data.toDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** Text of a spreadsheet file. It starts with a mark that makes Excel read ₹ and other scripts correctly. */
fun toCsv(list: List<TransactionWithDetails>): String = buildString {
    append('\uFEFF').append("Date,Type,Category,Amount,Account,Note\r\n")
    list.forEach {
        val t = it.transaction
        listOf(
            t.dateWithTime.toDateTime().toLocalDate().toString(), if (it.isExpense) "Expense" else "Income",
            it.category.categoryName, t.amount.toPlainString(), it.BankAccount.bankName, t.note
        ).joinTo(this, ",", transform = ::csvCell)
        append("\r\n")
    }
}

private fun csvCell(text: String): String {
    // A spreadsheet runs text that starts with one of these as a formula
    val safe = if (text.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$text" else text
    return if (safe.any { it in ",\"\n\r" }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}

/** Writes [list] to a file and opens the share sheet. */
suspend fun shareCsv(context: Context, list: List<TransactionWithDetails>) {
    val file = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "exports").apply { deleteRecursively(); mkdirs() }
        File(folder, "expenses-${LocalDate.now()}.csv").apply { writeText(toCsv(list)) }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Export to a spreadsheet"))
}
