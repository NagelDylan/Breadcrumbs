package com.example.breadcrumbs.data.remote

import com.example.breadcrumbs.data.SupabaseModule
import com.example.breadcrumbs.data.remote.dto.TripMapParams
import com.example.breadcrumbs.data.remote.dto.VisibleMapEdgeDto
import com.example.breadcrumbs.data.remote.dto.VisibleMapNodeDto
import com.example.breadcrumbs.data.remote.dto.VisibleMapParams
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import com.example.breadcrumbs.ui.model.ViewportBounds
import com.mapbox.geojson.Point
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours

class SupabaseMapRepository {

    suspend fun fetchMapNodes(bounds: ViewportBounds): List<MapNodeUi> {
        val params = VisibleMapParams(
            zoom = bounds.zoom.roundToInt(),
            minLng = bounds.minLng,
            minLat = bounds.minLat,
            maxLng = bounds.maxLng,
            maxLat = bounds.maxLat,
        )

        val nodeDtos: List<VisibleMapNodeDto> =
            SupabaseModule.client
                .postgrest
                .rpc("get_visible_map_nodes", params)
                .decodeList()

        return mapNodeDtos(nodeDtos)
    }

    suspend fun fetchMapEdges(bounds: ViewportBounds): List<MapEdgeUi> {
        val params = VisibleMapParams(
            zoom = bounds.zoom.roundToInt(),
            minLng = bounds.minLng,
            minLat = bounds.minLat,
            maxLng = bounds.maxLng,
            maxLat = bounds.maxLat,
        )

        val edgeDtos: List<VisibleMapEdgeDto> =
            SupabaseModule.client
                .postgrest
                .rpc("get_visible_map_edges", params)
                .decodeList()

        return mapEdgeDtos(edgeDtos)
    }

    suspend fun fetchTripMapNodes(tripId: String): List<MapNodeUi> {
        val nodeDtos: List<VisibleMapNodeDto> =
            SupabaseModule.client
                .postgrest
                .rpc("get_trip_map_nodes", TripMapParams(tripId = tripId))
                .decodeList()

        return mapNodeDtos(nodeDtos)
    }

    suspend fun fetchTripMapEdges(tripId: String): List<MapEdgeUi> {
        val edgeDtos: List<VisibleMapEdgeDto> =
            SupabaseModule.client
                .postgrest
                .rpc("get_trip_map_edges", TripMapParams(tripId = tripId))
                .decodeList()

        return mapEdgeDtos(edgeDtos)
    }

    private suspend fun mapNodeDtos(nodeDtos: List<VisibleMapNodeDto>): List<MapNodeUi> {
        val signedUrlByPath = signPreferredPaths(nodeDtos.mapNotNull { it.coverThumbPath ?: it.coverOriginalPath })

        return nodeDtos.map { dto ->
            val preferredPath = dto.coverThumbPath ?: dto.coverOriginalPath

            MapNodeUi(
                id = dto.nodeId,
                tripId = dto.tripId,
                point = Point.fromLngLat(dto.lng, dto.lat),
                thumbnailUrl = preferredPath?.let { signedUrlByPath[it] },
                photoCount = dto.photoCount,
                stopCount = dto.stopCount,
                nodeType = dto.nodeType,
            )
        }
    }

    private fun mapEdgeDtos(edgeDtos: List<VisibleMapEdgeDto>): List<MapEdgeUi> =
        edgeDtos
            .sortedWith(compareBy<VisibleMapEdgeDto>({ it.tripId }, { it.segmentOrder }))
            .map { dto ->
                MapEdgeUi(
                    tripId = dto.tripId,
                    segmentOrder = dto.segmentOrder,
                    from = Point.fromLngLat(dto.fromLng, dto.fromLat),
                    to = Point.fromLngLat(dto.toLng, dto.toLat),
                )
            }

    private suspend fun signPreferredPaths(paths: List<String>): Map<String, String> {
        val distinctPaths = paths.distinct()
        if (distinctPaths.isEmpty()) return emptyMap()

        return SupabaseModule.client
            .storage
            .from("trip-media")
            .createSignedUrls(1.hours, *distinctPaths.toTypedArray())
            .associate { result ->
                result.path to result.signedURL
            }
    }
}
