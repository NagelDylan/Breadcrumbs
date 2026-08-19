package com.example.breadcrumbs.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AppState(
    isLoggedIn: Boolean = false,
) {
    var isLoggedIn by mutableStateOf(isLoggedIn)

    fun logIn() {
        isLoggedIn = true
    }

    fun logOut() {
        isLoggedIn = false
    }
}
