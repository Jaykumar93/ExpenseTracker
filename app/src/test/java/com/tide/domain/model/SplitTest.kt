package com.tide.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SplitTest {
    @Test fun oneOrZeroPeopleMeansNoSplit() {
        assertNull(Split.equalShare(400_000, 1))
        assertNull(Split.equalShare(400_000, 0))
    }

    @Test fun dinnerForFourCountsOneQuarter() {
        assertEquals(100_000L, Split.equalShare(400_000, 4))
    }

    @Test fun shareRoundsDownSoOwedIsNeverShort() {
        val share = Split.equalShare(10_000, 3)!!
        assertEquals(3_333L, share)
        assertEquals(6_667L, 10_000 - share)
    }

    @Test fun noAmountMeansNoShare() {
        assertNull(Split.equalShare(0, 4))
    }

    @Test fun validShareMustBeBetweenNothingAndTheWhole() {
        assertNull(Split.validShare(10_000, null))
        assertNull(Split.validShare(10_000, 0))
        assertNull(Split.validShare(10_000, 10_000))
        assertNull(Split.validShare(10_000, 12_000))
        assertEquals(2_500L, Split.validShare(10_000, 2_500))
    }
}
