package com.club.archery.mobile.features.palmares.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PalmaresSearchPolicyTest {

    @Test
    fun `search stays source first when no source is selected`() {
        val request = PalmaresSearchPolicy.buildSearchRequest(
            selectedSourceCode = null,
            rankingSearchQuery = "Lucia Perez"
        )

        assertNull(request)
    }

    @Test
    fun `blank search does not build a broad ranking request`() {
        val request = PalmaresSearchPolicy.buildSearchRequest(
            selectedSourceCode = "fata-2026",
            rankingSearchQuery = "   "
        )

        assertNull(request)
    }

    @Test
    fun `search request keeps athlete search query on selected source`() {
        val request = PalmaresSearchPolicy.buildSearchRequest(
            selectedSourceCode = "fata-2026",
            rankingSearchQuery = "  Lucia Perez  "
        )

        assertEquals(PalmaresSearchRequest("fata-2026", "Lucia Perez"), request)
    }
}
