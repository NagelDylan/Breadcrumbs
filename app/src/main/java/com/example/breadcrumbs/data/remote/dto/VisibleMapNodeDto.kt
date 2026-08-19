package com.example.breadcrumbs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisibleMapNodeDto(
    @SerialName("node_type")
    val nodeType: String,

    @SerialName("node_id")
    val nodeId: String,

    @SerialName("trip_id")
    val tripId: String,

    @SerialName("lat")
    val lat: Double,

    @SerialName("lng")
    val lng: Double,

    @SerialName("stop_count")
    val stopCount: Int,

    @SerialName("photo_count")
    val photoCount: Int,

    @SerialName("cover_photo_id")
    val coverPhotoId: String? = null,

    @SerialName("cover_thumb_path")
    val coverThumbPath: String? = null,

    @SerialName("cover_original_path")
    val coverOriginalPath: String? = null,
)