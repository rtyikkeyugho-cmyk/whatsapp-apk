package com.example.ui.util

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AvatarColors
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

fun formatChatTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            "Yesterday"
        }
        else -> {
            SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        }
    }
}

fun formatMessageTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Now"
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}

fun formatDuration(durationSec: Long): String {
    if (durationSec <= 0L) return "Missed"
    val mins = durationSec / 60L
    val secs = durationSec % 60L
    return if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.getDefault())
    }
}

fun avatarColorFor(seed: String): Color {
    val index = abs(seed.hashCode()) % AvatarColors.size
    return AvatarColors[index]
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF005C4B)): Color {
    return try {
        val clean = hex.removePrefix("#")
        if (clean.length == 6) {
            Color(android.graphics.Color.parseColor("#$clean"))
        } else {
            fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
