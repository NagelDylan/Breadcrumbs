package com.example.breadcrumbs.ui.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.breadcrumbs.R
import com.example.breadcrumbs.ui.components.DialogPrimaryButton
import com.example.breadcrumbs.ui.components.DialogSecondaryButton
import com.example.breadcrumbs.ui.components.JourneyCard
import com.example.breadcrumbs.ui.navigation.JourneyRoutes
import com.example.breadcrumbs.viewmodels.HomeViewModel

@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel,
) {
    val journeys by viewModel.journeys.collectAsState()
    val createJourneyError by viewModel.createJourneyError.collectAsState()
    val creatingJourney by viewModel.creatingJourney.collectAsState()
    var showCreateJourneyDialog by remember { mutableStateOf(false) }

    Box(
        modifier =
            Modifier
                .fillMaxSize(),
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 112.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Your Journeys",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    IconButton(
                        onClick = {
                            viewModel.clearCreateJourneyError()
                            showCreateJourneyDialog = true
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.plus),
                            contentDescription = "Add journey",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            if (journeys.isEmpty()) {
                item {
                    Card(
                        onClick = {
                            viewModel.clearCreateJourneyError()
                            showCreateJourneyDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp, pressedElevation = 4.dp),
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "Add your first journey",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Icon(
                                painter = painterResource(R.drawable.plus),
                                contentDescription = "Add journey",
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        journeys.forEach { journey ->
                            val photos = viewModel.getPhotosForJourney(journey.id)
                            JourneyCard(
                                title = journey.title,
                                desc = journey.dateRange,
                                photos = photos,
                                onClick = {
                                    navController.navigate(JourneyRoutes.detail(journey.id))
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showCreateJourneyDialog) {
            CreateJourneyDialog(
                onDismiss = {
                    viewModel.clearCreateJourneyError()
                    showCreateJourneyDialog = false
                },
                errorMessage = createJourneyError,
                isCreating = creatingJourney,
                onConfirm = { name, description, photoUris ->
                    viewModel.createJourney(name, description, photoUris) { createdJourney ->
                        showCreateJourneyDialog = false
                        navController.navigate(JourneyRoutes.detail(createdJourney.id))
                    }
                }
            )
        }
    }
}

@Composable
fun CreateJourneyDialog(
    onDismiss: () -> Unit,
    errorMessage: String? = null,
    isCreating: Boolean = false,
    onConfirm: (name: String, description: String, photoUris: List<String>) -> Unit,
) {
    var journeyName by remember { mutableStateOf("") }
    var journeyDescription by remember { mutableStateOf("") }
    var selectedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
        }
        selectedPhotos = uris
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Create Journey",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = journeyName,
                    onValueChange = { journeyName = it },
                    label = { Text("Journey Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = journeyDescription,
                    onValueChange = { journeyDescription = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCreating,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.plus),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Add Photos (${selectedPhotos.size})")
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        enabled = !isCreating,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    DialogPrimaryButton(
                        text = "Create",
                        enabled = journeyName.isNotBlank() && !isCreating,
                        onClick = {
                            if (journeyName.isNotBlank()) {
                                onConfirm(
                                    journeyName,
                                    journeyDescription,
                                    selectedPhotos.map { it.toString() }
                                )
                            }
                        },
                    ) {
                        if (isCreating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }
}
