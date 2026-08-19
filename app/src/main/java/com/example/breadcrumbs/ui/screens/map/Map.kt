package com.example.breadcrumbs.ui.screens.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.breadcrumbs.ui.components.PhotoStackPin
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import com.example.breadcrumbs.ui.model.ViewportBounds
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.ViewAnnotationAnchor
import com.mapbox.maps.coroutine.cameraChangedEvents
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.ViewAnnotation
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.ColorValue
import com.mapbox.maps.extension.compose.style.DoubleValue
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.extension.compose.style.StringValue
import com.mapbox.maps.extension.compose.style.layers.Filter
import com.mapbox.maps.extension.compose.style.layers.generated.FillLayer
import com.mapbox.maps.extension.compose.style.sources.generated.rememberVectorSourceState
import com.mapbox.maps.extension.style.expressions.dsl.generated.all
import com.mapbox.maps.viewannotation.annotationAnchor
import com.mapbox.maps.viewannotation.geometry
import com.mapbox.maps.viewannotation.viewAnnotationOptions

@Composable
fun Map(
    nodes: List<MapNodeUi>,
    edges: List<MapEdgeUi>,
    visitedCountryCodes: List<String>,
    modifier: Modifier = Modifier,
    onViewportChanged: (ViewportBounds) -> Unit = {},
    onNodeClick: (MapNodeUi) -> Unit = {},
) {
    val viewportState =
        rememberMapViewportState {
            setCameraOptions {
                center(Point.fromLngLat(-98.0, 39.5))
                zoom(1.0)
            }
        }

    val latestOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val latestOnNodeClick by rememberUpdatedState(onNodeClick)

    val countryBoundariesSource = rememberVectorSourceState(
        sourceId = "breadcrumbs-country-boundaries-source"
    ) {
        url = StringValue("mapbox://mapbox.country-boundaries-v1")
    }

    val visitedCodesAny: List<Any> = remember(visitedCountryCodes) {
        visitedCountryCodes
            .asSequence()
            .map { it.trim().uppercase() }
            .distinct()
            .map { it as Any }
            .toList()
    }

    MapboxMap(
        modifier = modifier.fillMaxSize(),
        mapViewportState = viewportState,
        style = {
            MapStyle(style = "mapbox://styles/dylan-nagel/cmlhkizgb003401qxfmq21bnd")
        },
        logo = { },
        attribution = { },
        compass = { },
        scaleBar = { },
    ) {
        if (visitedCodesAny.isNotEmpty()) {
            FillLayer(
                sourceState = countryBoundariesSource,
                layerId = "breadcrumbs-visited-countries-fill"
            ) {
                sourceLayer = StringValue("country_boundaries")

                filter = Filter(
                    all {
                        eq {
                            get { literal("disputed") }
                            literal("false")
                        }
                        any {
                            eq {
                                literal("all")
                                get { literal("worldview") }
                            }
                            inExpression {
                                literal("US")
                                get { literal("worldview") }
                            }
                        }
                        inExpression {
                            get { literal("iso_3166_1") }
                            literal(visitedCodesAny)
                        }
                    }
                )

                fillColor = ColorValue(Color(0xff617A5F))
                fillOpacity = DoubleValue(0.7)
            }
        }

        edges.forEach { edge ->
            PolylineAnnotation(points = listOf(edge.from, edge.to)) {
                lineColor = Color.DarkGray
                lineWidth = 3.0
            }
        }

        nodes.forEach { node ->
            key(node.id) {
                ViewAnnotation(
                    options = viewAnnotationOptions {
                        geometry(node.point)
                        annotationAnchor { anchor(ViewAnnotationAnchor.CENTER) }
                        allowOverlap(true)
                        allowZElevate(true)
                    }
                ) {
                    PhotoStackPin(
                        thumbnailUrl = node.thumbnailUrl,
                        photoCount = node.photoCount,
                        stopCount = node.stopCount,
                        modifier = Modifier.clickable { latestOnNodeClick(node) },
                    )
                }
            }
        }

        MapEffect(Unit) { mapView ->
            fun emitViewport() {
                val mapboxMap = mapView.mapboxMap
                val cameraState = mapboxMap.cameraState

                val bounds = mapboxMap.coordinateBoundsForCamera(
                    CameraOptions.Builder()
                        .center(cameraState.center)
                        .zoom(cameraState.zoom)
                        .bearing(cameraState.bearing)
                        .pitch(cameraState.pitch)
                        .padding(cameraState.padding)
                        .build()
                )

                latestOnViewportChanged(
                    ViewportBounds(
                        zoom = cameraState.zoom,
                        minLng = bounds.southwest.longitude(),
                        minLat = bounds.southwest.latitude(),
                        maxLng = bounds.northeast.longitude(),
                        maxLat = bounds.northeast.latitude(),
                    )
                )
            }

            emitViewport()

            mapView.mapboxMap.cameraChangedEvents.collect {
                emitViewport()
            }
        }
    }
}
