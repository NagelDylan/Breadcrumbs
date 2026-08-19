package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun ProfileHeader(
    name: String,
    email: String,
) {
    Card(
        shape = MaterialTheme.shapes.medium, // Applies your 16.dp rounded corners
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface, // Pulls 'cream'
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Avatar Placeholder
            Box(
                modifier =
                    Modifier
                        .size(64.dp)
                        .clip(MaterialTheme.shapes.extraLarge) // Applies your CircleShape
                        // Using whisperMint for the placeholder background to keep it on-theme
                        .background(MaterialTheme.colorScheme.secondary),
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = name,
                    // Pulls Faustina SemiBold 26sp
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface, // Pulls 'burntBrown'
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = email,
                    // Pulls Lato Normal 16sp
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

@Composable
fun SettingsItem(
    text: String,
    onClick: () -> Unit = {},
    // trailingContent parameter so we can pass in what we want on the right
    trailingContent: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
        )
    },
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        trailingContent()
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        thickness = 1.dp,
    )
}




