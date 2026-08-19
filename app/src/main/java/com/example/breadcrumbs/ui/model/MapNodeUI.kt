package com.example.breadcrumbs.ui.model

import com.mapbox.geojson.Point

data class MapNodeUi(
    val id: String,
    val tripId: String,
    val point: Point,
    val thumbnailUrl: String?,
    val photoCount: Int,
    val stopCount: Int,
    val nodeType: String,
)