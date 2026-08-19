package com.example.breadcrumbs.domain

interface SettingsRepository {
    suspend fun updateProfile(userId: String, fullName: String, email: String): Result<Unit>
    suspend fun updatePassword(userId: String, newPassword: String): Result<Unit>
    suspend fun updateProfilePhoto(userId: String, imageBytes: ByteArray): Result<Unit>
    suspend fun fetchCurrentUser(): User?
}