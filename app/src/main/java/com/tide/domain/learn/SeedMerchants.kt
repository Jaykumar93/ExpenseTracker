package com.tide.domain.learn

/** Starter dictionary so day one already has sensible guesses. Keys are normalized merchant names. */
object SeedMerchants {
    val map: Map<String, String> = buildMap {
        fun cat(category: String, vararg names: String) = names.forEach { this[it] = category }

        cat(
            "Food", "swiggy", "zomato", "dominos", "dominos pizza", "pizza hut", "mcdonalds", "kfc", "burger king",
            "subway", "starbucks", "chai point", "chaayos", "blue tokai", "third wave coffee", "cafe coffee day",
            "ccd", "haldirams", "box8", "faasos", "behrouz", "barbeque nation", "wow momo", "theobroma",
            "baskin robbins", "naturals", "freshmenu", "eatsure", "eatfit", "burger singh", "biryani by kilo",
        )
        cat(
            "Groceries", "bigbasket", "bb daily", "blinkit", "zepto", "instamart", "swiggy instamart", "dmart",
            "avenue supermarts", "reliance fresh", "reliance smart", "more retail", "natures basket", "nature s basket",
            "jiomart", "licious", "freshtohome", "milkbasket", "country delight", "star bazaar", "spencers",
            "big bazaar", "lulus", "dunzo",
        )
        cat(
            "Transport", "uber", "ola", "rapido", "metro card", "bmrcl", "dmrc", "delhi metro", "namma metro",
            "irctc", "redbus", "abhibus", "indian oil", "iocl", "hp petrol", "bharat petroleum", "bpcl", "hpcl",
            "shell", "fastag", "paytm fastag", "yulu", "bounce", "makemytrip", "ixigo", "indigo", "air india",
        )
        cat(
            "Bills", "netflix", "amazon prime", "hotstar", "disney hotstar", "spotify", "youtube premium", "jio",
            "airtel", "vodafone", "vi", "bsnl", "tata play", "tata sky", "act fibernet", "bescom", "bbmp", "tneb",
            "mahadiscom", "adani electricity", "tata power", "indane", "hp gas", "bharat gas", "lic", "hdfc life",
            "icici prudential", "policybazaar", "cred", "nobroker", "google play", "apple", "microsoft", "jiosaavn",
            "sonyliv", "zee5", "linkedin",
        )
        cat(
            "Shopping", "amazon", "flipkart", "myntra", "ajio", "nykaa", "meesho", "reliance trends", "zara",
            "decathlon", "ikea", "croma", "reliance digital", "tata cliq", "lenskart", "pepperfry", "firstcry",
            "h m", "westside", "lifestyle", "shoppers stop",
        )
        cat(
            "Fun", "bookmyshow", "pvr", "inox", "pvr inox", "steam", "playstation", "dream11", "wonderla",
            "imagica", "audible", "kindle",
        )
        cat(
            "Health", "apollo", "apollo pharmacy", "pharmeasy", "1mg", "tata 1mg", "netmeds", "medplus", "practo",
            "cult fit", "cult", "healthkart", "fortis", "manipal", "dr lal pathlabs", "thyrocare", "max healthcare",
        )
    }

    /** Exact match first, then "<seed key> ..." prefix match (for example "swiggy order" is "swiggy"). */
    fun lookup(normalized: String): String? {
        if (normalized.isEmpty()) return null
        map[normalized]?.let { return it }
        val hit = map.keys.filter { normalized.startsWith("$it ") }.maxByOrNull { it.length }
        return hit?.let { map[it] }
    }
}
