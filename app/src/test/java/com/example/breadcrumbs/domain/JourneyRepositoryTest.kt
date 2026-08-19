package com.example.breadcrumbs.domain

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class JourneyRepositoryTest {

    @Test
    fun resolveCapturedAtEpochs_interpolatesMissingTimestampsBetweenKnownNeighbors() {
        val resolved = JourneyRepositorySupport.resolveCapturedAtEpochs(
            rawEpochs = listOf(1_000L, null, null, 4_000L),
            fallbackBase = 500L,
        )

        assertEquals(listOf(1_000L, 2_000L, 3_000L, 4_000L), resolved)
    }

    @Test
    fun resolveCapturedAtEpochs_backfillsFromNextKnownTimestamp_whenLeadingValuesAreMissing() {
        val resolved = JourneyRepositorySupport.resolveCapturedAtEpochs(
            rawEpochs = listOf(null, null, 4_000L),
            fallbackBase = 500L,
        )

        assertEquals(listOf(2_000L, 3_000L, 4_000L), resolved)
    }

    @Test
    fun resolveCapturedAtEpochs_usesFallbackSequence_whenAllValuesAreMissing() {
        val resolved = JourneyRepositorySupport.resolveCapturedAtEpochs(
            rawEpochs = listOf(null, null, null),
            fallbackBase = 10_000L,
        )

        assertEquals(listOf(10_000L, 11_000L, 12_000L), resolved)
    }

    @Test
    fun normalizeCountryCodes_trimsUppercasesDeduplicatesAndSorts() {
        val normalized = JourneyRepositorySupport.normalizeCountryCodes(
            listOf(" fr", "ca", "FR", "us", "too-long", " "),
        )

        assertEquals(listOf("CA", "FR", "US"), normalized)
    }

    @Test
    fun geographyPoint_formatsPostgisPointWithStablePrecision() {
        val point = JourneyRepositorySupport.geographyPoint(2.2945, 48.8584)

        assertEquals("SRID=4326;POINT(2.29450000 48.85840000)", point)
    }

    @Test
    fun parseLocation_readsGeoJsonCoordinates() {
        val location = Json.parseToJsonElement("""{"type":"Point","coordinates":[2.2945,48.8584]}""")

        val parsed = JourneyRepositorySupport.parseLocation(location)

        assertEquals(48.8584 to 2.2945, parsed)
    }

    @Test
    fun parseLocation_readsServerPointTextWithSridPrefix() {
        val location = Json.parseToJsonElement("\"SRID=4326;POINT(2.29450000 48.85840000)\"")

        val parsed = JourneyRepositorySupport.parseLocation(location)

        assertEquals(48.8584 to 2.2945, parsed)
    }
}
