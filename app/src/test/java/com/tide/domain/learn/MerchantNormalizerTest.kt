package com.tide.domain.learn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MerchantNormalizerTest {
    private val n = MerchantNormalizer()

    @Test fun stripsOrderSuffixDigits() = assertEquals("swiggy", n.normalize("SWIGGY*8812"))
    @Test fun stripsCityWords() = assertEquals("swiggy", n.normalize("Swiggy Bangalore"))
    @Test fun stripsOrderWord() = assertEquals("zomato", n.normalize("ZOMATO ORDER"))
    @Test fun stripsPayWord() = assertEquals("bigbasket", n.normalize("BIGBASKET*PAY"))
    @Test fun stripsCountryWord() = assertEquals("uber", n.normalize("UBER INDIA"))
    @Test fun stripsDotCom() = assertEquals("netflix", n.normalize("NETFLIX.COM"))
    @Test fun numericVpaIsUnknown() = assertEquals("unknown upi", n.normalize("98xxxxxx21@ybl"))
    @Test fun namedVpaUsesLocalPart() = assertEquals("rahul sharma", n.normalize("rahul.sharma@okaxis"))
    @Test fun nullAndBlankAreEmpty() {
        assertEquals("", n.normalize(null))
        assertEquals("", n.normalize("   "))
    }

    @Test fun keepsAtMostThreeWords() {
        assertEquals("third wave coffee", n.normalize("Third Wave Coffee Roasters Koramangala"))
    }

    @Test fun displayIsTidy() {
        assertEquals("Swiggy", n.display("SWIGGY*8812"))
        assertEquals("BigBasket", n.display("BIGBASKET*PAY"))
        assertEquals("Metro Card", n.display("METRO CARD"))
        assertEquals("Unknown UPI", n.display("98xxxxxx21@ybl"))
        assertEquals("Ramesh Kirana", n.display("ramesh.kirana@okhdfc"))
        assertEquals("Unknown payee", n.display(null))
    }

    @Test fun seedDictionaryIsLargeAndCoversAllCategories() {
        assertTrue(SeedMerchants.map.size >= 80)
        assertEquals(
            setOf("Food", "Transport", "Groceries", "Bills", "Shopping", "Fun", "Health"),
            SeedMerchants.map.values.toSet(),
        )
    }

    @Test fun seedLookupExactAndPrefix() {
        assertEquals("Food", SeedMerchants.lookup("zomato"))
        assertEquals("Food", SeedMerchants.lookup("zomato gold"))
        assertNull(SeedMerchants.lookup("mystery shop"))
        assertNull(SeedMerchants.lookup(""))
    }
}
