package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.data.SupabaseFriendsRepository
import com.example.breadcrumbs.data.remote.SupabaseMapRepository
import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import com.example.breadcrumbs.ui.model.ViewportBounds
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FriendMapViewModel(
    private val mapRepository: SupabaseMapRepository,
    private val friendsRepository: SupabaseFriendsRepository,
    private val tripId: String
) : ViewModel() {

    private val _journeys = MutableStateFlow<List<Journey>>(emptyList())
    val journeys: StateFlow<List<Journey>> = _journeys.asStateFlow()

    private val _photosUpdateTrigger = MutableStateFlow(0)
    val photosUpdateTrigger: StateFlow<Int> = _photosUpdateTrigger.asStateFlow()

    private val _mapNodes = MutableStateFlow<List<MapNodeUi>>(emptyList())
    val mapNodes: StateFlow<List<MapNodeUi>> = _mapNodes.asStateFlow()

    private val _mapEdges = MutableStateFlow<List<MapEdgeUi>>(emptyList())
    val mapEdges: StateFlow<List<MapEdgeUi>> = _mapEdges.asStateFlow()

    private val _mapLoading = MutableStateFlow(false)
    val mapLoading: StateFlow<Boolean> = _mapLoading.asStateFlow()

    private val _mapError = MutableStateFlow<String?>(null)
    val mapError: StateFlow<String?> = _mapError.asStateFlow()

    private val _visitedCountryCodes = MutableStateFlow<List<String>>(emptyList())
    val visitedCountryCodes: StateFlow<List<String>> = _visitedCountryCodes.asStateFlow()

    private var _cachedPhotos: List<Photo> = emptyList()

    init {
        loadTripData()
    }

    private fun loadTripData() {
        viewModelScope.launch {
            _mapLoading.value = true
            _mapError.value = null

            runCatching {
                coroutineScope {
                    val nodesDeferred = async { mapRepository.fetchTripMapNodes(tripId) }
                    val edgesDeferred = async { mapRepository.fetchTripMapEdges(tripId) }
                    val photosDeferred = async { friendsRepository.fetchTripPhotos(tripId) }
                    val nodes = nodesDeferred.await()
                    val edges = edgesDeferred.await()
                    val photos = photosDeferred.await()

                    _mapNodes.value = nodes
                    _mapEdges.value = edges
                    _cachedPhotos = photos

                    val dateRange = if (photos.isNotEmpty()) {
                        "${photos.last().takenDate} - ${photos.first().takenDate}"
                    } else {
                        "No dates"
                    }

                    val singleJourney = Journey(
                        id = tripId,
                        title = "Journey View",
                        description = "",
                        dateRange = dateRange,
                        tabs = emptyList()
                    )

                    _journeys.value = listOf(singleJourney)
                }
            }.onFailure { error ->
                _mapError.value = error.message ?: "Failed to load map data"
            }

            _mapLoading.value = false
        }
    }
    fun getPhotosForTab(journeyId: String, tabId: String): List<Photo> {
        return _cachedPhotos
    }
    fun loadMap(viewport: ViewportBounds) {}
}