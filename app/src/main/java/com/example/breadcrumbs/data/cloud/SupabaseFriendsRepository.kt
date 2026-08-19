package com.example.breadcrumbs.data

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.breadcrumbs.data.cloud.UserDto
import com.example.breadcrumbs.domain.FriendProfile
import com.example.breadcrumbs.domain.FriendTripSummary
import com.example.breadcrumbs.domain.FriendsRepository
import com.example.breadcrumbs.domain.Friendship
import com.example.breadcrumbs.domain.JourneyPrivacy
import com.example.breadcrumbs.domain.User
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration.Companion.hours
import com.example.breadcrumbs.domain.Photo
import java.time.Instant
import java.time.temporal.ChronoUnit


@Serializable
data class MinimalTripDto(
    @SerialName("id")
    val id: String,
    @SerialName("creator_user_id")
    val creatorUserId: String,
    @SerialName("title")
    val title: String? = "Journey",
    @SerialName("cover_photo_id")
    val coverPhotoId: String? = null,
    @SerialName("description")
    val description: String? = "",
    @SerialName("created_at")
val createdAt: String? = null // Add this line!
)
class SupabaseFriendsRepository(
    private val supabase: SupabaseClient
) : FriendsRepository {

    override suspend fun searchUsers(query: String): Result<List<User>> = withContext(Dispatchers.IO) {
        try {
            val userDtos = supabase.postgrest["users"].select {
                filter {
                    ilike("username", "%$query%")
                }
            }.decodeList<UserDto>()

            val users = userDtos.map { dto ->
                User(
                    id = dto.id,
                    email = dto.email ?: "",
                    fullName = dto.fullName ?: "Unknown",
                    username = dto.username,
                    profileImageUrl = dto.profilePhotoUrl,
                    allowNotifications = dto.allowNotifications,
                    profileVisibilityEnabled = dto.profileVisibility,
                    defaultJourneyPrivacy = JourneyPrivacy.valueOf(dto.defaultJourneyPrivacy.uppercase())
                )
            }

            Result.success(users)
        } catch (e: Exception) {
            Log.e("SupabaseSearch", "Search failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun sendFriendRequest(currentUserId: String, targetUserId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val newRequest = Friendship(
                requesterId = currentUserId,
                addresseeId = targetUserId,
                status = "pending"
            )
            supabase.postgrest["friends"].insert(newRequest)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun respondToRequest(requesterId: String, currentUserId: String, accept: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (accept) {
                supabase.postgrest["friends"].update({
                    set("status", "accepted")
                }) {
                    filter {
                        eq("requester_id", requesterId)
                        eq("addressee_id", currentUserId)
                    }
                }
            } else {
                supabase.postgrest["friends"].delete {
                    filter {
                        eq("requester_id", requesterId)
                        eq("addressee_id", currentUserId)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchPendingRequests(currentUserId: String): Result<List<User>> = withContext(Dispatchers.IO) {
        try {
            val pendingRows = supabase.postgrest["friends"].select {
                filter {
                    eq("addressee_id", currentUserId)
                    eq("status", "pending")
                }
            }.decodeList<Friendship>()

            if (pendingRows.isEmpty()) return@withContext Result.success(emptyList())

            val requesterIds = pendingRows.map { it.requesterId }

            val userDtos = supabase.postgrest["users"].select {
                filter {
                    isIn("id", requesterIds)
                }
            }.decodeList<UserDto>()

            val requesters = userDtos.map { dto ->
                User(
                    id = dto.id,
                    email = dto.email ?: "",
                    fullName = dto.fullName ?: "Unknown",
                    username = dto.username,
                    profileImageUrl = dto.profilePhotoUrl,
                    allowNotifications = dto.allowNotifications,
                    profileVisibilityEnabled = dto.profileVisibility,
                    defaultJourneyPrivacy = JourneyPrivacy.valueOf(dto.defaultJourneyPrivacy.uppercase())
                )
            }

            Result.success(requesters)
        } catch (e: Exception) {
            Log.e("SupabaseFriends", "CRASH fetching requests: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun fetchFriendTrips(friendId: String): Result<List<FriendTripSummary>> = withContext(Dispatchers.IO) {
        try {
            val trips = supabase.postgrest["trips"].select {
                filter { eq("creator_user_id", friendId) }
            }.decodeList<MinimalTripDto>()

            if (trips.isEmpty()) return@withContext Result.success(emptyList())

            val tripIds = trips.map { it.id }

            val allPhotos = supabase.postgrest["trip_photos"].select {
                filter { isIn("trip_id", tripIds) }
            }.decodeList<TripPhotoDto>()

            val photosByTripId = allPhotos.groupBy { it.tripId }

            val pathsToSign = allPhotos.mapNotNull { it.thumbPath ?: it.originalPath }.distinct()

            val signedUrlMap = if (pathsToSign.isNotEmpty()) {
                supabase.storage["trip-media"]
                    .createSignedUrls(1.hours, *pathsToSign.toTypedArray())
                    .associate { it.path to it.signedURL }
            } else {
                emptyMap()
            }

            val tripSummaries = trips.map { trip ->
                val tripPhotos = photosByTripId[trip.id] ?: emptyList()

                val coverUrl = tripPhotos.firstNotNullOfOrNull { photo ->
                    val path = photo.thumbPath ?: photo.originalPath
                    if (path != null) signedUrlMap[path] else null
                }

                FriendTripSummary(
                    id = trip.id,
                    title = trip.title?: "Journey",
                    description = trip.description?: "",
                    coverPhotoUrl = coverUrl,
                    photoCount = tripPhotos.size
                )
            }.sortedByDescending { it.id }

            Result.success(tripSummaries)

        } catch (e: Exception) {
            android.util.Log.e("SupabaseFriends", "CRASH fetching friend trips: ${e.message}", e)
            Result.failure(e)
        }
    }



    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun fetchFriendDetails(currentUserId: String): Result<List<FriendProfile>> = withContext(Dispatchers.IO) {
        try {
            val friends = fetchFriends(currentUserId).getOrThrow()
            if (friends.isEmpty()) return@withContext Result.success(emptyList())
            val friendIds = friends.map { it.id }

            val trips = supabase.postgrest["trips"].select {
                filter { isIn("creator_user_id", friendIds) }
            }.decodeList<MinimalTripDto>()


            val tripsByUserId = trips.groupBy { it.creatorUserId }
            val tripIds = trips.map { it.id }

            val photosData = if (tripIds.isNotEmpty()) {
                val allPhotos = supabase.postgrest["trip_photos"].select().decodeList<TripPhotoDto>()
                val matchingPhotos = allPhotos.filter { it.tripId in tripIds }
                matchingPhotos
            } else {
                emptyList()
            }

            val photosByTripId = photosData.groupBy { it.tripId }

            val pathsToSign = photosData.mapNotNull { it.thumbPath ?: it.originalPath }.distinct()
            val signedUrlMap = if (pathsToSign.isNotEmpty()) {
                supabase.storage["trip-media"]
                    .createSignedUrls(1.hours, *pathsToSign.toTypedArray())
                    .associate { it.path to it.signedURL }
            } else {
                emptyMap()
            }
            val tendays = Instant.now().minus(10, ChronoUnit.DAYS)

            val richFriends = friends.map { friend ->
                val userTrips = tripsByUserId[friend.id] ?: emptyList()
                val photos = userTrips.flatMap { trip ->
                    val tripPhotos = photosByTripId[trip.id] ?: emptyList()
                    tripPhotos.mapNotNull { photo ->
                        val path = photo.thumbPath ?: photo.originalPath
                        if (path != null) signedUrlMap[path] else null
                    }
                }.take(4)

                val hasRecentJourney = userTrips.any { trip ->
                    try {
                        val tripDateStr = trip.createdAt
                        if (tripDateStr != null) {
                            val tripDate = Instant.parse(tripDateStr)
                            tripDate.isAfter(tendays)
                        } else {
                            false
                        }
                    } catch (e: Exception) {
                        false
                    }
                }

                FriendProfile(
                    user = friend,
                    countriesVisited = friend.countriesVisited?.size ?: 0,
                    recentPhotos = photos,
                    hasNewJourney = hasRecentJourney
                )
            }

            Result.success(richFriends)
        } catch (e: Exception) {
            Log.e("SupabaseFriends", "CRASH fetching rich friends: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun fetchTripPhotos(tripId: String): List<Photo> = withContext(Dispatchers.IO) {
        try {
            val photoDtos = supabase.postgrest["trip_photos"].select {
                filter { eq("trip_id", tripId) }
            }.decodeList<TripPhotoDto>()

            if (photoDtos.isEmpty()) return@withContext emptyList()
            val pathsToSign = photoDtos.mapNotNull { it.thumbPath ?: it.originalPath }.distinct()
            val signedUrlMap = if (pathsToSign.isNotEmpty()) {
                supabase.storage["trip-media"]
                    .createSignedUrls(1.hours, *pathsToSign.toTypedArray())
                    .associate { it.path to it.signedURL }
            } else {
                emptyMap()
            }

            photoDtos.map { dto ->
                val path = dto.thumbPath ?: dto.originalPath
                val secureUrl = if (path != null) signedUrlMap[path] else ""

                Photo(
                    id = dto.id,
                    journeyId = dto.tripId,
                    imageUri = secureUrl ?: "",
                    takenDate = dto.capturedAt?.take(10).orEmpty(),
                    latitude = null,
                    longitude = null,
                    isFavorite = false
                )
            }.sortedByDescending { it.takenDate }

        } catch (e: Exception) {
            Log.e("SupabaseFriends", "CRASH fetching photos: ${e.message}", e)
            emptyList()
        }
    }
    override suspend fun fetchFriends(currentUserId: String): Result<List<User>> = withContext(Dispatchers.IO) {
        try {
            val acceptedRows = supabase.postgrest["friends"].select {
                filter {
                    eq("status", "accepted")
                    or {
                        eq("requester_id", currentUserId)
                        eq("addressee_id", currentUserId)
                    }
                }
            }.decodeList<Friendship>()

            if (acceptedRows.isEmpty()) return@withContext Result.success(emptyList())

            val friendIds = acceptedRows.map {
                if (it.requesterId == currentUserId) it.addresseeId else it.requesterId
            }

            val userDtos = supabase.postgrest["users"].select {
                filter {
                    isIn("id", friendIds)
                }
            }.decodeList<UserDto>()
            val friends = userDtos.map { dto ->
                User(
                    id = dto.id,
                    email = dto.email ?: "",
                    fullName = dto.fullName ?: "Unknown",
                    username = dto.username,
                    profileImageUrl = dto.profilePhotoUrl,
                    countriesVisited = dto.countriesVisited?: emptyList(),
                    allowNotifications = dto.allowNotifications,
                    profileVisibilityEnabled = dto.profileVisibility,
                    defaultJourneyPrivacy = JourneyPrivacy.valueOf(dto.defaultJourneyPrivacy.uppercase())
                )
            }

            Result.success(friends)
        } catch (e: Exception) {
            Log.e("SupabaseFriends", "CRASH fetching friends: ${e.message}", e)
            Result.failure(e)
        }
    }
}


@Serializable
data class TripPhotoDto(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("thumb_path") val thumbPath: String? = null,
    @SerialName("captured_at") val capturedAt: String? = null,
    @SerialName("original_path") val originalPath: String? = null
)