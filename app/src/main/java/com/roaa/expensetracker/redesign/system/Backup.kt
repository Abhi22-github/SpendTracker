package com.roaa.expensetracker.redesign.system

import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.room.withTransaction
import com.roaa.expensetracker.database.AppDatabase
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.redesign.data.LAST_BACKUP
import com.roaa.expensetracker.redesign.data.MONTH_START_DAY
import com.roaa.expensetracker.redesign.data.OLD_BUDGET_CONVERTED
import com.roaa.expensetracker.redesign.data.SUGGEST_CATEGORY
import com.roaa.expensetracker.utilities.preferenceManger.IS_ONBOARDING_COMPLETED
import com.roaa.expensetracker.utilities.preferenceManger.PreferenceManager
import com.roaa.expensetracker.utilities.preferenceManger.THEME_MODE
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject

enum class RestoreResult { DONE, WRONG_PASSWORD, NEWER_VERSION, NOT_A_BACKUP }

/**
 * Writes everything to one file that only opens with the password, and reads it back. Text of bank messages
 * and receipt photos are left out.
 */
class Backup @Inject constructor(
    private val db: AppDatabase, private val prefs: PreferenceManager, @ApplicationContext private val context: Context
) {
    suspend fun write(uri: Uri, password: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = encrypt(export().toString().toByteArray(), password)
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
            prefs.saveLongValue(System.currentTimeMillis(), LAST_BACKUP)
        }.isSuccess
    }

    /** Replaces everything in the app. Nothing changes unless the whole file could be read. */
    suspend fun restore(uri: Uri, password: String): RestoreResult = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            if (bytes.size < HEADER.size + SALT_BYTES + IV_BYTES || !bytes.copyOf(HEADER.size).contentEquals(HEADER)) {
                return@withContext RestoreResult.NOT_A_BACKUP
            }
            val json = JSONObject(String(decrypt(bytes, password)))
            if (json.getInt("version") > db.openHelper.readableDatabase.version) return@withContext RestoreResult.NEWER_VERSION
            import(json)
            RestoreResult.DONE
        } catch (_: AEADBadTagException) {
            RestoreResult.WRONG_PASSWORD
        } catch (_: Exception) {
            RestoreResult.NOT_A_BACKUP
        }
    }

    private suspend fun export(): JSONObject = db.withTransaction {
        val sql = db.openHelper.writableDatabase
        val tables = JSONObject()
        tableNames().forEach { table ->
            sql.query("SELECT * FROM `$table`").use { rows ->
                val list = JSONArray()
                while (rows.moveToNext()) list.put(rows.toJson())
                tables.put(table, list)
            }
        }
        JSONObject().put("version", sql.version).put("tables", tables)
    }.apply {
        val currency = prefs.getCurrency().first()
        put("settings", JSONObject()
            .put("country", currency.countryName).put("code", currency.currencyCode).put("name", currency.currencyDisplayName)
            .put("symbol", currency.currencySymbol).put("flag", currency.flag)
            .put("theme", prefs.getThemeValue(THEME_MODE).first()).put("monthStart", prefs.getLongValue(MONTH_START_DAY).first())
            .put("suggestCategory", prefs.getBooleanValue(SUGGEST_CATEGORY, default = true).first()))
    }

    private suspend fun import(json: JSONObject) {
        val tables = json.getJSONObject("tables")
        db.withTransaction {
            val sql = db.openHelper.writableDatabase
            // Rows that point to each other are checked at the end instead of one by one
            sql.execSQL("PRAGMA defer_foreign_keys = ON")
            (tableNames() + PENDING).forEach { sql.execSQL("DELETE FROM `$it`") }
            tableNames().forEach { table ->
                val rows = tables.optJSONArray(table) ?: return@forEach
                val known = sql.query("SELECT * FROM `$table` LIMIT 0").use { it.columnNames.toSet() }
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    val columns = row.keys().asSequence().filter { it in known }.toList()
                    val values = columns.map { name -> row.get(name).takeUnless { it == JSONObject.NULL } }
                    sql.execSQL(
                        "INSERT INTO `$table` (${columns.joinToString { "`$it`" }}) VALUES (${columns.joinToString { "?" }})", values.toTypedArray()
                    )
                }
            }
        }
        json.getJSONObject("settings").run {
            prefs.setCurrency(CurrencyClass(getString("country"), getString("code"), getString("name"), getString("symbol"), getString("flag")))
            prefs.saveThemeValue(getString("theme"), THEME_MODE)
            prefs.saveLongValue(getLong("monthStart"), MONTH_START_DAY)
            prefs.saveBooleanValue(optBoolean("suggestCategory", true), SUGGEST_CATEGORY)
        }
        prefs.saveBooleanValue(true, OLD_BUDGET_CONVERTED)
        prefs.saveBooleanValue(true, IS_ONBOARDING_COMPLETED)
    }

    private fun tableNames(): List<String> = db.openHelper.writableDatabase.query(
        "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'room_%' " +
            "AND name NOT IN ('android_metadata', '$PENDING')"
    ).use { generateSequence { if (it.moveToNext()) it.getString(0) else null }.toList() }

    private fun Cursor.toJson() = JSONObject().also { row ->
        columnNames.forEachIndexed { i, name ->
            val value: Any? = when (getType(i)) {
                Cursor.FIELD_TYPE_INTEGER -> getLong(i)
                Cursor.FIELD_TYPE_FLOAT -> getDouble(i)
                Cursor.FIELD_TYPE_NULL -> null
                else -> getString(i)
            }
            row.put(name, if (name == RECEIPT_COLUMN) JSONObject.NULL else value ?: JSONObject.NULL)
        }
    }

    private fun encrypt(data: ByteArray, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        return HEADER + salt + iv + cipher(Cipher.ENCRYPT_MODE, password, salt, iv).doFinal(data)
    }

    private fun decrypt(file: ByteArray, password: String): ByteArray {
        val buffer = ByteBuffer.wrap(file).apply { position(HEADER.size) }
        val salt = ByteArray(SALT_BYTES).also { buffer.get(it) }
        val iv = ByteArray(IV_BYTES).also { buffer.get(it) }
        val data = ByteArray(buffer.remaining()).also { buffer.get(it) }
        return cipher(Cipher.DECRYPT_MODE, password, salt, iv).doFinal(data)
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray): Cipher {
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(password.toCharArray(), salt, ROUNDS, KEY_BITS))
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, SecretKeySpec(key.encoded, "AES"), GCMParameterSpec(TAG_BITS, iv)) }
    }

    companion object {
        const val MIN_PASSWORD = 6
        private val HEADER = "ETBACKUP1".toByteArray()
        private const val PENDING = "pending_expense"
        private const val RECEIPT_COLUMN = "receiptPath"
        private const val SALT_BYTES = 16
        private const val IV_BYTES = 12
        private const val KEY_BITS = 256
        private const val TAG_BITS = 128
        private const val ROUNDS = 210_000
    }
}
