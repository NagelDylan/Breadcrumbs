package com.example.breadcrumbs.ui.screens.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- Theme Colors ---
private val Cream = Color(0xFFF4F0E6)
private val Sage = Color(0xFF6B7E62)
private val BurntBrown = Color(0xFF2E1C15)
private val OutlineGray = Color(0xFFBDBDBD)

@Composable
fun CreateAccountScreen(
    errorMessage: String? = null,
    onSignUpClick: (String, String) -> Unit = { _, _ -> },
    onLoginClick: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Text(
            text = "Create your Account",
            fontSize = 28.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Email Field
        Text(
            text = "Email",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp)
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text("example@email.com", color = Color.Gray) },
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Password Field
        Text(
            text = "Choose a Password",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = BurntBrown,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 4.dp)
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = { Text("Min. 8 characters", color = Color.Gray) },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                val description = if (passwordVisible) "Hide password" else "Show password"

                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(imageVector = image, contentDescription = description, tint = Color.Gray)
                }
            },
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Add the Error Message Display
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        } else {
            // Keep the spacing consistent when there is no error
            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = { onSignUpClick(email.trim(), password.trim()) },
            colors = ButtonDefaults.buttonColors(containerColor = Sage),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Sign up with Email", fontSize = 16.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.height(16.dp))

        val footerText = buildAnnotatedString {
            append("Already have an Account? ")
            withStyle(style = SpanStyle(color = BurntBrown, fontWeight = FontWeight.Bold)) {
                append("Log In")
            }
        }

        Text(
            text = footerText,
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.clickable { onLoginClick() }
        )
    }
}

