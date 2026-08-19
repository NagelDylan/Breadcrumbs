package com.example.breadcrumbs.data

import com.example.breadcrumbs.domain.AuthRepository
import com.example.breadcrumbs.domain.AuthResult
import com.example.breadcrumbs.domain.User
import kotlinx.coroutines.delay

class MockAuthRepository : AuthRepository {

    private val mockUserPasswords = mutableMapOf(
        "test@email.com" to "password123"
    )
    private val mockUserData = mutableMapOf(
        "test@email.com" to User(
            id = "101",
            email = "test@email.com",
            fullName = "Demo User",
            username = "demouser",
            countriesVisited = emptyList()
        )
    )

    private var currentUserSession: User? = null

    override suspend fun login(email: String, password: String): AuthResult {
        delay(500)
        return if (mockUserPasswords[email] == password) {
            val user = mockUserData[email]!!
            currentUserSession = user
            AuthResult.Success(user)
        } else {
            AuthResult.Error("Invalid email or password.")
        }
    }

    override suspend fun signUp(email: String, password: String): AuthResult {
        delay(500)
        if (mockUserPasswords.containsKey(email)) {
            return AuthResult.Error("Email already registered.")
        }

        val newUserId = "mock_id_${System.currentTimeMillis()}"
        mockUserPasswords[email] = password

        val newUser = User(
            id = newUserId,
            email = email,
            fullName = "",
            username = null,
            countriesVisited = emptyList()
        )
        mockUserData[email] = newUser
        currentUserSession = newUser

        return AuthResult.Success(newUser)
    }

    override suspend fun saveName(userId: String, fullName: String, userName: String): Result<Unit> {
        delay(200)
        val userEntry = mockUserData.entries.find { it.value.id == userId }
        if (userEntry != null) {
            val updatedUser = userEntry.value.copy(
                fullName = fullName,
                username = userName
            )
            mockUserData[userEntry.key] = updatedUser

            if (currentUserSession?.id == userId) {
                currentUserSession = updatedUser
            }

            return Result.success(Unit)
        }
        return Result.failure(Exception("User not found"))
    }

    override suspend fun logout() {
        delay(200)
        currentUserSession = null
    }

    override suspend fun fetchCurrentUser(): User? {
        delay(50)
        return currentUserSession
    }
}
