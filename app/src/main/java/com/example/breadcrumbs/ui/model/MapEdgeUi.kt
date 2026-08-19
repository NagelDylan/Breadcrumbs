package com.example.breadcrumbs.ui.model

import com.mapbox.geojson.Point

data class MapEdgeUi(
    val tripId: String,
    val segmentOrder: Int,
    val from: Point,
    val to: Point,
)