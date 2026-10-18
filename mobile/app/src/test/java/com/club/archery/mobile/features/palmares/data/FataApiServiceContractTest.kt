package com.club.archery.mobile.features.palmares.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Query

class FataApiServiceContractTest {

    @Test
    fun `athlete search uses dedicated search endpoint instead of latest ranking path`() {
        val method = FataApiService::class.java.getMethod(
            "searchLatestRankingByAthlete",
            String::class.java,
            String::class.java
        )

        val get = method.getAnnotation(GET::class.java)
        val queryNames = method.parameterAnnotations.map { annotations ->
            annotations.filterIsInstance<Query>().single().value
        }

        assertEquals("fata/rankings/search", get.value)
        assertEquals(listOf("sourceCode", "q"), queryNames)
        assertFalse(get.value.contains("latest"))
    }
}
