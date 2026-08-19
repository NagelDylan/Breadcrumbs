package com.example.breadcrumbs.data

import android.util.Log
import com.example.breadcrumbs.data.cloud.UserDto
import com.example.breadcrumbs.domain.AuthRepository
import com.example.breadcrumbs.domain.AuthResult
import com.example.breadcrumbs.domain.SettingsRepository
import com.example.breadcrumbs.domain.User
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage

class SupabaseUserRepository : SettingsRepository, AuthRepository {

    private val supabase = SupabaseModule.client

    // AUTHENTICATION REPOSITORY

    override suspend fun login(email: String, password: String): AuthResult {
        return try {
            supabase.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val session = supabase.auth.currentSessionOrNull()
            val userId = session?.user?.id ?: throw Exception("Login succeeded, but no session found.")

            val userDto = supabase.from("users").select {
                filter { eq("id", userId) }
            }.decodeSingle<UserDto>()

            val domainUser = User(
                id = userDto.id,
                email = userDto.email ?: email,
                username = userDto.username?: "username not fetched",
                fullName = userDto.fullName ?: "Unknown User",
                profileImageUrl = userDto.profilePhotoUrl
            )

            Log.d( "username","${userDto.username?:"nope"}" )


            AuthResult.Success(domainUser)

        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Invalid email or password.")
        }
    }

    override suspend fun signUp(email: String, password: String): AuthResult {
        return try {
            supabase.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            val sessionUser = supabase.auth.currentUserOrNull()
            if (sessionUser != null) {
                val user = User(id = sessionUser.id, email = email, fullName = "", username = "")
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Sign up succeeded, but could not retrieve user data.")
            }
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Signup failed.")
        }
    }

    override suspend fun saveName(userId: String, fullName: String, userName: String): Result<Unit> {
        return try {
            supabase.from("users").update(
                {
                    set("full_name", fullName)
                    set("username", userName)
                }
            ) {
                filter { eq("id", userId) }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to save name"))
        }
    }

    override suspend fun logout() {
        try {
            supabase.auth.signOut()
        } catch (e: Exception) {
            Log.e("Auth", "Error logging out of Supabase: ${e.message}")
        }
    }

    // SETTINGS REPOSITORY

    override suspend fun updateProfile(userId: String, fullName: String, email: String): Result<Unit> {
        return try {
            supabase.postgrest.from("users").update(
                {
                    set("full_name", fullName)
                }
            ) {
                filter { eq("id", userId) }
            }

            val currentEmail = supabase.auth.currentUserOrNull()?.email

            if (currentEmail != null && currentEmail != email) {
                try {
                    supabase.auth.updateUser {
                        this.email = email
                    }
                } catch (authEx: Exception) {
                    android.util.Log.e("ProfileUpdate", "Email update skipped/failed: ${authEx.message}")
                }
            }
            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Database failed to update name"))
        }
    }

    override suspend fun updatePassword(userId: String, newPassword: String): Result<Unit> {
        return try {
            supabase.auth.updateUser {
                password = newPassword
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to update password"))
        }
    }

    override suspend fun updateProfilePhoto(userId: String, imageBytes: ByteArray): Result<Unit> {
        return try {
            val fileName = "$userId/profile.jpg"
            val bucket = supabase.storage.from("avatars")

            bucket.upload(fileName, imageBytes) {
                upsert = true
            }

            val publicUrl = bucket.publicUrl(fileName)

            supabase.postgrest.from("users").update(
                {
                    set("profile_photo_url", publicUrl)
                }
            ) {
                filter { eq("id", userId) }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to upload profile photo"))
        }
    }

    // HELPER FUNCTIONS

    override suspend fun fetchCurrentUser(): User? {
        return try {
            val session = supabase.auth.currentSessionOrNull()
            val userId = session?.user?.id ?: return null
            val userEmail = session?.user?.email ?: ""

            val userDto = supabase.postgrest.from("users").select {
                filter { eq("id", userId) }
            }.decodeSingle<UserDto>()


            Log.d( "username","${userDto.username?:"nope"}" )

            User(
                id = userDto.id,
                email = userDto.email ?: userEmail,
                fullName = userDto.fullName ?: "Guest User",
                username = userDto.username ?: "Unknown",
                countriesVisited = userDto.countriesVisited ?: emptyList(),
                profileImageUrl = userDto.profilePhotoUrl
            )
        } catch (e: Exception) {
            null
        }
    }
}

