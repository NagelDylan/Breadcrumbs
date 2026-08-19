package com.example.breadcrumbs.ui.screens.authentication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Cream = Color(0xFFF4F0E6)
private val Sage = Color(0xFF6B7E62)
private val BurntBrown = Color(0xFF2E1C15)
private val OutlineGray = Color(0xFFBDBDBD)

@Composable
fun AddNameScreen(
    onContinueClick: (String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "What's Your Name?",
            fontSize = 28.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "Full Name",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp)
        )

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            placeholder = { Text("John Smith", color = Color.Gray) },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Cream,
                unfocusedContainerColor = Cream,
                focusedBorderColor = Sage,
                unfocusedBorderColor = OutlineGray,
                cursorColor = BurntBrown,
                focusedTextColor = BurntBrown,
                unfocusedTextColor = BurntBrown
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(40.dp))
        Text(
            text = "How would you like your friends to find you?",
            fontSize = 14.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(40.dp))
        Text(
            text = "Username",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp)
        )
        OutlinedTextField(
            value = userName,
            onValueChange = { userName = it },
            placeholder = { Text("John_smith_23", color = Color.Gray) },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Cream,
                unfocusedContainerColor = Cream,
                focusedBorderColor = Sage,
                unfocusedBorderColor = OutlineGray,
                cursorColor = BurntBrown,
                focusedTextColor = BurntBrown,
                unfocusedTextColor = BurntBrown
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.weight(1f))


        Button(
            onClick = { onContinueClick(fullName.trim(), userName.trim()) },
            colors = ButtonDefaults.buttonColors(containerColor = Sage),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Continue", fontSize = 16.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}