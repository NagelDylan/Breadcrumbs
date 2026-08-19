package com.example.breadcrumbs.domain

interface AuthRepository {
    suspend fun login(email: String, password: String): AuthResult
    suspend fun signUp(email: String, password: String): AuthResult
    suspend fun saveName(userId: String, fullName: String, userName: String): Result<Unit>
    suspend fun logout()
    suspend fun fetchCurrentUser(): User?
}