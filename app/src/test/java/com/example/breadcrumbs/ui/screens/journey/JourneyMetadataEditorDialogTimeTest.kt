package com.example.breadcrumbs.ui.screens.journey

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class JourneyMetadataEditorDialogTimeTest {

    @Test
    fun formatForSupabaseTimestamp_epochZero_isUtcFormatted() {
        val formatted = formatForSupabaseTimestamp(0L)

        assertEquals("1970-01-01 00:00:00+00", formatted)
    }

    @Test
    fun parseMetadataTimeOrNow_parsesSupabaseTimestamp() {
        val parsed = parseMetadataTimeOrNow("2026-03-01 09:00:00+00")

        assertEquals("2026-03-01 09:00:00+00", formatForSupabaseTimestamp(parsed))
    }

    @Test
    fun parseMetadataTimeOrNow_parsesLegacyDateAsMidnightUtc() {
        val parsed = parseMetadataTimeOrNow("2026-03-01")

        assertEquals("2026-03-01 00:00:00+00", formatForSupabaseTimestamp(parsed))
    }

    @Test
    fun parseMetadataTimeOrNow_blank_returnsCurrentTimeWithinBounds() {
        val before = System.currentTimeMillis()
        val parsed = parseMetadataTimeOrNow("   ")
        val after = System.currentTimeMillis()

        assertTrue(parsed in before..after)
    }

    @Test
    fun parseMetadataTimeOrNow_invalid_returnsCurrentTimeWithinBounds() {
        val before = System.currentTimeMillis()
        val parsed = parseMetadataTimeOrNow("not-a-date")
        val after = System.currentTimeMillis()

        assertTrue(parsed in before..after)
    }
}

