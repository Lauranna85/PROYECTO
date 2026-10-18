package com.club.archery.mobile.features.classes.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CreateClassFormStateTest {

    @Test
    fun `recurve keeps explicit bow category and trims notes`() {
        val request = CreateClassFormState(
            classDate = "2026-07-21",
            timeSlot = "AFTERNOON",
            bowType = "RECURVE",
            bowCategory = "BAREBOW",
            notes = "  Técnica y postura  "
        ).toRequest()

        assertEquals("2026-07-21", request.classDate)
        assertEquals("AFTERNOON", request.timeSlot)
        assertEquals("RECURVE", request.bowType)
        assertEquals("BAREBOW", request.bowCategory)
        assertEquals("Técnica y postura", request.notes)
    }

    @Test
    fun `non recurve auto normalizes bow category and clears blank notes`() {
        val request = CreateClassFormState(
            classDate = "2026-07-21",
            bowType = "TRADITIONAL",
            bowCategory = "OLYMPIC",
            notes = "   "
        ).toRequest()

        assertEquals("TRADITIONAL", request.bowCategory)
        assertNull(request.notes)
    }
}
