package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.local.TopicType

val ObsidianBg = Color(0xFF0B0F17)
val SurfaceLow = Color(0xFF101622)
val SurfaceCard = Color(0xFF141C2B)
val SurfaceElevated = Color(0xFF1C2638)
val SurfaceHighest = Color(0xFF243147)
val BorderSubtle = Color(0xFF26334A)
val BorderActive = Color(0xFF3B5070)

val CyanAccent = Color(0xFF38BDF8)
val CyanContainer = Color(0xFF0C2A3D)
val IndigoAccent = Color(0xFF818CF8)
val IndigoContainer = Color(0xFF1E224A)
val EmeraldAccent = Color(0xFF10B981)
val EmeraldContainer = Color(0xFF0D2E25)
val AmberAccent = Color(0xFFF59E0B)
val AmberContainer = Color(0xFF33240C)
val CoralRedAccent = Color(0xFFF43F5E)
val CoralRedContainer = Color(0xFF38131E)
val TelegramBlue = Color(0xFF2AABEE)
val VioletAccent = Color(0xFFC084FC)
val TealAccent = Color(0xFF2DD4BF)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

fun topicTypeColor(type: TopicType): Color = when (type) {
    TopicType.ECONOMICS -> EmeraldAccent
    TopicType.PSYCHOLOGY -> VioletAccent
    TopicType.MATH -> AmberAccent
    TopicType.PROGRAMMING_ALGORITHMS -> CyanAccent
    TopicType.MACHINE_LEARNING -> IndigoAccent
}

fun difficultyColor(difficulty: Int): Color = when (difficulty.coerceIn(1, 5)) {
    1 -> EmeraldAccent
    2 -> TealAccent
    3 -> CyanAccent
    4 -> AmberAccent
    else -> CoralRedAccent
}

fun difficultyLabel(difficulty: Int): String = when (difficulty.coerceIn(1, 5)) {
    1 -> "Базовая"
    2 -> "Лёгкая"
    3 -> "Средняя"
    4 -> "Сложная"
    else -> "Хардкор"
}
