package com.tide.domain.parse

import com.tide.domain.model.Source
import javax.inject.Inject

/**
 * The parser used by the capture pipeline.
 *
 * SMS source keys are `sha(sender | body | day)`. They do not use the SMS id or the exact time so a
 * message seen live and again during an inbox rescan produces the same key. The day is included so
 * two byte-identical messages on different days are not mistaken for one.
 */
class DefaultMessageParser @Inject constructor() : MessageParser {

    override fun parseSms(sender: String, body: String, receivedAt: Long, smsId: Long?): ParseResult {
        if (SenderFilter.isPersonal(sender)) return ParseResult.Ignored("personal sender")
        val text = body.trim()
        if (text.isEmpty()) return ParseResult.Ignored("empty")

        val currency = Extract.amount(text)
        val amount = currency ?: Extract.bareAmount(text)

        return when (val cls = MessageClassifier.classify(text, SenderFilter.isBankLike(sender), currency != null)) {
            is Classification.Skip -> ParseResult.Ignored(cls.reason)
            is Classification.Doubtful -> ParseResult.Unreadable(sender, receivedAt, amount)
            is Classification.Payment -> {
                if (amount == null) {
                    ParseResult.Unreadable(sender, receivedAt, null)
                } else {
                    val bank = BankParsers.detect(sender, text)
                    val merchant = BankParsers.merchant(bank, text, cls.direction)
                        ?: Extract.merchant(text, cls.direction)
                    ParseResult.Parsed(
                        ParsedTxn(
                            amountPaise = amount,
                            direction = cls.direction,
                            merchantRaw = merchant,
                            accountTail = Extract.accountTail(text),
                            refNo = Extract.ref(text),
                            occurredAt = receivedAt,
                            payMode = Extract.payMode(text),
                            source = Source.SMS,
                            sourceKey = "sms:" + Extract.sha("${sender.trim().uppercase()}|$text|${receivedAt / DAY_MS}"),
                            sender = sender,
                            originalText = text,
                        ),
                    )
                }
            }
        }
    }

    override fun parseNotification(packageName: String, title: String?, text: String?, postedAt: Long, key: String): ParseResult =
        UpiNotificationParser.parse(packageName, title, text, postedAt)

    private companion object {
        const val DAY_MS = 86_400_000L
    }
}
