package com.example.breadcrumbs.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.domain.FriendProfile
import com.example.breadcrumbs.domain.FriendTripSummary
import com.example.breadcrumbs.domain.FriendsRepository
import com.example.breadcrumbs.domain.Model
import com.example.breadcrumbs.domain.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FriendsViewModel(
    private val friendsRepository: FriendsRepository,
    private val appModel: Model
) : ViewModel() {

    private val _searchResults = MutableStateFlow<List<User>>(emptyList())
    val searchResults: StateFlow<List<User>> = _searchResults.asStateFlow()

    private val _pendingRequests = MutableStateFlow<List<User>>(emptyList())
    val pendingRequests: StateFlow<List<User>> = _pendingRequests.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _friendsDetail = MutableStateFlow<List<FriendProfile>>(emptyList())
    val friendsDetail: StateFlow<List<FriendProfile>> = _friendsDetail.asStateFlow()

    private val _selectedFriend = MutableStateFlow<FriendProfile?>(null)
    val selectedFriend: StateFlow<FriendProfile?> = _selectedFriend.asStateFlow()

    private val _selectedFriendTrips = MutableStateFlow<List<FriendTripSummary>>(emptyList())
    val selectedFriendTrips: StateFlow<List<FriendTripSummary>> = _selectedFriendTrips.asStateFlow()

    private val _isLoadingProfile = MutableStateFlow(false)
    val isLoadingProfile: StateFlow<Boolean> = _isLoadingProfile.asStateFlow()


    fun loadFriendsAndRequests() {
        val currentUserId = appModel.currentUser.value?.id
        if (currentUserId == null){
            Log.e("currentUserIdnull", "currentUserId is null")
            return
        }

        viewModelScope.launch {
            _isLoading.value = true

            val requestsResult = friendsRepository.fetchPendingRequests(currentUserId)
            if (requestsResult.isSuccess) {
                _pendingRequests.value = requestsResult.getOrDefault(emptyList())
            }

            val friendsResult = friendsRepository.fetchFriendDetails(currentUserId)
            if (friendsResult.isSuccess) {
                _friendsDetail.value = friendsResult.getOrDefault(emptyList())
                appModel.setFriends(_friendsDetail.value.map{it.user})
            }

            _isLoading.value = false
        }
    }

    fun loadFriendProfile(friendId: String) {
        viewModelScope.launch {
            _isLoadingProfile.value = true

            _selectedFriend.value = _friendsDetail.value.find { it.user.id == friendId }

            val result = friendsRepository.fetchFriendTrips(friendId)

            if (result.isSuccess) {
                _selectedFriendTrips.value = result.getOrDefault(emptyList())
            } else {
                _selectedFriendTrips.value = emptyList()
            }

            _isLoadingProfile.value = false
        }
    }

    fun searchUsers(query: String) {
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            val result = friendsRepository.searchUsers(query)
            if (result.isSuccess) {
                val currentUserId = appModel.currentUser.value?.id
                val filteredList = result.getOrDefault(emptyList()).filter { it.id != currentUserId }
                _searchResults.value = filteredList
            } else {
                _errorMessage.value = "Search failed."
            }
            _isLoading.value = false
        }
    }

    fun sendFriendRequest(targetUserId: String) {
        val currentUserId = appModel.currentUser.value?.id ?: return

        viewModelScope.launch {
            val result = friendsRepository.sendFriendRequest(currentUserId, targetUserId)
            if (result.isFailure) {
                _errorMessage.value = "Failed to send request."
            }
        }
    }

    fun respondToRequest(requesterId: String, accept: Boolean) {
        val currentUserId = appModel.currentUser.value?.id ?: return

        viewModelScope.launch {
            val result = friendsRepository.respondToRequest(requesterId, currentUserId, accept)

            if (result.isSuccess) {
                loadFriendsAndRequests()
            } else {
                _errorMessage.value = "Failed to respond to request."
            }
        }
    }
}