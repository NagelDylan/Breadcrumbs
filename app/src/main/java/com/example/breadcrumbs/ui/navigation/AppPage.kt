package com.example.breadcrumbs.ui.navigation

import com.example.breadcrumbs.R

enum class AppPage(
    val route: String,
    val label: String,
    val icon: Int,
) {
    Home("home", "Home", R.drawable.house),
    Map("map", "Map", R.drawable.map_icon),
    Friends("friends", "Friends", R.drawable.users),
    Profile("profile", "Profile", R.drawable.user),
}
