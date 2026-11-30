package com.tide.domain.learn

import javax.inject.Inject

/** Turns messy merchant text ("SWIGGY*8812", "Swiggy Bangalore") into one stable name. */
class MerchantNormalizer @Inject constructor() {

    private val noise = setOf(
        "pvt", "ltd", "limited", "india", "private", "pay", "payment", "payments", "order", "orders", "com", "in",
        "upi", "bangalore", "bengaluru", "mumbai", "delhi", "hyderabad", "pune", "chennai", "kolkata", "store",
        "stores", "online", "services", "service", "technologies", "tech", "retail", "ecom", "bank",
    )

    private val displayOverrides = mapOf(
        "bigbasket" to "BigBasket", "irctc" to "IRCTC", "dmart" to "DMart", "bb daily" to "BB Daily",
        "kfc" to "KFC", "pvr" to "PVR", "lic" to "LIC", "iocl" to "IOCL", "bpcl" to "BPCL", "hpcl" to "HPCL",
        "jiomart" to "JioMart", "phonepe" to "PhonePe", "1mg" to "1mg", "ccd" to "CCD", "bmrcl" to "BMRCL",
        "dmrc" to "DMRC", "ikea" to "IKEA", "zee5" to "ZEE5", "sonyliv" to "SonyLIV", "bookmyshow" to "BookMyShow",
        "makemytrip" to "MakeMyTrip", "redbus" to "redBus", "mcdonalds" to "McDonald's", "swiggy instamart" to "Swiggy Instamart",
        "cult fit" to "Cult.fit", "tata 1mg" to "Tata 1mg", "unknown upi" to "Unknown UPI",
    )

    /** Stable lowercase key. Empty string when there is nothing usable. */
    fun normalize(raw: String?): String {
        val r = raw?.trim().orEmpty()
        if (r.isEmpty()) return ""
        var s = r.lowercase()
        if (s.contains('@')) {
            val local = s.substringBefore('@')
            val digits = local.count { it.isDigit() }
            val letters = local.count { it.isLetter() && it != 'x' }
            if (letters < 3 || digits >= local.length / 2) return "unknown upi"
            s = local.replace('.', ' ').replace('_', ' ').replace('-', ' ')
        }
        val tokens = s.split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
            .filter { t -> !(t.all { it.isDigit() } || t.count { it.isDigit() } >= 3) }
            .filter { it !in noise }
        return tokens.take(3).joinToString(" ")
    }

    /** Clean name for showing to the user, for example "Swiggy". */
    fun display(raw: String?): String {
        if (raw.isNullOrBlank()) return "Unknown payee"
        val key = normalize(raw)
        if (key.isEmpty()) return raw.trim().replaceFirstChar { it.uppercase() }
        displayOverrides[key]?.let { return it }
        return key.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
    }
}
