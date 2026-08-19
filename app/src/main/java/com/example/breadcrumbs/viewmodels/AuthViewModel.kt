package com.example.breadcrumbs.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.breadcrumbs.data.SupabaseUserRepository
import com.example.breadcrumbs.domain.AuthResult
import com.example.breadcrumbs.domain.Model
import com.example.breadcrumbs.domain.User
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val appModel: Model,
    private val userRepository: SupabaseUserRepository = SupabaseUserRepository()
) : ViewModel() {

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authError.value = null

            when (val result = userRepository.login(email, password)) {
                is AuthResult.Success -> {
                    val user = result.user
                    _currentUser.value = result.user
                    appModel.updateCurrentUserData(
                        userId = user.id,
                        newName = user.fullName,
                        userName = user.username,
                        newEmail = user.email,
                        newPhoto = user.profileImageUrl
                    )
                    _currentUser.value = user
                }
                        is AuthResult.Error -> {
                    _authError.value = result.message
                }
            }
        }
    }

    fun signUp(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            val result = userRepository.signUp(email, password)
            when (result) {
                is AuthResult.Success -> {
                    val user = result.user
                    appModel.updateCurrentUserData(
                        userId = user.id,
                        newName = "",
                        newEmail = user.email,
                        userName = user.username,
                        newPhoto = null
                    )

                    onSuccess()
                }

                is AuthResult.Error -> {
                    _authError.value = result.message
                }
            }
        }
    }

    fun refreshUser() {
        viewModelScope.launch {
            _currentUser.value = userRepository.fetchCurrentUser()
        }
    }

    fun saveName(name: String, userName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val session = com.example.breadcrumbs.data.SupabaseModule.client.auth.currentSessionOrNull()
                val userId = session?.user?.id ?: return@launch

                val currentUser = appModel.currentUser.value
                if (currentUser == null) {
                    _authError.value = "Session lost."
                    return@launch
                }

                val result = userRepository.saveName(userId, name, userName)
                if (result.isSuccess) {
                    appModel.updateCurrentUserData(
                        userId = userId,
                        newName = name,
                        newEmail = currentUser.email,
                        userName = currentUser.username,
                        newPhoto = currentUser.profileImageUrl
                    )
                    onSuccess()
                } else {
                    _authError.value = result.exceptionOrNull()?.message ?: "Failed to save name."
                }
            } catch (e: Exception) {
                _authError.value = e.message ?: "Failed to save name."
            }
        }
    }

    fun saveProfilePhoto(imageBytes: ByteArray, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val session = com.example.breadcrumbs.data.SupabaseModule.client.auth.currentSessionOrNull()
                val userId = session?.user?.id ?: return@launch

                val result = userRepository.updateProfilePhoto(userId, imageBytes)
                if (result.isSuccess) {
                    refreshUser()
                    onSuccess()
                } else {
                    _authError.value = result.exceptionOrNull()?.message ?: "Failed to upload photo."
                }
            } catch (e: Exception) {
                _authError.value = e.message ?: "Failed to upload photo."
            }
        }
    }

}