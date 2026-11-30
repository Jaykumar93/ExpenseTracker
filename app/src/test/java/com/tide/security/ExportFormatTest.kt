package com.tide.security

import com.tide.domain.model.Direction
import com.tide.domain.model.PayMode
import com.tide.domain.model.TaggedBy
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ExportFormatTest {

    private val utc = ZoneOffset.UTC
    // 2026-11-23T07:44:00Z
    private val at = 1_795_419_840_000L

    private fun txn(
        id: Long = 1,
        amountPaise: Long = 14_200,
        merchant: String = "Swiggy",
        category: String? = "Food",
        note: String = "",
        original: String? = "HDFC Bank: Rs.142.00 debited ... Ref 619520014",
    ) = Txn(
        id = id, amountPaise = amountPaise, direction = Direction.DEBIT, merchant = merchant,
        rawMerchant = "SWIGGY*8812", category = category, guessCategory = null, confidence = 100,
        status = TxnStatus.OK, taggedBy = TaggedBy.USER, occurredAt = at, accountTail = "4821",
        refNo = "619520014", payMode = PayMode.UPI, note = note, excludeFromAllowance = false,
        hasSms = true, hasNotification = false, originalText = original,
    )

    @Test
    fun rupeesFormatsPaiseWithTwoDecimals() {
        assertEquals("142.00", ExportFormat.rupees(14_200))
        assertEquals("0.05", ExportFormat.rupees(5))
        assertEquals("1234.50", ExportFormat.rupees(123_450))
        assertEquals("-3.07", ExportFormat.rupees(-307))
    }

    @Test
    fun cellQuotesOnlyWhenNeeded() {
        assertEquals("plain", ExportFormat.cell("plain"))
        assertEquals("\"a,b\"", ExportFormat.cell("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", ExportFormat.cell("say \"hi\""))
        assertEquals("\"line1\nline2\"", ExportFormat.cell("line1\nline2"))
    }

    @Test
    fun textCellNeutralisesFormulaStarts() {
        assertEquals("'=SUM(A1)", ExportFormat.textCell("=SUM(A1)"))
        assertEquals("'+91 98", ExportFormat.textCell("+91 98"))
        assertEquals("'-5", ExportFormat.textCell("-5"))
        assertEquals("'@home", ExportFormat.textCell("@home"))
        assertEquals("Swiggy", ExportFormat.textCell("Swiggy"))
        assertEquals("\"'=1,2\"", ExportFormat.textCell("=1,2"))
    }

    @Test
    fun csvHasHeaderAndOneLinePerPayment() {
        val csv = ExportFormat.csv(listOf(txn(), txn(id = 2, merchant = "Zomato, Ltd")), utc)
        val lines = csv.split("\r\n").filter { it.isNotEmpty() }
        assertEquals(3, lines.size)
        assertEquals(ExportFormat.CSV_HEADER.joinToString(","), lines[0])
        assertTrue(lines[1].startsWith("2026-11-23T07:44:00Z,DEBIT,142.00,Swiggy,Food,OK,"))
        assertTrue(lines[2].contains("\"Zomato, Ltd\""))
        assertTrue(csv.endsWith("\r\n"))
    }

    @Test
    fun csvNeverIncludesOriginalSmsText() {
        val csv = ExportFormat.csv(listOf(txn()), utc)
        assertFalse(csv.contains("debited"))
        assertFalse(csv.contains("HDFC Bank"))
    }

    @Test
    fun csvUsesGuessWhenNotTagged() {
        val t = txn(category = null).copy(guessCategory = "Health", status = TxnStatus.GUESS)
        val line = ExportFormat.csv(listOf(t), utc).split("\r\n")[1]
        assertTrue(line.contains(",Health,GUESS,"))
    }

    @Test
    fun jsonHasVersionedShape() {
        val text = ExportFormat.json(listOf(txn(), txn(id = 2, category = null)), exportedAtMillis = at, zone = utc)
        val root = Json.parseToJsonElement(text).jsonObject
        assertEquals("Tide", root["app"]!!.jsonPrimitive.content)
        assertEquals(ExportFormat.SCHEMA_VERSION, root["schemaVersion"]!!.jsonPrimitive.int)
        assertEquals("INR", root["currency"]!!.jsonPrimitive.content)
        assertEquals(2, root["count"]!!.jsonPrimitive.int)
        val items = root["transactions"]!!.jsonArray
        assertEquals(2, items.size)
        val first = items[0].jsonObject
        assertEquals(1L, first["id"]!!.jsonPrimitive.long)
        assertEquals(14_200L, first["amountPaise"]!!.jsonPrimitive.long)
        assertEquals("Swiggy", first["merchant"]!!.jsonPrimitive.content)
        assertEquals("2026-11-23T07:44:00Z", first["occurredAt"]!!.jsonPrimitive.content)
        assertTrue(first["hasSms"]!!.jsonPrimitive.boolean)
        assertEquals(JsonNull, items[1].jsonObject["category"])
    }

    @Test
    fun jsonNeverIncludesOriginalSmsText() {
        val text = ExportFormat.json(listOf(txn()), exportedAtMillis = at, zone = utc)
        assertFalse(text.contains("originalText"))
        assertFalse(text.contains("debited"))
    }

    @Test
    fun emptyExportsAreValid() {
        val csv = ExportFormat.csv(emptyList(), utc)
        assertEquals(ExportFormat.CSV_HEADER.joinToString(",") + "\r\n", csv)
        val root = Json.parseToJsonElement(ExportFormat.json(emptyList(), at, utc)).jsonObject
        assertEquals(0, root["count"]!!.jsonPrimitive.int)
        assertEquals(0, root["transactions"]!!.jsonArray.size)
    }
}
