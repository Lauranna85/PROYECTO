package com.club.archery.mobile.shared.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberOptionCatalogTest {

    @Test
    fun `recurve keeps only recurve subcategory choices`() {
        val values = MemberOptionCatalog.resolveBowCategories("RECURVE").map { it.value }

        assertEquals(listOf("", "OLYMPIC", "BAREBOW"), values)
        assertTrue(MemberOptionCatalog.shouldShowBowCategoryChoice("RECURVE"))
        assertEquals("", MemberOptionCatalog.normalizeBowCategory("RECURVE", "COMPOUND"))
        assertEquals("OLYMPIC", MemberOptionCatalog.normalizeBowCategory("RECURVE", "OLYMPIC"))
    }

    @Test
    fun `traditional auto-fills its own category without extra choice`() {
        val values = MemberOptionCatalog.resolveBowCategories("TRADITIONAL").map { it.value }

        assertEquals(listOf("TRADITIONAL"), values)
        assertFalse(MemberOptionCatalog.shouldShowBowCategoryChoice("TRADITIONAL"))
        assertEquals("TRADITIONAL", MemberOptionCatalog.normalizeBowCategory("TRADITIONAL", null))
    }

    @Test
    fun `compound auto-fills its own category without extra choice`() {
        val values = MemberOptionCatalog.resolveBowCategories("COMPOUND").map { it.value }

        assertEquals(listOf("COMPOUND"), values)
        assertFalse(MemberOptionCatalog.shouldShowBowCategoryChoice("COMPOUND"))
        assertEquals("COMPOUND", MemberOptionCatalog.normalizeBowCategory("COMPOUND", "OLYMPIC"))
    }
}
