package com.roaa.expensetracker.model

import androidx.datastore.core.CorruptionException
import com.roaa.expensetracker.assertAmount
import com.roaa.expensetracker.bank
import com.roaa.expensetracker.database.databaseUtils.RoomConverters
import com.roaa.expensetracker.model.uiDataModels.CurrencyClass
import com.roaa.expensetracker.model.uiDataModels.CurrencyClassSerializer
import com.roaa.expensetracker.utilities.utilityModalClass.defaultCurrency
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.math.BigDecimal

class SerializationTest {
    @Test
    fun `bank account round trip keeps exact amounts`() = runBlocking {
        val original = bank(amount = "1234567.89")
        val out = ByteArrayOutputStream()
        BankAccountsSerializer.writeTo(original, out)
        assertEquals(original, BankAccountsSerializer.readFrom(out.toByteArray().inputStream()))
        assertEquals("Cash", BankAccountsSerializer.defaultValue.bankName)
    }

    @Test
    fun `currency round trip`() = runBlocking {
        val original = CurrencyClass("Japan", "JPY", "Yen", "¥", "🇯🇵")
        val out = ByteArrayOutputStream()
        CurrencyClassSerializer.writeTo(original, out)
        assertEquals(original, CurrencyClassSerializer.readFrom(out.toByteArray().inputStream()))
        assertEquals(defaultCurrency, CurrencyClassSerializer.defaultValue)
    }

    @Test
    fun `corrupt files are reported as corruption`() {
        assertThrows(CorruptionException::class.java) {
            runBlocking { BankAccountsSerializer.readFrom("{oops".byteInputStream()) }
        }
        assertThrows(CorruptionException::class.java) {
            runBlocking { CurrencyClassSerializer.readFrom("{oops".byteInputStream()) }
        }
    }

    @Test
    fun `room converters`() {
        val converters = RoomConverters()
        assertEquals("10.50", converters.bigDecimalToString(BigDecimal("10.50")))
        assertEquals("0", converters.bigDecimalToString(null))
        assertAmount("10.5", converters.stringToBigDecimal("10.50"))
        assertAmount("0", converters.stringToBigDecimal(null))
        assertAmount("0", converters.stringToBigDecimal(""))
    }
}
