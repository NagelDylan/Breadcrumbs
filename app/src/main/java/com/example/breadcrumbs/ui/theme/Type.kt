package com.example.breadcrumbs.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.breadcrumbs.R

@Composable
fun LatoFamily() =
    FontFamily(
        Font(R.font.lato_light, FontWeight.Light),
        Font(R.font.lato_light_italic, FontWeight.Light, FontStyle.Italic),
        Font(R.font.lato_regular, FontWeight.Normal),
        Font(R.font.lato_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.lato_bold, FontWeight.Bold),
        Font(R.font.lato_bold_italic, FontWeight.Bold, FontStyle.Italic),
        Font(R.font.lato_black, FontWeight.Black),
        Font(R.font.lato_black_italic, FontWeight.Black, FontStyle.Italic),
    )

@Composable
fun FaustinaFamily() =
    FontFamily(
        Font(R.font.faustina_regular, FontWeight.Normal),
        Font(R.font.faustina_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.faustina_medium, FontWeight.Medium),
        Font(R.font.faustina_medium_italic, FontWeight.Medium, FontStyle.Italic),
        Font(R.font.faustina_semi_bold, FontWeight.SemiBold),
        Font(R.font.faustina_semi_bold_italic, FontWeight.SemiBold, FontStyle.Italic),
        Font(R.font.faustina_bold, FontWeight.Bold),
        Font(R.font.faustina_bold_italic, FontWeight.Bold, FontStyle.Italic),
        Font(R.font.faustina_extra_bold, FontWeight.ExtraBold),
        Font(R.font.faustina_extra_bold_italic, FontWeight.ExtraBold, FontStyle.Italic),
    )

private val DefaultTypography = Typography()

@Composable
fun BreadcrumbsTypography(): Typography {
    val lato = LatoFamily()
    val faustina = FaustinaFamily()

    return Typography(
        titleLarge =
            TextStyle(
                fontFamily = faustina,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = faustina,
                fontWeight = FontWeight.SemiBold,
                fontSize = 26.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = faustina,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = lato,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            ),
    )
}
