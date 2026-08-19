package com.example.breadcrumbs.ui.screens.authentication
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.breadcrumbs.R

private val Cream = Color(0xFFF4F0E6)
private val Sage = Color(0xFF6B7E62)
private val WhisperMint = Color(0xFFE0E5DD)
private val BurntBrown = Color(0xFF2E1C15)

@Composable
fun LandingScreen(
    onCreateAccountClick: () -> Unit = {},
    onLoginClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))

        //  Logo & Title
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.breadcrumbslogo),
                contentDescription = "Breadcrumbs App Logo",
                modifier = Modifier.size(160.dp)
            )

            Text(
                text = "Breadcrumbs",
                fontSize = 40.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                color = BurntBrown
            )
        }

        Spacer(modifier = Modifier.weight(0.5f))

        Text(
            text = "Where will your trail lead?",
            textAlign = TextAlign.Center,
            color = BurntBrown,
            fontSize = 18.sp,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        //  Buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onCreateAccountClick,
                colors = ButtonDefaults.buttonColors(containerColor = Sage),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Create an account",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }

            Button(
                onClick = onLoginClick,
                colors = ButtonDefaults.buttonColors(containerColor = WhisperMint),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "Login to Breadcrumbs",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = BurntBrown
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
