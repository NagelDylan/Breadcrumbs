package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.data.remote.SupabaseMapRepository
import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.JourneyDataRepository
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import com.example.breadcrumbs.ui.model.ViewportBounds
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val journeyRepository: JourneyDataRepository,
) : ViewModel() {
    private val mapRepository = SupabaseMapRepository()

    private val _journeys = MutableStateFlow<List<Journey>>(emptyList())
    val journeys: StateFlow<List<Journey>> = _journeys.asStateFlow()

    private val _photosUpdateTrigger = MutableStateFlow(0)
    val photosUpdateTrigger: StateFlow<Int> = _photosUpdateTrigger.asStateFlow()

    private val _visitedCountryCodes = MutableStateFlow<List<String>>(emptyList())
    val visitedCountryCodes: StateFlow<List<String>> = _visitedCountryCodes.asStateFlow()

    private val _mapNodes = MutableStateFlow<List<MapNodeUi>>(emptyList())
    val mapNodes: StateFlow<List<MapNodeUi>> = _mapNodes.asStateFlow()

    private val _mapEdges = MutableStateFlow<List<MapEdgeUi>>(emptyList())
    val mapEdges: StateFlow<List<MapEdgeUi>> = _mapEdges.asStateFlow()

    private val _mapLoading = MutableStateFlow(false)
    val mapLoading: StateFlow<Boolean> = _mapLoading.asStateFlow()

    private val _mapError = MutableStateFlow<String?>(null)
    val mapError: StateFlow<String?> = _mapError.asStateFlow()
    private var loadMapJob: Job? = null

    fun getPhotosForJourney(journeyId: String): List<Photo> {
        return journeyRepository.getPhotosForJourney(journeyId)
    }

    fun getPhotosForTab(journeyId: String, tabId: String): List<Photo> {
        return journeyRepository.getPhotosForTab(journeyId, tabId)
    }

    private val _creatingJourney = MutableStateFlow(false)
    val creatingJourney: StateFlow<Boolean> = _creatingJourney.asStateFlow()

    private val _createJourneyError = MutableStateFlow<String?>(null)
    val createJourneyError: StateFlow<String?> = _createJourneyError.asStateFlow()

    init {
        refreshJourneyData()
    }

    fun refreshJourneys() {
        refreshJourneyData()
    }

    fun updatePhotoMetadata(
        journeyId: String,
        photoId: String,
        takenDate: String,
        latitude: Double?,
        longitude: Double?,
    ) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.updatePhotoMetadata(
                    journeyId = journeyId,
                    photoId = photoId,
                    takenDate = takenDate,
                    latitude = latitude,
                    longitude = longitude,
                )
            }
            refreshJourneyData()
        }
    }

    fun removePhotoFromJourney(journeyId: String, photoId: String) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.removePhotoFromJourney(journeyId, photoId)
            }
            refreshJourneyData()
        }
    }

    fun togglePhotoFavorite(journeyId: String, photoId: String) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.togglePhotoFavorite(journeyId, photoId)
            }
            refreshJourneyData()
        }
    }

    fun createJourney(
        name: String,
        description: String,
        photoUris: List<String>,
        onComplete: (Journey) -> Unit = {},
    ) {
        viewModelScope.launch {
            _creatingJourney.value = true
            _createJourneyError.value = null

            runCatching {
                journeyRepository.createJourney(name, description, photoUris)
            }.onSuccess { createdJourney ->
                refreshJourneyData()
                onComplete(createdJourney)
            }.onFailure { error ->
                _createJourneyError.value = error.message ?: "Failed to create journey"
            }

            _creatingJourney.value = false
        }
    }

    fun clearCreateJourneyError() {
        _createJourneyError.value = null
    }

    fun loadMap(bounds: ViewportBounds) {
        loadMapJob?.cancel()

        loadMapJob = viewModelScope.launch {
            _mapLoading.value = true
            _mapError.value = null

            runCatching {
                val nodes = mapRepository.fetchMapNodes(bounds)
                val edges = mapRepository.fetchMapEdges(bounds)
                nodes to edges
            }.onSuccess { (nodes, edges) ->
                // Keep the old map visible until new data succeeds.
                _mapNodes.value = nodes
                _mapEdges.value = edges
            }.onFailure { error ->
                _mapError.value = error.message ?: "Failed to load map"
            }

            _mapLoading.value = false
        }
    }

    fun flushPendingJourneyChanges(journeyId: String) {
        viewModelScope.launch {
            runCatching {
                if (journeyRepository.rebuildTripIfNeeded(journeyId)) {
                    journeyRepository.refreshFromDatabase()
                }
            }
            _journeys.value = journeyRepository.getJourneys()
            _visitedCountryCodes.value = journeyRepository.getVisitedCountryCodes()
            _photosUpdateTrigger.value += 1
        }
    }

    private fun refreshJourneyData() {
        viewModelScope.launch {
            runCatching {
                journeyRepository.refreshFromDatabase()
            }.onSuccess {
                _journeys.value = journeyRepository.getJourneys()
                _visitedCountryCodes.value = journeyRepository.getVisitedCountryCodes()
                _photosUpdateTrigger.value += 1
            }
        }
    }
}
