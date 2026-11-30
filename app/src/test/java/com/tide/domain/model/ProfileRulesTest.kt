package com.tide.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileRulesTest {
    private val today = LocalDate.of(2026, 12, 1)

    @Test fun emptyPhoneIsFine() = assertNull(ProfileRules.phoneError(""))

    @Test fun tenDigitIndianMobileIsFine() = assertNull(ProfileRules.phoneError("9876543210"))

    @Test fun badPhonesAreRejected() {
        assertNotNull(ProfileRules.phoneError("12345"))
        assertNotNull(ProfileRules.phoneError("5876543210"))
        assertNotNull(ProfileRules.phoneError("98765432101"))
        assertNotNull(ProfileRules.phoneError("98765abcde"))
    }

    @Test fun birthDateRules() {
        assertNull(ProfileRules.birthDateError(null, today))
        assertNull(ProfileRules.birthDateError(LocalDate.of(1995, 3, 12), today))
        assertNotNull(ProfileRules.birthDateError(LocalDate.of(2027, 1, 1), today))
        assertNotNull(ProfileRules.birthDateError(LocalDate.of(1850, 1, 1), today))
    }

    @Test fun ageCountsFullYears() {
        assertEquals(30, ProfileRules.age(LocalDate.of(1996, 12, 1), today))
        assertEquals(29, ProfileRules.age(LocalDate.of(1996, 12, 2), today))
    }

    @Test fun initialsAndFirstName() {
        assertEquals("JK", ProfileRules.initials("Jay Kumar Pokar"))
        assertEquals("J", ProfileRules.initials("Jay"))
        assertEquals("T", ProfileRules.initials(""))
        assertEquals("Jay", ProfileRules.firstName("Jay Kumar"))
        assertEquals("", ProfileRules.firstName(""))
    }

    @Test fun dailyAllowanceIsOneThirtiethOfIncome() {
        assertEquals(100_000L, ProfileRules.dailyFromMonthly(3_000_000L))
    }
}
