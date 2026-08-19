package com.example.breadcrumbs.ui.screens.authentication

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.breadcrumbs.R
import com.example.breadcrumbs.viewmodels.AuthViewModel
import com.example.breadcrumbs.viewmodels.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val Cream = Color(0xFFF4F0E6)
private val Sage = Color(0xFF6B7E62)
private val WhisperMint = Color(0xFFE0E5DD)
private val BurntBrown = Color(0xFF2E1C15)

@Composable
fun AddProfilePictureScreen(
    onContinueClick: () -> Unit = {},
    onSkipClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    viewModel: AuthViewModel
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isUploading by remember { mutableStateOf(false) }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                selectedImageUri = uri
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurntBrown)
            }
            Text(
                text = "Skip",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = BurntBrown,
                modifier = Modifier.clickable { onSkipClick() }.padding(8.dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Add a Profile Picture",
            fontSize = 28.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(60.dp))

        // Photo Placeholder OR The Selected Image
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(WhisperMint)
                .clickable {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
        ) {
            if (selectedImageUri != null) {
                // Display the selected image
                AsyncImage(
                    model = selectedImageUri,
                    contentDescription = "Selected Profile Picture",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Display the placeholder icon
                Icon(
                    painter = painterResource(id = R.drawable.ic_add_profile),
                    contentDescription = "Upload Profile Picture",
                    modifier = Modifier.size(128.dp),
                    tint = Sage
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                if (selectedImageUri != null) {
                    isUploading = true
                    // Safely read the bytes on a background thread so the UI doesn't freeze
                    coroutineScope.launch(Dispatchers.IO) {
                        val inputStream = context.contentResolver.openInputStream(selectedImageUri!!)
                        val bytes = inputStream?.readBytes()
                        inputStream?.close()

                        if (bytes != null) {
                            viewModel.saveProfilePhoto(bytes) {
                                isUploading = false
                                onContinueClick()
                            }
                        }
                    }
                } else {
                    onSkipClick()
                }
            },
            enabled = !isUploading,
            colors = ButtonDefaults.buttonColors(containerColor = Sage),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            if (isUploading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    text = if (selectedImageUri != null) "Save & Continue" else "Continue",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}