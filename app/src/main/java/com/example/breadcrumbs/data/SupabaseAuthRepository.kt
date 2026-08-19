package com.example.breadcrumbs.data

import com.example.breadcrumbs.data.cloud.UserDto
import com.example.breadcrumbs.domain.AuthResult
import com.example.breadcrumbs.domain.JourneyPrivacy
import com.example.breadcrumbs.domain.User
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from

class SupabaseAuthRepository {

    suspend fun authenticateUser(email: String, password: String): AuthResult {
        return try {
            SupabaseModule.client.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }

            val session = SupabaseModule.client.auth.currentSessionOrNull()
            val authUser = session?.user

            if (authUser == null) {
                return AuthResult.Error("Login succeeded but no user session was found.")
            }
            val userProfile = SupabaseModule.client.from("users").select {
                filter { eq("id", authUser.id) }
            }.decodeSingle<UserDto>()

            AuthResult.Success(
                user = User(
                    id = authUser.id,
                    fullName = userProfile.fullName ?: authUser.userMetadata?.get("full_name")?.toString()?.trim('"') ?: "",
                    email = authUser.email ?: email,
                    username = userProfile.username ?: "Unknown",
                    profileImageUrl = userProfile.profilePhotoUrl ?: authUser.userMetadata?.get("profile_photo_url")?.toString()?.trim('"'),
                    allowNotifications = true,
                    profileVisibilityEnabled = true,
                    defaultJourneyPrivacy = JourneyPrivacy.PUBLIC
                )
            )

        } catch (t: Throwable) {
            AuthResult.Error(t.message ?: "Login failed.")
        }
    }

    suspend fun signOut() {
        SupabaseModule.client.auth.signOut()
    }
}