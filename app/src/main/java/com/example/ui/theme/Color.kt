package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.local.TopicType

// Refined deep navy tonal surfaces (Telegram dark blue + AI Studio calm layering)
val ObsidianBg = Color(0xFF0A1120)
val SurfaceLow = Color(0xFF0D1628)
val SurfaceCard = Color(0xFF111C31)
val SurfaceElevated = Color(0xFF16233C)
val SurfaceHighest = Color(0xFF1D2D4C)
val DividerHairline = Color(0xFF1B2A45)
val BorderSubtle = Color(0xFF1E2E4A)
val BorderActive = Color(0xFF3A5684)

// Primary white & single calm sky-blue accent (~80% white, ~20% sky blue)
val WhiteAccent = Color(0xFFF8FAFC)
val CyanAccent = Color(0xFF7DD3FC)
val CyanContainer = Color(0xFF122740)

// Unified monochrome white / light-blue / neutral-gray tokens
val IndigoAccent = Color(0xFFBAE6FD)
val IndigoContainer = Color(0xFF13253D)
val EmeraldAccent = Color(0xFFF1F5F9)
val EmeraldContainer = Color(0xFF15233A)
val AmberAccent = Color(0xFFCBD5E1)
val AmberContainer = Color(0xFF142238)
val CoralRedAccent = Color(0xFF8C9BB3) // Neutral muted gray for delete & warnings
val CoralRedContainer = Color(0xFF192539)
val TelegramBlue = Color(0xFF7DD3FC)
val VioletAccent = Color(0xFFE2E8F0)
val TealAccent = Color(0xFF93C5FD)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF9FB0C9)
val TextMuted = Color(0xFF667A9A)

fun topicTypeColor(type: TopicType): Color = when (type) {
    TopicType.ECONOMICS -> TextPrimary
    TopicType.PSYCHOLOGY -> TextPrimary
    TopicType.MATH -> TextPrimary
    TopicType.PROGRAMMING_ALGORITHMS -> CyanAccent
    TopicType.MACHINE_LEARNING -> CyanAccent
}

fun difficultyColor(difficulty: Int): Color = when (difficulty.coerceIn(1, 5)) {
    1 -> TextMuted
    2 -> TextSecondary
    3 -> TextPrimary
    4 -> IndigoAccent
    else -> CyanAccent
}

fun difficultyLabel(difficulty: Int): String = when (difficulty.coerceIn(1, 5)) {
    1 -> "Базовая"
    2 -> "Лёгкая"
    3 -> "Средняя"
    4 -> "Сложная"
    else -> "Хардкор"
}
