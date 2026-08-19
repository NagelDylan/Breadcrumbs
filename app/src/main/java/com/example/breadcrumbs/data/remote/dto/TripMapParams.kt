package com.example.breadcrumbs.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TripMapParams(
    @SerialName("p_trip_id") val tripId: String,
)
