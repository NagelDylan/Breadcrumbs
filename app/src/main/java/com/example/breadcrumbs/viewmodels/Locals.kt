package com.example.breadcrumbs.viewmodels

import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppState = staticCompositionLocalOf<AppState> { error("AppState not provided") }
