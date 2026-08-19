package com.example.breadcrumbs.ui.navigation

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
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState

@Composable
fun BottomNavBar(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // OUTER CONTAINER (border + shadow on background)
        Box(
            modifier =
                Modifier
                    .wrapContentWidth()
                    .padding(vertical = 20.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = colorScheme.onBackground.copy(alpha = 0.3f),
                        spotColor = colorScheme.onBackground.copy(alpha = 0.3f),
                    )
                    .background(
                        color = colorScheme.tertiary,
                        shape = CircleShape,
                    )
                    .padding(4.dp),
        ) {
            Surface(
                modifier = Modifier.wrapContentWidth(),
                shape = RoundedCornerShape(50.dp),
                color = colorScheme.secondary,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier =
                        Modifier
                            .wrapContentWidth()
                            .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppPage.entries.forEach { page ->
                        val isSelected = page.route == currentRoute

                        NavBarItem(
                            icon = page.icon,
                            selected = isSelected,
                            onClick = {
                                if (!isSelected) {
                                    navController.navigate(page.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NavBarItem(
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(48.dp)
                .background(
                    color = if (selected) Color.White else Color.Transparent,
                    shape = CircleShape,
                ),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint =
                if (selected) {
                    colorScheme.onBackground
                } else {
                    colorScheme.onBackground.copy(alpha = 0.8f)
                },
            modifier = Modifier.size(24.dp),
        )
    }
}
