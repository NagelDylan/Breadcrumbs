package com.example.breadcrumbs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisibleMapParams(
    @SerialName("p_zoom") val zoom: Int,
    @SerialName("p_min_lng") val minLng: Double,
    @SerialName("p_min_lat") val minLat: Double,
    @SerialName("p_max_lng") val maxLng: Double,
    @SerialName("p_max_lat") val maxLat: Double,
)