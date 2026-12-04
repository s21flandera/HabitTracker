package com.example.habittracker.ui.components

import androidx.compose.ui.graphics.Color

fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color.Gray
    }
}