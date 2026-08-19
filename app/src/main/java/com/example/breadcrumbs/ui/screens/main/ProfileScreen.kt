package com.example.breadcrumbs.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.breadcrumbs.R
import com.example.breadcrumbs.domain.User
import com.example.breadcrumbs.ui.components.SettingsDivider
import com.example.breadcrumbs.ui.components.SettingsGroup
import com.example.breadcrumbs.ui.components.SettingsItem

@Composable
fun ProfileScreen(
    currentUser: User?,
    onNavigateToEditProfile: () -> Unit,
    onLogoutClick: () -> Unit,
    onHelpClick: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit
) {
    var notificationsEnabled by remember { mutableStateOf(true) }
    var profileVisibilityEnabled by remember { mutableStateOf(false) }

    val privacyOptions = listOf("Friends", "Anyone", "Private")
    var privacyIndex by remember { mutableIntStateOf(0) }
    val currentPrivacy = privacyOptions[privacyIndex]

    val displayName = currentUser?.fullName ?: "Guest User"
    val displayEmail = currentUser?.email ?: ""
    val userName = ("@" + currentUser?.username) ?: "null for username"
    val displayInitial = displayName.firstOrNull()?.uppercase() ?: "G"
    val displayPhotoUrl = currentUser?.profileImageUrl

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        ProfileHeaderCentered(
            initial = displayInitial,
            name = displayName,
            email = userName,
            photoUrl = displayPhotoUrl,
            onEditClick = onNavigateToEditProfile,
        )

        Spacer(modifier = Modifier.height(32.dp))

        SettingsGroup {
            SettingsItem(
                text = "Allow notifications",
                onClick = { notificationsEnabled = !notificationsEnabled },
                trailingContent = {
                    if (notificationsEnabled) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Enabled",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        EmptyCircle()
                    }
                },
            )

            SettingsDivider()

            SettingsItem(
                text = "Profile visibility",
                onClick = { profileVisibilityEnabled = !profileVisibilityEnabled },
                trailingContent = {
                    if (profileVisibilityEnabled) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Enabled",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        EmptyCircle()
                    }
                },
            )

            SettingsDivider()
        }

        Spacer(modifier = Modifier.height(24.dp))

        SettingsGroup {
            SettingsItem(
                text = "Privacy Policy",
                onClick = onNavigateToPrivacyPolicy
            )
            SettingsDivider()
            SettingsItem(text = "Help", onClick = onHelpClick)
            SettingsDivider()
            SettingsItem(
                text = "Logout",
                onClick = onLogoutClick,
            )
        }
    }
}

@Composable
fun EmptyCircle() {
    Box(
        modifier =
            Modifier
                .size(24.dp)
                .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), CircleShape),
    )
}

@Composable
fun ProfileHeaderCentered(
    initial: String,
    name: String,
    email: String,
    photoUrl: String?,
    onEditClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = photoUrl ?: R.drawable.blank_profile,
            contentDescription = "Profile Picture",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Button(
            onClick = onEditClick,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
            shape = RoundedCornerShape(50),
        ) {
            Text(
                text = "Edit Profile",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}
