package com.nu.sem5prep.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.nu.sem5prep.R

val NotoNastaliqUrdu = FontFamily(
    Font(R.font.noto_nastaliq_urdu_regular, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu_bold, FontWeight.Bold)
)

fun isUrduCourse(code: String?): Boolean =
    code?.trim()?.equals("GEN-128", ignoreCase = true) == true
