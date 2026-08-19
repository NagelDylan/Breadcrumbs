package com.example.breadcrumbs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.breadcrumbs.R

@Composable
fun FloatingActionButtons(
    onShareClick: () -> Unit,
    onAddPhotosClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(

        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Share button
        FloatingButton(
            onClick = onShareClick,
            icon = R.drawable.share,
            contentDescription = "Share journey"
        )

        // Add photos button
        FloatingButton(
            onClick = onAddPhotosClick,
            icon = R.drawable.plus,
            contentDescription = "Add photos"
        )
    }
}

@Composable
private fun FloatingButton(
    onClick: () -> Unit,
    icon: Int,
    contentDescription: String,
) {
    // Outer container with white border and shadow
    Box(
        modifier = Modifier
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                spotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
            )
            .background(
                color = MaterialTheme.colorScheme.tertiary,
                shape = CircleShape,
            )
            .padding(4.dp),
    ) {
        // Inner container
        Surface(
            modifier = Modifier.wrapContentWidth(),
            shape = RoundedCornerShape(50.dp),
            color = colorScheme.secondary,
            shadowElevation = 4.dp,

        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
