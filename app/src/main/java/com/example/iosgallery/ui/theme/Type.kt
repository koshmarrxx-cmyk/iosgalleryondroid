package com.example.iosgallery.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Иерархия шрифтов, повторяющая Dynamic Type из iOS (размеры и трекинг SF Pro). */
object IosText {
    val LargeTitle = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.37.sp)
    val Title = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.35.sp)
    val Headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.41).sp)
    val Body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.41).sp)
    val Subheadline = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.24).sp)
    val Footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.08).sp)
    val Caption = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.06.sp)
}

val IosTypography = Typography(
    displaySmall = IosText.LargeTitle,
    headlineSmall = IosText.Title,
    titleLarge = IosText.Title,
    titleMedium = IosText.Headline,
    bodyLarge = IosText.Body,
    bodyMedium = IosText.Subheadline,
    bodySmall = IosText.Footnote,
    labelLarge = IosText.Headline,
    labelMedium = IosText.Footnote,
    labelSmall = IosText.Caption,
)
