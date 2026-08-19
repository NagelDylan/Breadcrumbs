package com.example.breadcrumbs.data

import com.example.breadcrumbs.domain.SettingsRepository
import com.example.breadcrumbs.domain.User

class FakeSettingsRepository : SettingsRepository {
    var simulatedUser: User? = null

    override suspend fun fetchCurrentUser(): User? {
        return simulatedUser
    }

    override suspend fun updateProfile(userId: String, fullName: String, email: String): Result<Unit> {
        if (!email.contains("@")) {
            return Result.failure(Exception("Invalid email format."))
        }

        simulatedUser = simulatedUser?.copy(fullName = fullName, email = email)
        return Result.success(Unit)
    }

    override suspend fun updatePassword(userId: String, newPassword: String): Result<Unit> {
        return Result.success(Unit)
    }

    override suspend fun updateProfilePhoto(userId: String, imageBytes: ByteArray): Result<Unit> {
        simulatedUser = simulatedUser?.copy(profileImageUrl = "http://fake-url.com/photo.jpg")
        return Result.success(Unit)
    }
}