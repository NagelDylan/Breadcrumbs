package com.example.breadcrumbs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisibleMapEdgeDto(
    @SerialName("trip_id")
    val tripId: String,

    @SerialName("segment_order")
    val segmentOrder: Int,

    @SerialName("from_node_id")
    val fromNodeId: String,

    @SerialName("from_node_type")
    val fromNodeType: String,

    @SerialName("from_lat")
    val fromLat: Double,

    @SerialName("from_lng")
    val fromLng: Double,

    @SerialName("to_node_id")
    val toNodeId: String,

    @SerialName("to_node_type")
    val toNodeType: String,

    @SerialName("to_lat")
    val toLat: Double,

    @SerialName("to_lng")
    val toLng: Double,
)