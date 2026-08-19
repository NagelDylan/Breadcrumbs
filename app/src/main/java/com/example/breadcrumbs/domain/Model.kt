package com.example.breadcrumbs.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class Model(
    private val authRepository: AuthRepository
) {
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _currentFriends = MutableStateFlow<List<User>>(emptyList())
    val currentFriends: StateFlow<List<User>> = _currentFriends.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    init {
        kotlinx.coroutines.GlobalScope.launch {
            if (authRepository is com.example.breadcrumbs.data.SupabaseUserRepository) {
                val user = authRepository.fetchCurrentUser()
                if (user != null) {
                    _currentUser.value = user
                }
            }
        }
    }

    suspend fun login(email: String, password: String) {
        _authError.value = null

        when (val result = authRepository.login(email, password)) {
            is AuthResult.Success -> {
                val fullProfile = authRepository.fetchCurrentUser()

                if (fullProfile != null) {
                    _currentUser.value = fullProfile
                } else {
                    _currentUser.value = result.user
                }
            }
            is AuthResult.Error -> {
                _authError.value = result.message
            }
        }
    }

    suspend fun signUp(email: String, password: String): Boolean {
        _authError.value = null
        return when (val result = authRepository.signUp(email, password)) {
            is AuthResult.Success -> {
                _currentUser.value = result.user
                true
            }
            is AuthResult.Error -> {
                _authError.value = result.message
                false
            }
        }
    }

    suspend fun saveName(fullName: String, userName: String): Boolean {
        _authError.value = null
        val currentId = _currentUser.value?.id

        if (currentId == null) {
            _authError.value = "You must be logged in to save your name."
            return false
        }

        val result = authRepository.saveName(currentId, fullName, userName)
        return if (result.isSuccess) {
            _currentUser.value = _currentUser.value?.copy(fullName = fullName)
            true
        } else {
            _authError.value = result.exceptionOrNull()?.message ?: "Failed to save name."
            false
        }
    }

    fun logout() {
        _currentUser.value = null
        _authError.value = null
    }

    fun setUserData(user: User) {
        _currentUser.value = user
    }
    fun setFriends(friends: List<User>) {
        _currentFriends.value = friends
    }

    fun updateCurrentUserData(userId: String, newName: String, newEmail: String, newPhoto: String?, userName: String?) {
        _currentUser.update { currentUser ->
            if (currentUser != null) {
                currentUser.copy(
                    fullName = newName,
                    email = newEmail,
                    username = userName,
                    profileImageUrl = newPhoto ?: currentUser.profileImageUrl
                )
            } else {
                User(
                    id = userId,
                    email = newEmail,
                    username = userName,
                    fullName = newName,
                    profileImageUrl = newPhoto
                )
            }
        }
    }

    fun updateUserSettings(
        notifications: Boolean,
        visibility: Boolean,
        privacy: JourneyPrivacy
    ) {
        _currentUser.value = _currentUser.value?.copy(
            allowNotifications = notifications,
            profileVisibilityEnabled = visibility,
            defaultJourneyPrivacy = privacy
        )
    }
}