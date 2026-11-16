package com.islamsenegal.platform

import kotlin.test.Test
import kotlin.test.assertEquals

class StoreReviewPolicyTest {
    @Test
    fun asksOnTheThirdFavouriteOnly() {
        val decisions = (1..5).map { StoreReviewPolicy.shouldRequest(favoritesAdded = it, alreadyAsked = false) }

        assertEquals(listOf(false, false, true, true, true), decisions)
    }

    @Test
    fun neverAsksTwice() {
        assertEquals(false, StoreReviewPolicy.shouldRequest(favoritesAdded = 3, alreadyAsked = true))
        assertEquals(false, StoreReviewPolicy.shouldRequest(favoritesAdded = 40, alreadyAsked = true))
    }
}
