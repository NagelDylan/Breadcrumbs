package com.example.breadcrumbs.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Friendship(
    val id: String = "",
    @SerialName("requester_id") val requesterId: String,
    @SerialName("addressee_id") val addresseeId: String,
    val status: String
)


interface FriendsRepository {
    suspend fun searchUsers(query: String): Result<List<User>>
    suspend fun sendFriendRequest(currentUserId: String, targetUserId: String): Result<Unit>
    suspend fun respondToRequest(requesterId: String, currentUserId: String, accept: Boolean): Result<Unit>
    suspend fun fetchPendingRequests(currentUserId: String): Result<List<User>>
    suspend fun fetchFriends(currentUserId: String): Result<List<User>>
    suspend fun fetchFriendDetails(currentUserId: String): Result<List<FriendProfile>>
    suspend fun fetchTripPhotos(tripId: String): List<Photo>
    suspend fun fetchFriendTrips(friendId: String): Result<List<FriendTripSummary>>

    }