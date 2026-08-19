package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.data.SupabaseFriendsRepository
import com.example.breadcrumbs.data.remote.SupabaseMapRepository
import com.example.breadcrumbs.domain.FriendTripSummary
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FriendJourneyDetailViewModel(
    private val mapRepository: SupabaseMapRepository,
    private val friendsRepository: SupabaseFriendsRepository,
    private val tripId: String,
) : ViewModel() {

    private val _tripSummary = MutableStateFlow<FriendTripSummary?>(null)
    val tripSummary: StateFlow<FriendTripSummary?> = _tripSummary.asStateFlow()

    private val _photos = MutableStateFlow<List<Photo>>(emptyList())
    val photos: StateFlow<List<Photo>> = _photos.asStateFlow()

    private val _mapNodes = MutableStateFlow<List<MapNodeUi>>(emptyList())
    val mapNodes: StateFlow<List<MapNodeUi>> = _mapNodes.asStateFlow()

    private val _mapEdges = MutableStateFlow<List<MapEdgeUi>>(emptyList())
    val mapEdges: StateFlow<List<MapEdgeUi>> = _mapEdges.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadFriendJourneyData()
    }

    private fun loadFriendJourneyData() {
        viewModelScope.launch {
            _isLoading.value = true

            coroutineScope {
                val nodesDeferred = async { mapRepository.fetchTripMapNodes(tripId) }
                val edgesDeferred = async { mapRepository.fetchTripMapEdges(tripId) }
                val photosDeferred = async { friendsRepository.fetchTripPhotos(tripId) }

                val nodes = nodesDeferred.await()
                val edges = edgesDeferred.await()
                val tripPhotos = photosDeferred.await()

                _mapNodes.value = nodes
                _mapEdges.value = edges
                _photos.value = tripPhotos
            }

            _isLoading.value = false
        }
    }

}