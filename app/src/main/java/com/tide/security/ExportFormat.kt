package com.tide.security

import com.tide.domain.model.Txn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Pure formatting for exports. No Android classes, so it is unit-tested on the JVM.
 * Raw SMS text ([Txn.originalText]) is never written.
 */
internal object ExportFormat {
    const val SCHEMA_VERSION = 1

    val CSV_HEADER: List<String> = listOf(
        "date", "direction", "amount_rupees", "merchant", "category", "status", "note",
        "pay_mode", "account_tail", "reference", "from_sms", "from_notification", "excluded_from_allowance",
    )

    private const val CRLF = "\r\n"

    fun csv(txns: List<Txn>, zone: ZoneId = ZoneId.systemDefault()): String {
        val sb = StringBuilder()
        sb.append(CSV_HEADER.joinToString(",")).append(CRLF)
        for (t in txns) {
            val cells = listOf(
                cell(isoDate(t.occurredAt, zone)),
                cell(t.direction.name),
                cell(rupees(t.amountPaise)),
                textCell(t.merchant),
                textCell(t.category ?: t.guessCategory.orEmpty()),
                cell(t.status.name),
                textCell(t.note),
                cell(t.payMode.name),
                cell(t.accountTail.orEmpty()),
                cell(t.refNo.orEmpty()),
                cell(t.hasSms.toString()),
                cell(t.hasNotification.toString()),
                cell(t.excludeFromAllowance.toString()),
            )
            sb.append(cells.joinToString(",")).append(CRLF)
        }
        return sb.toString()
    }

    fun json(txns: List<Txn>, exportedAtMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val root = buildJsonObject {
            put("app", "Tide")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", isoDate(exportedAtMillis, zone))
            put("currency", "INR")
            put("count", txns.size)
            putJsonArray("transactions") {
                for (t in txns) {
                    add(
                        buildJsonObject {
                            put("id", t.id)
                            put("occurredAt", isoDate(t.occurredAt, zone))
                            put("occurredAtEpochMs", t.occurredAt)
                            put("direction", t.direction.name)
                            put("amountPaise", t.amountPaise)
                            put("merchant", t.merchant)
                            put("rawMerchant", t.rawMerchant)
                            put("category", t.category)
                            put("guessCategory", t.guessCategory)
                            put("status", t.status.name)
                            put("taggedBy", t.taggedBy.name)
                            put("confidence", t.confidence)
                            put("note", t.note)
                            put("payMode", t.payMode.name)
                            put("accountTail", t.accountTail)
                            put("refNo", t.refNo)
                            put("hasSms", t.hasSms)
                            put("hasNotification", t.hasNotification)
                            put("excludeFromAllowance", t.excludeFromAllowance)
                            put("sharePaise", t.sharePaise)
                            put("owedSettled", t.owedSettled)
                            put("spreadStartEpochMs", t.spreadStartMillis)
                            put("spreadDays", t.spreadDays)
                        },
                    )
                }
            }
        }
        return PRETTY.encodeToString(JsonElement.serializer(), root)
    }

    private val PRETTY = Json { prettyPrint = true }

    /** ISO 8601 with offset, to the second, for example 2026-11-23T13:14:00+05:30. */
    fun isoDate(millis: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(millis).atZone(zone).truncatedTo(ChronoUnit.SECONDS)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    /** Whole rupees with two decimals, for example 142.00. Money stays integer paise until here. */
    fun rupees(paise: Long): String {
        val abs = kotlin.math.abs(paise)
        val sign = if (paise < 0) "-" else ""
        return sign + (abs / 100) + "." + (abs % 100).toString().padStart(2, '0')
    }

    /** Escapes a value for CSV: quotes when it holds a comma, quote or line break; doubles inner quotes. */
    fun cell(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    /**
     * Free text from SMS or the user. A leading = + - @ tab or CR can be run as a formula by
     * spreadsheet apps, so such values get a leading apostrophe before escaping.
     */
    fun textCell(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in FORMULA_STARTS) "'$value" else value
        return cell(safe)
    }

    private val FORMULA_STARTS = setOf('=', '+', '-', '@', '\t', '\r')
}
