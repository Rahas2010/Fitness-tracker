package com.rahas.healthtracker

import androidx.compose.ui.graphics.Color

// ==================== DATA MODELS ====================

data class UserProfile(
    val name: String = "User",
    val age: Int = 25,
    val height: Double = 175.0,
    val weight: Double = 70.0,
    val gender: String = "Not specified",
    val bloodType: String = "O+",
    val allergies: List<String> = emptyList(),
    val medicalConditions: List<String> = emptyList(),
    val emergencyContact: String = "",
    val emergencyPhone: String = "",
    val medicationsAllergies: List<String> = emptyList()
)

data class WorkoutSession(
    val id: String,
    val type: String,
    val duration: Int,
    val calories: Int,
    val date: String,
    val time: String,
    val heartRateAvg: Int,
    val distance: Double,
    val color: Color
)

data class SleepSession(
    val id: String,
    val date: String,
    val duration: Double,
    val quality: String,
    val deepSleep: Double,
    val remSleep: Double,
    val lightSleep: Double
)

data class Medication(
    val id: String,
    val name: String,
    val dosage: String,
    val frequency: String,
    val time: String,
    val color: Color,
    val reminder: Boolean,
    val prescriber: String = "",
    val reason: String = "",
    val refillDate: String = ""
)

data class HealthCheckpoint(
    val id: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val icon: String,
    val color: Color
)

// ==================== COLOR PALETTE ====================

object HealthColors {
    // Primary Colors
    val stepsOrange = Color(0xFFFF9500)
    val workoutOrange = Color(0xFFFF9500)
    val waterBlue = Color(0xFF2196F3)
    val hydrationBlue = Color(0xFF2196F3)
    val heartRed = Color(0xFFE53935)
    val caloriesRed = Color(0xFFE53935)
    val bodyTempRed = Color(0xFFE53935)
    val breathingPurple = Color(0xFF7B1FA2)
    val mindsoulMint = Color(0xFF26A69A)
    val sleepIndigo = Color(0xFF3F51B5)
    val standingGreen = Color(0xFF4CAF50)
    val oxygenCyan = Color(0xFF00BCD4)
    val cycleTrackingPink = Color(0xFFE91E63)
    val hearingOrange = Color(0xFFFFA500)

    // Neutral Colors
    val black = Color(0xFF000000)
    val white = Color(0xFFFFFFFF)

    // Gray Scale
    val gray1 = Color(0xFFF5F5F5)
    val gray2 = Color(0xFFEEEEEE)
    val gray3 = Color(0xFFE0E0E0)
    val gray5 = Color(0xFFBDBDBD)
    val gray6 = Color(0xFF9E9E9E)
}