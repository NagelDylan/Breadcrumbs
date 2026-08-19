package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.data.remote.SupabaseMapRepository
import com.example.breadcrumbs.domain.Journey
import com.example.breadcrumbs.domain.JourneyDataRepository
import com.example.breadcrumbs.domain.JourneyMember
import com.example.breadcrumbs.domain.Photo
import com.example.breadcrumbs.domain.User
import com.example.breadcrumbs.ui.model.MapEdgeUi
import com.example.breadcrumbs.ui.model.MapNodeUi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class JourneyDetailViewModel(
    private val journeyRepository: JourneyDataRepository,
    private val journeyId: String,
) : ViewModel() {
    private val mapRepository = SupabaseMapRepository()

    private val _journey = MutableStateFlow<Journey?>(null)
    val journey: StateFlow<Journey?> = _journey.asStateFlow()

    private val _photosUpdateTrigger = MutableStateFlow(0)
    val photosUpdateTrigger: StateFlow<Int> = _photosUpdateTrigger.asStateFlow()

    private val _savingChanges = MutableStateFlow(false)
    val savingChanges: StateFlow<Boolean> = _savingChanges.asStateFlow()

    private val _shareMapNodes = MutableStateFlow<List<MapNodeUi>>(emptyList())
    val shareMapNodes: StateFlow<List<MapNodeUi>> = _shareMapNodes.asStateFlow()

    private val _shareMapEdges = MutableStateFlow<List<MapEdgeUi>>(emptyList())
    val shareMapEdges: StateFlow<List<MapEdgeUi>> = _shareMapEdges.asStateFlow()

    private val _shareMapLoading = MutableStateFlow(false)
    val shareMapLoading: StateFlow<Boolean> = _shareMapLoading.asStateFlow()

    private val _shareMapError = MutableStateFlow<String?>(null)
    val shareMapError: StateFlow<String?> = _shareMapError.asStateFlow()

    private var loadShareMapJob: Job? = null

    private val _deletingJourney = MutableStateFlow(false)
    val deletingJourney: StateFlow<Boolean> = _deletingJourney.asStateFlow()

    private val _deleteJourneyError = MutableStateFlow<String?>(null)
    val deleteJourneyError: StateFlow<String?> = _deleteJourneyError.asStateFlow()

    private val _journeyMembers = MutableStateFlow<List<JourneyMember>>(emptyList())
    val journeyMembers: StateFlow<List<JourneyMember>> = _journeyMembers.asStateFlow()

    private val _addableFriends = MutableStateFlow<List<User>>(emptyList())
    val addableFriends: StateFlow<List<User>> = _addableFriends.asStateFlow()

    private val _membersLoading = MutableStateFlow(false)
    val membersLoading: StateFlow<Boolean> = _membersLoading.asStateFlow()

    private val _memberActionInFlight = MutableStateFlow(false)
    val memberActionInFlight: StateFlow<Boolean> = _memberActionInFlight.asStateFlow()

    private val _membersError = MutableStateFlow<String?>(null)
    val membersError: StateFlow<String?> = _membersError.asStateFlow()

    init {
        refreshJourneyData()
        loadMembersPanel()
    }

    fun getPhotosForTab(tabId: String?): List<Photo> {
        val photosForTab =
            if (tabId == null || tabId == "all") {
                journeyRepository.getPhotosForJourney(journeyId)
            } else {
                journeyRepository.getPhotosForTab(journeyId, tabId)
            }

        return photosForTab.sortedByDescending { it.takenDate }
    }

    fun getPhotosForJourney(journeyId: String): List<Photo> {
        return journeyRepository.getPhotosForJourney(journeyId).sortedByDescending { it.takenDate }
    }

    fun addPhotosToJourney(photoUris: List<String>) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.addPhotosToJourney(journeyId, photoUris)
            }
            refreshJourneyData()
        }
    }

    fun removePhotoFromJourney(photoId: String) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.removePhotoFromJourney(journeyId, photoId)
            }
            refreshJourneyData()
        }
    }

    fun updatePhotoMetadata(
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
            }.onSuccess {
                publishJourneyDataFromCache()
            }
        }
    }

    fun togglePhotoFavorite(photoId: String) {
        viewModelScope.launch {
            runCatching {
                journeyRepository.togglePhotoFavorite(journeyId, photoId)
            }
            refreshJourneyData()
        }
    }

    fun deleteJourney(onComplete: () -> Unit) {
        viewModelScope.launch {
            if (_deletingJourney.value) return@launch

            _deletingJourney.value = true
            _deleteJourneyError.value = null

            runCatching {
                journeyRepository.deleteJourney(journeyId)
            }.onSuccess {
                _journey.value = null
                _photosUpdateTrigger.value += 1
                onComplete()
            }.onFailure { error ->
                _deleteJourneyError.value = error.message ?: "Failed to delete journey"
            }

            _deletingJourney.value = false
        }
    }

    fun updateJourneyTitle(title: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        viewModelScope.launch {
            runCatching {
                journeyRepository.updateJourneyTitle(journeyId, trimmedTitle)
            }.onSuccess {
                publishJourneyDataFromCache()
            }
        }
    }

    fun updateJourneyDescription(description: String) {
        val normalizedDescription = description.trim()

        viewModelScope.launch {
            runCatching {
                journeyRepository.updateJourneyDescription(journeyId, normalizedDescription)
            }.onSuccess {
                publishJourneyDataFromCache()
            }
        }
    }

    fun clearDeleteJourneyError() {
        _deleteJourneyError.value = null
    }

    fun exitJourney(onComplete: () -> Unit) {
        viewModelScope.launch {
            if (_savingChanges.value) return@launch

            _savingChanges.value = true
            runCatching {
                if (journeyRepository.rebuildTripIfNeeded(journeyId)) {
                    journeyRepository.refreshFromDatabase()
                }
            }
            _journey.value = journeyRepository.getJourney(journeyId)
            _photosUpdateTrigger.value += 1
            _savingChanges.value = false
            onComplete()
        }
    }

    fun flushPendingJourneyChanges() {
        viewModelScope.launch {
            runCatching {
                if (journeyRepository.rebuildTripIfNeeded(journeyId)) {
                    journeyRepository.refreshFromDatabase()
                    _journey.value = journeyRepository.getJourney(journeyId)
                    _photosUpdateTrigger.value += 1
                }
            }
        }
    }

    fun loadShareMap() {
        loadShareMapJob?.cancel()

        loadShareMapJob = viewModelScope.launch {
            _shareMapLoading.value = true
            _shareMapError.value = null

            runCatching {
                val rebuiltTrip = journeyRepository.rebuildTripIfNeeded(journeyId)
                if (rebuiltTrip) {
                    journeyRepository.refreshFromDatabase()
                    publishJourneyDataFromCache()
                }

                coroutineScope {
                    val nodesDeferred = async { mapRepository.fetchTripMapNodes(journeyId) }
                    val edgesDeferred = async { mapRepository.fetchTripMapEdges(journeyId) }
                    nodesDeferred.await() to edgesDeferred.await()
                }
            }.onSuccess { (nodes, edges) ->
                _shareMapNodes.value = nodes
                _shareMapEdges.value = edges
            }.onFailure { error ->
                _shareMapError.value = error.message ?: "Failed to load trip map"
            }

            _shareMapLoading.value = false
        }
    }

    fun loadMembersPanel() {
        viewModelScope.launch {
            _membersLoading.value = true
            _membersError.value = null

            refreshMembersData()

            _membersLoading.value = false
        }
    }

    fun clearMembersError() {
        _membersError.value = null
    }

    fun addMember(userId: String) {
        viewModelScope.launch {
            if (_memberActionInFlight.value) return@launch
            _memberActionInFlight.value = true
            _membersError.value = null

            runCatching {
                journeyRepository.addMemberToJourney(journeyId, userId)
            }.onFailure { error ->
                _membersError.value = error.message ?: "Failed to add member"
            }

            refreshMembersData()
            _memberActionInFlight.value = false
        }
    }

    fun removeMember(userId: String) {
        if (!isCurrentUserOwner()) return
        if (isCurrentUser(userId)) return

        viewModelScope.launch {
            if (_memberActionInFlight.value) return@launch
            _memberActionInFlight.value = true
            _membersError.value = null

            runCatching {
                journeyRepository.removeMemberFromJourney(journeyId, userId)
            }.onFailure { error ->
                _membersError.value = error.message ?: "Failed to remove member"
            }

            refreshMembersData()
            _memberActionInFlight.value = false
        }
    }

    fun leaveJourney(onComplete: () -> Unit) {
        if (isCurrentUserOwner()) return

        viewModelScope.launch {
            if (_memberActionInFlight.value) return@launch
            _memberActionInFlight.value = true
            _membersError.value = null

            runCatching {
                journeyRepository.leaveJourney(journeyId)
            }.onSuccess {
                onComplete()
            }.onFailure { error ->
                _membersError.value = error.message ?: "Failed to leave journey"
            }

            _memberActionInFlight.value = false
        }
    }

    fun isCurrentUserOwner(): Boolean =
        _journeyMembers.value.any { it.isCurrentUser && it.role.equals(OWNER_ROLE, ignoreCase = true) }

    fun isCurrentUser(userId: String): Boolean =
        _journeyMembers.value.any { it.isCurrentUser && it.userId == userId }

    private suspend fun refreshMembersData() {
        runCatching {
            val members = journeyRepository.getJourneyMembers(journeyId)
            val addable = journeyRepository.getAddableFriendsForJourney(journeyId)
            members to addable
        }.onSuccess { (members, addable) ->
            _journeyMembers.value = members
            _addableFriends.value = addable
        }.onFailure { error ->
            _membersError.value = error.message ?: "Failed to load journey members"
        }
    }

    private fun refreshJourneyData() {
        viewModelScope.launch {
            runCatching {
                journeyRepository.refreshFromDatabase()
            }.onSuccess {
                publishJourneyDataFromCache()
            }
        }
    }

    private fun publishJourneyDataFromCache() {
        _journey.value = journeyRepository.getJourney(journeyId)
        _photosUpdateTrigger.value += 1
    }
}

private const val OWNER_ROLE = "owner"
