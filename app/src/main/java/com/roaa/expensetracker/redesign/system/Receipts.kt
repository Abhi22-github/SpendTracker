package com.roaa.expensetracker.redesign.system

import android.content.Context
import android.net.Uri
import com.roaa.expensetracker.redesign.data.TransactionExtra
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private fun receiptFolder(context: Context) = File(context.filesDir, "receipts").apply { mkdirs() }

/** Copies a picked photo into the app's own storage and returns its path. */
suspend fun saveReceipt(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    val file = File(receiptFolder(context), UUID.randomUUID().toString())
    runCatching { context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use(input::copyTo) } }
        .onFailure { file.delete() }.map { file.path }.getOrNull()
}

/** Removes photos whose transaction was deleted. Runs at startup, when an undo is no longer possible. */
suspend fun deleteUnusedReceipts(context: Context, extras: Collection<TransactionExtra>) = withContext(Dispatchers.IO) {
    val used = extras.mapNotNull { it.receiptPath }.toSet()
    receiptFolder(context).listFiles().orEmpty().filter { it.path !in used }.forEach { it.delete() }
}
