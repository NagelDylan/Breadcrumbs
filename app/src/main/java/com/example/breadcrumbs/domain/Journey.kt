package com.example.breadcrumbs.domain

data class Journey(
    val id: String,
    val title: String,
    val dateRange: String,
    val description: String = "",
    val tabs: List<Tab>,
)

data class JourneyMember(
    val userId: String,
    val fullName: String,
    val username: String? = null,
    val profileImageUrl: String? = null,
    val role: String,
    val isCurrentUser: Boolean,
)
