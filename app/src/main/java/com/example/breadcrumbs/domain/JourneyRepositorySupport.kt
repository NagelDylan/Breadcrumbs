package com.example.breadcrumbs.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

internal object JourneyRepositorySupport {
    fun resolveCapturedAtEpochs(
        rawEpochs: List<Long?>,
        fallbackBase: Long = System.currentTimeMillis() - rawEpochs.size * 1000L,
    ): List<Long> {
        if (rawEpochs.isEmpty()) return emptyList()

        val resolved = rawEpochs.toMutableList()
        var index = 0

        while (index < resolved.size) {
            if (resolved[index] != null) {
                index += 1
                continue
            }

            val runStart = index
            while (index < resolved.size && resolved[index] == null) {
                index += 1
            }
            val runEndExclusive = index
            val missingCount = runEndExclusive - runStart

            val previousKnown = if (runStart > 0) resolved[runStart - 1] else null
            val nextKnown = if (runEndExclusive < resolved.size) resolved[runEndExclusive] else null

            when {
                previousKnown != null && nextKnown != null -> {
                    val availableGap = nextKnown - previousKnown
                    if (availableGap > missingCount) {
                        val step = availableGap / (missingCount + 1)
                        for (offset in 1..missingCount) {
                            resolved[runStart + offset - 1] = previousKnown + (step * offset)
                        }
                    } else {
                        for (offset in 1..missingCount) {
                            resolved[runStart + offset - 1] = previousKnown + (offset * 1000L)
                        }
                    }
                }
                previousKnown != null -> {
                    for (offset in 1..missingCount) {
                        resolved[runStart + offset - 1] = previousKnown + (offset * 1000L)
                    }
                }
                nextKnown != null -> {
                    for (offset in missingCount downTo 1) {
                        resolved[runStart + (missingCount - offset)] = nextKnown - (offset * 1000L)
                    }
                }
                else -> {
                    for (offset in 0 until missingCount) {
                        resolved[runStart + offset] = fallbackBase + ((runStart + offset) * 1000L)
                    }
                }
            }
        }

        return resolved.mapIndexed { position, epoch ->
            epoch ?: (fallbackBase + position * 1000L)
        }
    }

    fun geographyPoint(
        longitude: Double,
        latitude: Double,
    ): String = "SRID=4326;POINT(${toSqlNumber(longitude)} ${toSqlNumber(latitude)})"

    fun parseLocation(location: JsonElement?): Pair<Double?, Double?> {
        if (location == null) return null to null

        return when (location) {
            is JsonObject -> location.coordinatesToLatLng()
            is JsonPrimitive -> parseLocationText(location.content)
            else -> null to null
        }
    }

    fun normalizeCountryCodes(codes: Collection<String>): List<String> =
        codes
            .map { it.trim().uppercase(Locale.US) }
            .filter { it.length == 2 }
            .distinct()
            .sorted()

    private fun toSqlNumber(value: Double): String = String.format(Locale.US, "%.8f", value)

    private fun JsonObject.coordinatesToLatLng(): Pair<Double?, Double?> {
        val coords = this["coordinates"] as? JsonArray ?: return null to null
        if (coords.size < 2) return null to null

        val longitude = coords[0].jsonPrimitive.doubleOrNull
        val latitude = coords[1].jsonPrimitive.doubleOrNull
        return latitude to longitude
    }

    private fun parseLocationText(rawValue: String): Pair<Double?, Double?> {
        val value = rawValue.trim()
        if (value.isEmpty()) return null to null

        if (value.startsWith("{")) {
            val parsedObject =
                runCatching {
                    Json.parseToJsonElement(value) as? JsonObject
                }.getOrNull()

            if (parsedObject != null) {
                return parsedObject.coordinatesToLatLng()
            }
        }

        val match =
            Regex(
                """(?:SRID=\d+;)?POINT\((-?\d+(?:\.\d+)?)\s+(-?\d+(?:\.\d+)?)\)""",
                RegexOption.IGNORE_CASE,
            ).find(value) ?: return null to null

        val longitude = match.groupValues[1].toDoubleOrNull()
        val latitude = match.groupValues[2].toDoubleOrNull()
        return latitude to longitude
    }
}
