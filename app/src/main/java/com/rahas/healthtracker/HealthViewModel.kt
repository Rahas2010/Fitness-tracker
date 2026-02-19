package com.rahas.healthtracker

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.ActivityCompat
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.fitness.Fitness
import com.google.android.gms.fitness.FitnessOptions
import com.google.android.gms.fitness.data.*
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

// ==================== DATA MODELS ====================

/**
 * Represents a Bluetooth device found during scanning
 */
data class FoundDevice(
    val name: String,
    val address: String,
    val device: BluetoothDevice,
    val rssi: Int = 0,
    val isOmronDevice: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis()
)

/**
 * Represents a single weight measurement record
 */
data class WeightRecord(
    val weight: Double,
    val timestamp: Long,
    val dateString: String,
    val bmi: Double = 0.0,
    val bodyFat: Double = 0.0,
    val muscleMass: Double = 0.0,
    val waterPercentage: Double = 0.0,
    val visceralFat: Double = 0.0,
    val boneMass: Double = 0.0,
    val metabolicAge: Int = 0,
    val source: String = "manual"
)

/**
 * Represents weekly health summary statistics
 */
data class WeeklySummary(
    val weightLost: Double,
    val avgSleep: Double,
    val avgSteps: Int,
    val avgWater: Double,
    val avgHeartRate: Int,
    val totalCaloriesBurned: Int = 0,
    val totalWorkouts: Int = 0,
    val avgMood: Float = 3.5f,
    val streakDays: Int = 0,
    val bestDay: String = "",
    val totalActiveMinutes: Int = 0,
    val avgStressLevel: Float = 2.5f
)

/**
 * Represents body composition metrics
 */
data class BodyComposition(
    val metric: String,
    val value: Double,
    val unit: String,
    val status: String,
    val trend: String = "stable",
    val percentChange: Double = 0.0,
    val healthyRangeMin: Double = 0.0,
    val healthyRangeMax: Double = 100.0,
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * Represents a sleep session record
 */
data class SleepRecord(
    val date: String,
    val duration: Double,
    val quality: String,
    val deepSleep: Double = 0.0,
    val lightSleep: Double = 0.0,
    val remSleep: Double = 0.0,
    val awakeTime: Double = 0.0,
    val sleepScore: Int = 0,
    val bedTime: String = "",
    val wakeTime: String = "",
    val heartRateDuringSleep: Int = 0,
    val respiratoryRate: Double = 0.0,
    val sleepLatency: Int = 0,
    val disturbances: Int = 0
)

/**
 * Represents daily activity metrics
 */
data class ActivityRecord(
    val date: String,
    val steps: Int,
    val distance: Double = 0.0,
    val caloriesBurned: Int = 0,
    val activeMinutes: Int = 0,
    val floorsClimbed: Int = 0,
    val hourlySteps: List<Int> = emptyList(),
    val moveGoalProgress: Float = 0f,
    val exerciseGoalProgress: Float = 0f,
    val standGoalProgress: Float = 0f
)

/**
 * Represents heart rate measurement
 */
data class HeartRateRecord(
    val timestamp: Long,
    val bpm: Int,
    val type: String = "resting",
    val zone: String = "normal",
    val variability: Int = 0,
    val confidence: Float = 1.0f
)

/**
 * Represents a workout session
 */
data class WorkoutRecord(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val name: String,
    val startTime: Long,
    val endTime: Long,
    val duration: Int,
    val caloriesBurned: Int,
    val avgHeartRate: Int = 0,
    val maxHeartRate: Int = 0,
    val distance: Double = 0.0,
    val steps: Int = 0,
    val elevationGain: Double = 0.0,
    val avgPace: Double = 0.0,
    val notes: String = ""
)

/**
 * Represents nutrition/food intake
 */
data class NutritionRecord(
    val date: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fiber: Double = 0.0,
    val sugar: Double = 0.0,
    val sodium: Double = 0.0,
    val water: Double = 0.0,
    val meals: List<MealRecord> = emptyList()
)

/**
 * Represents a single meal
 */
data class MealRecord(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val time: String,
    val foods: List<String> = emptyList()
)

/**
 * Represents an achievement/badge
 */
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val unlockedAt: Long? = null,
    val progress: Float = 0f,
    val category: String = "general",
    val tier: String = "bronze"
)

/**
 * Represents a health insight/tip
 */
data class HealthInsight(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val category: String,
    val priority: Int = 0,
    val actionable: Boolean = true,
    val iconEmoji: String = "💡",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Represents user goals
 */
data class HealthGoal(
    val id: String = UUID.randomUUID().toString(),
    val type: String,
    val target: Double,
    val current: Double,
    val unit: String,
    val deadline: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)

/**
 * Represents medication/supplement tracking
 */
data class MedicationRecord(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dosage: String,
    val frequency: String,
    val times: List<String>,
    val takenToday: Boolean = false,
    val notes: String = ""
)

/**
 * Represents menstrual cycle tracking
 */
data class CycleRecord(
    val startDate: String,
    val endDate: String? = null,
    val cycleLength: Int = 28,
    val periodLength: Int = 5,
    val symptoms: List<String> = emptyList(),
    val mood: String = "",
    val notes: String = ""
)

/**
 * Represents stress/mindfulness data
 */
data class MindfulnessRecord(
    val date: String,
    val stressLevel: Float,
    val mindfulMinutes: Int = 0,
    val breathingSessions: Int = 0,
    val moodScore: Float = 3f,
    val journalEntry: String = ""
)

// ==================== MAIN VIEWMODEL ====================

class HealthViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val context = application.applicationContext

    companion object {
        private const val TAG = "HealthTracker"
        private const val PREFS_NAME = "health_tracker_prefs"

        // Bluetooth UUIDs
        val WEIGHT_SCALE_SERVICE: UUID = UUID.fromString("0000181D-0000-1000-8000-00805f9b34fb")
        val WEIGHT_MEASUREMENT_CHAR: UUID = UUID.fromString("00002A9D-0000-1000-8000-00805f9b34fb")
        val BODY_COMPOSITION_SERVICE: UUID = UUID.fromString("0000181B-0000-1000-8000-00805f9b34fb")
        val BODY_COMPOSITION_CHAR: UUID = UUID.fromString("00002A9C-0000-1000-8000-00805f9b34fb")
        val CCC_DESCRIPTOR: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        val OMRON_NAME_PATTERNS = listOf(
            "BLESmart_", "Omron", "OMRON", "HN-300", "HN300",
            "HBF-", "BCM-", "HEM-", "BP7", "Evolv"
        )

        // Preference Keys
        const val PREF_IS_FIRST_RUN = "is_first_run"
        const val PREF_USER_HEIGHT_FT = "user_height_ft"
        const val PREF_USER_HEIGHT_IN = "user_height_in"
        const val PREF_USER_HEIGHT_CM = "user_height_cm"
        const val PREF_USER_AGE = "user_age"
        const val PREF_USER_GENDER = "user_gender"
        const val PREF_USER_BIRTH_DATE = "user_birth_date"
        const val PREF_WEIGHT_GOAL = "weight_goal"
        const val PREF_START_WEIGHT = "start_weight"
        const val PREF_WEIGHT_HISTORY = "weight_history"
        const val PREF_SAVED_DEVICE_ADDRESS = "saved_device_address"
        const val PREF_SAVED_DEVICE_NAME = "saved_device_name"
        const val PREF_AUTO_SYNC = "auto_sync"
        const val PREF_UNITS_METRIC = "units_metric"
        const val PREF_DARK_MODE = "dark_mode"
        const val PREF_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val PREF_DAILY_REMINDER_TIME = "daily_reminder_time"
        const val PREF_STEP_GOAL = "step_goal"
        const val PREF_WATER_GOAL = "water_goal"
        const val PREF_SLEEP_GOAL = "sleep_goal"
        const val PREF_CALORIE_GOAL = "calorie_goal"

        // Health Constants
        const val DEFAULT_STEP_GOAL = 10000
        const val DEFAULT_WATER_GOAL = 2.5
        const val DEFAULT_SLEEP_GOAL = 8.0
        const val DEFAULT_CALORIE_GOAL = 2000
        const val BMI_UNDERWEIGHT = 18.5
        const val BMI_NORMAL = 24.9
        const val BMI_OVERWEIGHT = 29.9
    }

    // ==================== STATE VARIABLES ====================

    // User Profile
    var isFirstRun = mutableStateOf(true)
    var userHeightFt = mutableStateOf(5)
    var userHeightIn = mutableStateOf(8)
    var userHeightCm = mutableStateOf(172.0)
    var userAge = mutableStateOf(25)
    var userGender = mutableStateOf("Male")
    var userBirthDate = mutableStateOf("")
    var userName = mutableStateOf("User")
    var userProfileImage = mutableStateOf<String?>(null)

    // Weight & Body
    var weightGoal = mutableStateOf(70.0)
    var startWeight = mutableStateOf(78.5)
    var lastWeight = mutableStateOf(77.0)
    var bmiValue = mutableStateOf(0.0)
    var bmiCategory = mutableStateOf("Normal")
    var bodyFatPercentage = mutableStateOf(22.0)
    var muscleMass = mutableStateOf(58.0)
    var waterPercentage = mutableStateOf(55.0)
    var visceralFat = mutableStateOf(8.0)
    var boneMass = mutableStateOf(3.2)
    var metabolicAge = mutableStateOf(25)
    var basalMetabolicRate = mutableStateOf(1650)

    // Activity & Fitness
    var todaySteps = mutableStateOf(0)
    var stepGoal = mutableStateOf(DEFAULT_STEP_GOAL)
    var todayDistance = mutableStateOf(0.0)
    var todayCaloriesBurned = mutableStateOf(0)
    var todayActiveMinutes = mutableStateOf(0)
    var todayFloorsClimbed = mutableStateOf(0)
    var currentHeartRate = mutableStateOf(72)
    var restingHeartRate = mutableStateOf(65)
    var maxHeartRate = mutableStateOf(190)
    var heartRateVariability = mutableStateOf(45)

    // Sleep
    var lastNightSleep = mutableStateOf(7.5)
    var sleepGoal = mutableStateOf(DEFAULT_SLEEP_GOAL)
    var sleepQuality = mutableStateOf("Good")
    var sleepScore = mutableStateOf(82)
    var avgSleepDuration = mutableStateOf(7.2)
    var deepSleepPercentage = mutableStateOf(20.0)
    var remSleepPercentage = mutableStateOf(25.0)
    var sleepConsistencyScore = mutableStateOf(75)

    // Hydration
    var waterIntake = mutableStateOf(0.0)
    var waterGoal = mutableStateOf(DEFAULT_WATER_GOAL)
    var lastWaterIntakeTime = mutableStateOf<Long?>(null)
    var dailyWaterLog = mutableStateOf<List<Pair<Long, Double>>>(emptyList())

    // Nutrition
    var todayCalories = mutableStateOf(0)
    var calorieGoal = mutableStateOf(DEFAULT_CALORIE_GOAL)
    var todayProtein = mutableStateOf(0.0)
    var todayCarbs = mutableStateOf(0.0)
    var todayFat = mutableStateOf(0.0)
    var todayFiber = mutableStateOf(0.0)
    var proteinGoal = mutableStateOf(120.0)
    var carbsGoal = mutableStateOf(250.0)
    var fatGoal = mutableStateOf(65.0)

    // Mindfulness & Stress
    var currentStressLevel = mutableStateOf(3.0f)
    var todayMindfulMinutes = mutableStateOf(0)
    var currentMood = mutableStateOf("😊")
    var moodScore = mutableStateOf(4)

    // History & Records
    var weightHistory = mutableStateOf<List<WeightRecord>>(emptyList())
    var sleepHistory = mutableStateOf<List<SleepRecord>>(emptyList())
    var activityHistory = mutableStateOf<List<ActivityRecord>>(emptyList())
    var heartRateHistory = mutableStateOf<List<HeartRateRecord>>(emptyList())
    var workoutHistory = mutableStateOf<List<WorkoutRecord>>(emptyList())
    var nutritionHistory = mutableStateOf<List<NutritionRecord>>(emptyList())

    // Body Composition
    var bodyComposition = mutableStateOf(listOf(
        BodyComposition("Body Fat", 24.5, "%", "Normal", "decreasing", -0.5, 10.0, 25.0),
        BodyComposition("Muscle Mass", 58.2, "kg", "Good", "increasing", 0.3, 40.0, 70.0),
        BodyComposition("Water", 55.0, "%", "Optimal", "stable", 0.0, 45.0, 65.0),
        BodyComposition("Visceral Fat", 8.0, "level", "Healthy", "stable", 0.0, 1.0, 12.0),
        BodyComposition("Bone Mass", 3.2, "kg", "Normal", "stable", 0.0, 2.5, 4.0),
        BodyComposition("BMR", 1650.0, "kcal", "Normal", "stable", 0.0, 1400.0, 2000.0)
    ))

    // Weekly Summary
    var weeklySummary = mutableStateOf(WeeklySummary(
        weightLost = 0.5,
        avgSleep = 7.2,
        avgSteps = 8500,
        avgWater = 2.1,
        avgHeartRate = 72,
        totalCaloriesBurned = 14500,
        totalWorkouts = 4,
        streakDays = 5,
        totalActiveMinutes = 180
    ))

    // Achievements
    var achievements = mutableStateOf(listOf(
        Achievement("first_weight", "First Weigh-in", "Record your first weight", "⚖️", System.currentTimeMillis(), 1f, "weight", "bronze"),
        Achievement("step_master", "Step Master", "Walk 10,000 steps in a day", "👟", null, 0.84f, "activity", "silver"),
        Achievement("hydration_hero", "Hydration Hero", "Meet water goal 7 days straight", "💧", null, 0.57f, "hydration", "gold"),
        Achievement("sleep_champion", "Sleep Champion", "Get 8+ hours of sleep", "🌙", System.currentTimeMillis(), 1f, "sleep", "bronze"),
        Achievement("workout_warrior", "Workout Warrior", "Complete 10 workouts", "💪", null, 0.4f, "workout", "silver"),
        Achievement("consistency_king", "Consistency King", "Log in 30 days straight", "👑", null, 0.17f, "general", "platinum")
    ))

    // Health Insights
    var healthInsights = mutableStateOf(listOf(
        HealthInsight(
            title = "Great Sleep Pattern",
            description = "You've been sleeping consistently this week. Keep it up!",
            category = "sleep",
            priority = 1,
            iconEmoji = "🌙"
        ),
        HealthInsight(
            title = "Stay Hydrated",
            description = "You're 500ml behind your water goal. Time for a glass!",
            category = "hydration",
            priority = 2,
            iconEmoji = "💧"
        ),
        HealthInsight(
            title = "Weight Trend",
            description = "You've lost 1.5kg this month. Excellent progress!",
            category = "weight",
            priority = 1,
            iconEmoji = "📉"
        )
    ))

    // Goals
    var activeGoals = mutableStateOf<List<HealthGoal>>(emptyList())

    // UI State
    var statusMessage = mutableStateOf("")
    var isLoading = mutableStateOf(false)
    var errorMessage = mutableStateOf<String?>(null)
    var successMessage = mutableStateOf<String?>(null)
    var selectedTab = mutableStateOf(0)
    var showOnboarding = mutableStateOf(false)

    // Bluetooth State
    var isScanning = mutableStateOf(false)
    var connectedDevice = mutableStateOf<BluetoothDevice?>(null)
    var connectionStatus = mutableStateOf("Not Connected")
    var foundDevices = mutableStateOf<List<FoundDevice>>(emptyList())
    var debugLog = mutableStateOf<List<String>>(emptyList())
    var savedDeviceAddress = mutableStateOf<String?>(null)
    var savedDeviceName = mutableStateOf<String?>(null)
    var isListening = mutableStateOf(false)
    var lastSyncTime = mutableStateOf<String?>(null)
    var autoSyncEnabled = mutableStateOf(true)
    var bluetoothEnabled = mutableStateOf(false)

    // Google Fit State
    var isConnectedToFit = mutableStateOf(false)
    var fitSyncEnabled = mutableStateOf(true)
    var lastFitSyncTime = mutableStateOf<String?>(null)

    // Reminders
    var remindersEnabled = mutableStateOf(false)
    var reminderInterval = mutableStateOf(60)
    var waterReminderEnabled = mutableStateOf(true)
    var weightReminderEnabled = mutableStateOf(true)
    var sleepReminderEnabled = mutableStateOf(true)
    var workoutReminderEnabled = mutableStateOf(false)

    // Settings
    var useMetricUnits = mutableStateOf(true)
    var darkModeEnabled = mutableStateOf(false)
    var notificationsEnabled = mutableStateOf(true)
    var hapticFeedbackEnabled = mutableStateOf(true)
    var soundEnabled = mutableStateOf(true)

    // Hardware/System
    private var sensorManager: SensorManager? = null
    private var stepSensor: Sensor? = null
    private var heartRateSensor: Sensor? = null
    private var initialSteps = -1
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var gattClient: BluetoothGatt? = null
    private var backgroundScanCallback: ScanCallback? = null
    private var isBackgroundScanning = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ==================== INITIALIZATION ====================

    init {
        log("HealthViewModel initializing...")
        setupBluetooth()
        setupSensors()
        loadAllData()
        initializeDefaultData()
        calculateAllMetrics()
        generateInsights()

        if (!isFirstRun.value && savedDeviceAddress.value != null && autoSyncEnabled.value) {
            startListening()
        }
        log("HealthViewModel initialized successfully")
    }

    private fun initializeDefaultData() {
        if (weightHistory.value.isEmpty()) {
            val calendar = Calendar.getInstance()
            val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
            val records = mutableListOf<WeightRecord>()

            for (i in 6 downTo 0) {
                calendar.timeInMillis = System.currentTimeMillis() - (i * 24 * 60 * 60 * 1000L)
                val weight = 78.5 - (6 - i) * 0.2 + (Math.random() * 0.3 - 0.15)
                records.add(WeightRecord(
                    weight = (weight * 10).roundToInt() / 10.0,
                    timestamp = calendar.timeInMillis,
                    dateString = dateFormat.format(calendar.time)
                ))
            }
            weightHistory.value = records
            lastWeight.value = records.lastOrNull()?.weight ?: 77.0
        }

        if (sleepHistory.value.isEmpty()) {
            val records = listOf(
                SleepRecord("Mon", 7.5, "Good", 1.5, 4.0, 1.8, 0.2, 82),
                SleepRecord("Tue", 6.8, "Fair", 1.2, 3.8, 1.5, 0.3, 72),
                SleepRecord("Wed", 8.0, "Excellent", 1.8, 4.2, 1.8, 0.2, 90),
                SleepRecord("Thu", 7.2, "Good", 1.4, 3.9, 1.7, 0.2, 78),
                SleepRecord("Fri", 7.8, "Good", 1.6, 4.1, 1.9, 0.2, 85),
                SleepRecord("Sat", 8.5, "Excellent", 2.0, 4.3, 2.0, 0.2, 92),
                SleepRecord("Sun", 7.5, "Good", 1.5, 4.0, 1.8, 0.2, 82)
            )
            sleepHistory.value = records
            lastNightSleep.value = records.lastOrNull()?.duration ?: 7.5
        }
    }

    // ==================== LOGGING ====================

    private fun log(message: String) {
        Log.d(TAG, message)
        val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val newLog = debugLog.value.toMutableList()
        newLog.add("[$timestamp] $message")
        if (newLog.size > 500) {
            newLog.removeAt(0)
        }
        debugLog.value = newLog
    }

    fun clearLogs() {
        debugLog.value = emptyList()
        log("Logs cleared")
    }

    // ==================== DATA LOADING ====================

    private fun loadAllData() {
        loadProfile()
        loadSavedData()
        loadSavedDevice()
        loadSettings()
        loadHistory()
        checkGoogleFitConnection()
    }

    private fun loadProfile() {
        isFirstRun.value = prefs.getBoolean(PREF_IS_FIRST_RUN, true)
        userHeightFt.value = prefs.getInt(PREF_USER_HEIGHT_FT, 5)
        userHeightIn.value = prefs.getInt(PREF_USER_HEIGHT_IN, 8)
        userHeightCm.value = prefs.getFloat(PREF_USER_HEIGHT_CM, 172f).toDouble()
        userAge.value = prefs.getInt(PREF_USER_AGE, 25)
        userGender.value = prefs.getString(PREF_USER_GENDER, "Male") ?: "Male"
        userBirthDate.value = prefs.getString(PREF_USER_BIRTH_DATE, "") ?: ""
        weightGoal.value = prefs.getFloat(PREF_WEIGHT_GOAL, 70f).toDouble()
        startWeight.value = prefs.getFloat(PREF_START_WEIGHT, 78.5f).toDouble()
        stepGoal.value = prefs.getInt(PREF_STEP_GOAL, DEFAULT_STEP_GOAL)
        waterGoal.value = prefs.getFloat(PREF_WATER_GOAL, DEFAULT_WATER_GOAL.toFloat()).toDouble()
        sleepGoal.value = prefs.getFloat(PREF_SLEEP_GOAL, DEFAULT_SLEEP_GOAL.toFloat()).toDouble()
        calorieGoal.value = prefs.getInt(PREF_CALORIE_GOAL, DEFAULT_CALORIE_GOAL)

        log("Profile loaded: ${userHeightFt.value}'${userHeightIn.value}\", Age: ${userAge.value}, Gender: ${userGender.value}")
    }

    private fun loadSettings() {
        useMetricUnits.value = prefs.getBoolean(PREF_UNITS_METRIC, true)
        darkModeEnabled.value = prefs.getBoolean(PREF_DARK_MODE, false)
        notificationsEnabled.value = prefs.getBoolean(PREF_NOTIFICATIONS_ENABLED, true)
        autoSyncEnabled.value = prefs.getBoolean(PREF_AUTO_SYNC, true)
    }

    private fun loadHistory() {
        val historyJson = prefs.getString(PREF_WEIGHT_HISTORY, null)
        if (historyJson != null && historyJson.isNotEmpty()) {
            weightHistory.value = parseWeightHistory(historyJson)
            weightHistory.value.firstOrNull()?.let {
                lastWeight.value = it.weight
            }
        }
    }

    private fun loadSavedDevice() {
        savedDeviceAddress.value = prefs.getString(PREF_SAVED_DEVICE_ADDRESS, null)
        savedDeviceName.value = prefs.getString(PREF_SAVED_DEVICE_NAME, null)
        lastSyncTime.value = prefs.getString("last_sync_time", null)

        if (savedDeviceAddress.value != null) {
            log("Saved device loaded: ${savedDeviceName.value} [${savedDeviceAddress.value}]")
        }
    }

    private fun loadSavedData() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedDate = prefs.getString("data_date", "")

        if (savedDate == today) {
            waterIntake.value = prefs.getFloat("water_intake", 0f).toDouble()
            todaySteps.value = prefs.getInt("today_steps", 0)
            todayCalories.value = prefs.getInt("today_calories", 0)
            todayActiveMinutes.value = prefs.getInt("today_active_minutes", 0)
            todayMindfulMinutes.value = prefs.getInt("today_mindful_minutes", 0)
        }

        lastWeight.value = prefs.getFloat("last_weight", 77f).toDouble()
        lastNightSleep.value = prefs.getFloat("last_sleep", 7.5f).toDouble()
        reminderInterval.value = prefs.getInt("reminder_interval", 60)
        remindersEnabled.value = prefs.getBoolean("reminders_enabled", false)
    }

    // ==================== PROFILE MANAGEMENT ====================

    fun saveProfile(ft: Int, inch: Int, age: Int, goal: Double, gender: String = "Male") {
        userHeightFt.value = ft
        userHeightIn.value = inch
        userAge.value = age
        weightGoal.value = goal
        userGender.value = gender
        isFirstRun.value = false

        val heightCm = (ft * 12 + inch) * 2.54
        userHeightCm.value = heightCm

        prefs.edit()
            .putInt(PREF_USER_HEIGHT_FT, ft)
            .putInt(PREF_USER_HEIGHT_IN, inch)
            .putFloat(PREF_USER_HEIGHT_CM, heightCm.toFloat())
            .putInt(PREF_USER_AGE, age)
            .putString(PREF_USER_GENDER, gender)
            .putFloat(PREF_WEIGHT_GOAL, goal.toFloat())
            .putBoolean(PREF_IS_FIRST_RUN, false)
            .apply()

        calculateAllMetrics()
        log("Profile saved: $ft'$inch\" ($heightCm cm), Age: $age, Gender: $gender, Goal: $goal kg")
    }

    fun updateGoals(steps: Int, water: Double, sleep: Double, calories: Int) {
        stepGoal.value = steps
        waterGoal.value = water
        sleepGoal.value = sleep
        calorieGoal.value = calories

        prefs.edit()
            .putInt(PREF_STEP_GOAL, steps)
            .putFloat(PREF_WATER_GOAL, water.toFloat())
            .putFloat(PREF_SLEEP_GOAL, sleep.toFloat())
            .putInt(PREF_CALORIE_GOAL, calories)
            .apply()

        log("Goals updated: Steps=$steps, Water=$water L, Sleep=$sleep h, Calories=$calories")
    }

    // ==================== CALCULATIONS ====================

    private fun calculateAllMetrics() {
        calculateBMI()
        calculateBMR()
        calculateWeeklySummary()
        updateBodyComposition()
    }

    private fun calculateBMI() {
        if (lastWeight.value <= 0) return

        val heightMeters = if (useMetricUnits.value) {
            userHeightCm.value / 100.0
        } else {
            ((userHeightFt.value * 12) + userHeightIn.value) * 0.0254
        }

        if (heightMeters > 0) {
            val bmi = lastWeight.value / (heightMeters * heightMeters)
            bmiValue.value = (bmi * 10).roundToInt() / 10.0

            bmiCategory.value = when {
                bmi < BMI_UNDERWEIGHT -> "Underweight"
                bmi <= BMI_NORMAL -> "Normal"
                bmi <= BMI_OVERWEIGHT -> "Overweight"
                else -> "Obese"
            }
        }
    }

    private fun calculateBMR() {
        val weight = lastWeight.value
        val height = userHeightCm.value
        val age = userAge.value

        basalMetabolicRate.value = if (userGender.value == "Male") {
            (88.362 + (13.397 * weight) + (4.799 * height) - (5.677 * age)).roundToInt()
        } else {
            (447.593 + (9.247 * weight) + (3.098 * height) - (4.330 * age)).roundToInt()
        }
    }

    fun calculateWeeklySummary() {
        val weekAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
        val weekRecords = weightHistory.value.filter { it.timestamp >= weekAgo }

        val weightLost = if (weekRecords.size >= 2) {
            val oldest = weekRecords.minByOrNull { it.timestamp }?.weight ?: lastWeight.value
            val newest = weekRecords.maxByOrNull { it.timestamp }?.weight ?: lastWeight.value
            (oldest - newest).coerceAtLeast(0.0)
        } else {
            getWeightLost()
        }

        val avgSleep = if (sleepHistory.value.isNotEmpty()) {
            sleepHistory.value.map { it.duration }.average()
        } else {
            lastNightSleep.value
        }

        weeklySummary.value = WeeklySummary(
            weightLost = (weightLost * 10).roundToInt() / 10.0,
            avgSleep = (avgSleep * 10).roundToInt() / 10.0,
            avgSteps = todaySteps.value,
            avgWater = waterIntake.value,
            avgHeartRate = currentHeartRate.value,
            totalCaloriesBurned = todayCaloriesBurned.value * 7,
            totalWorkouts = workoutHistory.value.size,
            streakDays = calculateStreak(),
            totalActiveMinutes = todayActiveMinutes.value * 7
        )
    }

    private fun updateBodyComposition() {
        val compositions = mutableListOf<BodyComposition>()

        compositions.add(BodyComposition(
            metric = "Body Fat",
            value = bodyFatPercentage.value,
            unit = "%",
            status = getBodyFatStatus(bodyFatPercentage.value),
            trend = "decreasing",
            percentChange = -0.5,
            healthyRangeMin = if (userGender.value == "Male") 10.0 else 18.0,
            healthyRangeMax = if (userGender.value == "Male") 20.0 else 28.0
        ))

        compositions.add(BodyComposition(
            metric = "Muscle Mass",
            value = muscleMass.value,
            unit = "kg",
            status = "Good",
            trend = "increasing",
            percentChange = 0.3,
            healthyRangeMin = if (userGender.value == "Male") 33.0 else 24.0,
            healthyRangeMax = if (userGender.value == "Male") 39.0 else 30.0
        ))

        compositions.add(BodyComposition(
            metric = "Water",
            value = waterPercentage.value,
            unit = "%",
            status = "Optimal",
            trend = "stable",
            healthyRangeMin = 45.0,
            healthyRangeMax = 65.0
        ))

        compositions.add(BodyComposition(
            metric = "Visceral Fat",
            value = visceralFat.value,
            unit = "level",
            status = if (visceralFat.value <= 12) "Healthy" else "High",
            trend = "stable",
            healthyRangeMin = 1.0,
            healthyRangeMax = 12.0
        ))

        compositions.add(BodyComposition(
            metric = "Bone Mass",
            value = boneMass.value,
            unit = "kg",
            status = "Normal",
            trend = "stable",
            healthyRangeMin = if (userGender.value == "Male") 2.5 else 1.8,
            healthyRangeMax = if (userGender.value == "Male") 4.0 else 3.0
        ))

        compositions.add(BodyComposition(
            metric = "BMR",
            value = basalMetabolicRate.value.toDouble(),
            unit = "kcal",
            status = "Normal",
            trend = "stable",
            healthyRangeMin = 1200.0,
            healthyRangeMax = 2500.0
        ))

        bodyComposition.value = compositions
    }

    private fun getBodyFatStatus(percentage: Double): String {
        return when {
            userGender.value == "Male" -> when {
                percentage < 6 -> "Essential"
                percentage < 14 -> "Athletic"
                percentage < 18 -> "Fitness"
                percentage < 25 -> "Normal"
                else -> "High"
            }
            else -> when {
                percentage < 14 -> "Essential"
                percentage < 21 -> "Athletic"
                percentage < 25 -> "Fitness"
                percentage < 32 -> "Normal"
                else -> "High"
            }
        }
    }

    private fun calculateStreak(): Int {
        var streak = 0
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for (i in 0..30) {
            calendar.timeInMillis = System.currentTimeMillis() - (i * 24 * 60 * 60 * 1000L)
            val dateStr = dateFormat.format(calendar.time)
            val hasActivity = weightHistory.value.any {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.timestamp)) == dateStr
            }

            if (hasActivity) {
                streak++
            } else if (i > 0) {
                break
            }
        }

        return streak
    }

    // ==================== HELPER METHODS ====================

    fun getBMIStatus(): String = bmiCategory.value

    fun getWeightProgress(): Int {
        val total = startWeight.value - weightGoal.value
        if (total <= 0) return 0
        val lost = startWeight.value - lastWeight.value
        return ((lost / total) * 100).coerceIn(0.0, 100.0).roundToInt()
    }

    fun getWeightLost(): Double {
        return ((startWeight.value - lastWeight.value) * 10).roundToInt() / 10.0
    }

    fun getWeightToGoal(): Double {
        return ((lastWeight.value - weightGoal.value) * 10).roundToInt() / 10.0
    }

    fun getStepProgress(): Float {
        return (todaySteps.value.toFloat() / stepGoal.value).coerceIn(0f, 1f)
    }

    fun getWaterProgress(): Float {
        return (waterIntake.value / waterGoal.value).coerceIn(0.0, 1.0).toFloat()
    }

    fun getSleepProgress(): Float {
        return (lastNightSleep.value / sleepGoal.value).coerceIn(0.0, 1.0).toFloat()
    }

    fun getCalorieProgress(): Float {
        return (todayCalories.value.toFloat() / calorieGoal.value).coerceIn(0f, 1f)
    }

    fun formatSleepDuration(hours: Double): String {
        val h = hours.toInt()
        val m = ((hours - h) * 60).roundToInt()
        return "${h}h ${m}m"
    }

    fun formatDistance(km: Double): String {
        return if (useMetricUnits.value) {
            String.format("%.2f km", km)
        } else {
            String.format("%.2f mi", km * 0.621371)
        }
    }

    fun formatWeight(kg: Double): String {
        return if (useMetricUnits.value) {
            String.format("%.1f kg", kg)
        } else {
            String.format("%.1f lbs", kg * 2.20462)
        }
    }

    // ==================== INSIGHTS GENERATION ====================

    private fun generateInsights() {
        val insights = mutableListOf<HealthInsight>()

        // Weight insight
        val weightTrend = getWeightLost()
        if (weightTrend > 0) {
            insights.add(HealthInsight(
                title = "Weight Progress",
                description = "You've lost ${String.format("%.1f", weightTrend)} kg. Keep up the great work!",
                category = "weight",
                priority = 1,
                iconEmoji = "📉"
            ))
        }

        // Sleep insight
        if (lastNightSleep.value >= sleepGoal.value) {
            insights.add(HealthInsight(
                title = "Great Sleep!",
                description = "You got ${formatSleepDuration(lastNightSleep.value)} of sleep. Well rested!",
                category = "sleep",
                priority = 1,
                iconEmoji = "🌙"
            ))
        } else if (lastNightSleep.value < 6) {
            insights.add(HealthInsight(
                title = "Need More Sleep",
                description = "You only slept ${formatSleepDuration(lastNightSleep.value)}. Try to get more rest tonight.",
                category = "sleep",
                priority = 2,
                iconEmoji = "😴"
            ))
        }

        // Water insight
        val waterProgress = getWaterProgress()
        if (waterProgress < 0.5f) {
            insights.add(HealthInsight(
                title = "Stay Hydrated",
                description = "You're ${String.format("%.0f", (1 - waterProgress) * waterGoal.value * 1000)}ml behind. Time for water!",
                category = "hydration",
                priority = 2,
                iconEmoji = "💧"
            ))
        }

        // Step insight
        val stepProgress = getStepProgress()
        if (stepProgress >= 1f) {
            insights.add(HealthInsight(
                title = "Step Goal Reached!",
                description = "Amazing! You've walked ${todaySteps.value} steps today!",
                category = "activity",
                priority = 1,
                iconEmoji = "🎉"
            ))
        } else if (stepProgress > 0.7f) {
            insights.add(HealthInsight(
                title = "Almost There!",
                description = "Just ${stepGoal.value - todaySteps.value} more steps to reach your goal!",
                category = "activity",
                priority = 2,
                iconEmoji = "👟"
            ))
        }

        healthInsights.value = insights.sortedBy { it.priority }
    }

    // ==================== GOOGLE FIT ====================

    private val fitnessOptions = FitnessOptions.builder()
        .addDataType(DataType.TYPE_WEIGHT, FitnessOptions.ACCESS_WRITE)
        .addDataType(DataType.TYPE_WEIGHT, FitnessOptions.ACCESS_READ)
        .addDataType(DataType.TYPE_STEP_COUNT_DELTA, FitnessOptions.ACCESS_READ)
        .addDataType(DataType.TYPE_HEART_RATE_BPM, FitnessOptions.ACCESS_READ)
        .addDataType(DataType.TYPE_SLEEP_SEGMENT, FitnessOptions.ACCESS_READ)
        .build()

    fun checkGoogleFitConnection() {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        isConnectedToFit.value = account != null && GoogleSignIn.hasPermissions(account, fitnessOptions)
        log("Google Fit connected: ${isConnectedToFit.value}")
    }

    fun getGoogleSignInIntent(): Intent {
        return GoogleSignIn.getClient(context, GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .addExtension(fitnessOptions)
            .build()).signInIntent
    }

    fun syncToGoogleFit(weight: Double) {
        if (!fitSyncEnabled.value) return

        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account == null || !GoogleSignIn.hasPermissions(account, fitnessOptions)) {
            log("Google Fit: Not connected or no permissions")
            return
        }

        val dataSource = DataSource.Builder()
            .setAppPackageName(context)
            .setDataType(DataType.TYPE_WEIGHT)
            .setType(DataSource.TYPE_RAW)
            .build()

        val timestamp = System.currentTimeMillis()
        val dataPoint = DataPoint.builder(dataSource)
            .setTimestamp(timestamp, TimeUnit.MILLISECONDS)
            .setField(DataType.TYPE_WEIGHT.fields[0], weight.toFloat())
            .build()

        val dataSet = DataSet.builder(dataSource).add(dataPoint).build()

        @Suppress("DEPRECATION")
        Fitness.getHistoryClient(context, account)
            .insertData(dataSet)
            .addOnSuccessListener {
                log("✓ Weight synced to Google Fit: $weight kg")
                statusMessage.value = "Synced to Google Fit"
                lastFitSyncTime.value = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
            }
            .addOnFailureListener { e ->
                log("❌ Google Fit sync error: ${e.message}")
            }
    }

    fun disconnectGoogleFit() {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account != null) {
            Fitness.getConfigClient(context, account)
                .disableFit()
                .addOnSuccessListener {
                    isConnectedToFit.value = false
                    log("✓ Disconnected from Google Fit")
                    statusMessage.value = "Disconnected from Google Fit"
                }
                .addOnFailureListener { e ->
                    log("❌ Failed to disconnect from Google Fit: ${e.message}")
                }
        }
    }

    // ==================== BLUETOOTH ====================

    private fun setupBluetooth() {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bluetoothAdapter = bluetoothManager?.adapter

        bluetoothEnabled.value = bluetoothAdapter?.isEnabled == true

        when {
            bluetoothAdapter == null -> log("❌ Bluetooth not supported on this device")
            bluetoothAdapter?.isEnabled == false -> log("⚠️ Bluetooth is OFF")
            else -> log("✓ Bluetooth is ready")
        }
    }

    private fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun scanForDevices() {
        log("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        log("Starting Bluetooth scan...")

        if (!hasBluetoothPermissions()) {
            statusMessage.value = "❌ Bluetooth permissions required"
            log("❌ Missing Bluetooth permissions")
            return
        }

        if (bluetoothAdapter?.isEnabled == false) {
            statusMessage.value = "❌ Please enable Bluetooth"
            log("❌ Bluetooth is disabled")
            return
        }

        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner == null) {
            statusMessage.value = "❌ BLE scanner not available"
            log("❌ BLE scanner is null")
            return
        }

        stopBackgroundScan()

        isScanning.value = true
        foundDevices.value = emptyList()
        statusMessage.value = "🔍 Scanning for devices..."

        try {
            val scanSettings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .setReportDelay(0)
                .build()

            scanner.startScan(null, scanSettings, scanCallback)
            log("✓ BLE scan started successfully")

            mainHandler.postDelayed({
                stopScanning()
            }, 20000)

        } catch (e: SecurityException) {
            log("❌ Security exception: ${e.message}")
            statusMessage.value = "❌ Permission denied"
            isScanning.value = false
        }
    }

    private fun stopScanning() {
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
            log("Scan stopped")
        } catch (e: SecurityException) {
            log("Error stopping scan: ${e.message}")
        }
        isScanning.value = false

        if (foundDevices.value.isEmpty()) {
            statusMessage.value = "No devices found. Is your scale powered on?"
        } else {
            val omronCount = foundDevices.value.count { it.isOmronDevice }
            statusMessage.value = "✓ Found ${foundDevices.value.size} device(s) ($omronCount Omron)"
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            try {
                val device = result.device
                val deviceName = device.name ?: return
                val deviceAddress = device.address
                val rssi = result.rssi

                val isOmron = OMRON_NAME_PATTERNS.any { pattern ->
                    deviceName.contains(pattern, ignoreCase = true)
                }

                log("Found: $deviceName [$deviceAddress] RSSI: $rssi ${if (isOmron) "⭐ OMRON" else ""}")

                val exists = foundDevices.value.any { it.address == deviceAddress }
                if (!exists) {
                    val newDevice = FoundDevice(
                        name = deviceName,
                        address = deviceAddress,
                        device = device,
                        rssi = rssi,
                        isOmronDevice = isOmron
                    )

                    foundDevices.value = if (isOmron) {
                        listOf(newDevice) + foundDevices.value
                    } else {
                        foundDevices.value + newDevice
                    }

                    if (isOmron) {
                        statusMessage.value = "⭐ Found Omron device: $deviceName"
                    }
                }
            } catch (e: SecurityException) {
                log("Permission error in scan callback: ${e.message}")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            val errorMsg = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "Scan already in progress"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "App registration failed"
                SCAN_FAILED_INTERNAL_ERROR -> "Internal error"
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE not supported"
                else -> "Unknown error: $errorCode"
            }
            log("❌ Scan failed: $errorMsg")
            statusMessage.value = "❌ Scan failed: $errorMsg"
            isScanning.value = false
        }
    }

    fun startListening() {
        val address = savedDeviceAddress.value ?: return
        if (!hasBluetoothPermissions() || bluetoothAdapter?.isEnabled == false) return

        if (isBackgroundScanning) {
            log("Already listening for device")
            return
        }

        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: return
        log("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        log("Starting background listening mode...")
        log("Waiting for: ${savedDeviceName.value} [$address]")

        val filters = listOf(ScanFilter.Builder().setDeviceAddress(address).build())
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()

        backgroundScanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (result.device.address == address) {
                    log("⚖️ Saved scale detected! Auto-connecting...")
                    statusMessage.value = "⚖️ Scale detected! Connecting..."
                    stopBackgroundScan()
                    connectToFoundDevice(FoundDevice(
                        name = result.device.name ?: "Scale",
                        address = address,
                        device = result.device,
                        rssi = result.rssi,
                        isOmronDevice = true
                    ))
                }
            }

            override fun onScanFailed(errorCode: Int) {
                log("Background scan failed: $errorCode")
                isBackgroundScanning = false
                isListening.value = false
            }
        }

        try {
            scanner.startScan(filters, scanSettings, backgroundScanCallback)
            isBackgroundScanning = true
            isListening.value = true
            statusMessage.value = "👂 Listening for scale..."
            log("✓ Background listening started")
        } catch (e: Exception) {
            log("Error starting background scan: ${e.message}")
        }
    }

    fun stopListening() {
        stopBackgroundScan()
        isListening.value = false
        statusMessage.value = "Listening stopped"
        log("Background listening stopped")
    }

    private fun stopBackgroundScan() {
        try {
            backgroundScanCallback?.let {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(it)
            }
        } catch (e: Exception) {
            log("Error stopping background scan: ${e.message}")
        }
        isBackgroundScanning = false
        backgroundScanCallback = null
    }

    fun saveDevice(device: FoundDevice) {
        savedDeviceAddress.value = device.address
        savedDeviceName.value = device.name
        prefs.edit()
            .putString(PREF_SAVED_DEVICE_ADDRESS, device.address)
            .putString(PREF_SAVED_DEVICE_NAME, device.name)
            .apply()
        log("✓ Device saved: ${device.name} [${device.address}]")
        statusMessage.value = "Device saved!"

        if (autoSyncEnabled.value) {
            startListening()
        }
    }

    fun forgetDevice() {
        stopListening()
        val deviceName = savedDeviceName.value
        savedDeviceAddress.value = null
        savedDeviceName.value = null
        prefs.edit()
            .remove(PREF_SAVED_DEVICE_ADDRESS)
            .remove(PREF_SAVED_DEVICE_NAME)
            .apply()
        disconnect()
        log("Device forgotten: $deviceName")
        statusMessage.value = "Device removed"
    }

    fun connectToFoundDevice(foundDevice: FoundDevice) {
        if (!hasBluetoothPermissions()) {
            statusMessage.value = "❌ Permissions required"
            return
        }

        stopScanning()
        log("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        log("Connecting to: ${foundDevice.name} [${foundDevice.address}]")
        connectionStatus.value = "Connecting..."
        statusMessage.value = "🔄 Connecting to ${foundDevice.name}..."

        if (savedDeviceAddress.value != foundDevice.address) {
            saveDevice(foundDevice)
        }

        try {
            gattClient?.let {
                try {
                    it.disconnect()
                    it.close()
                } catch (e: Exception) {
                    log("Error closing previous connection: ${e.message}")
                }
            }

            gattClient = foundDevice.device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE
            )
            connectedDevice.value = foundDevice.device
            log("connectGatt() called")

        } catch (e: SecurityException) {
            log("❌ Connection security exception: ${e.message}")
            statusMessage.value = "❌ Connection failed"
            connectionStatus.value = "Not Connected"

            if (autoSyncEnabled.value) {
                mainHandler.postDelayed({ startListening() }, 2000)
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            val statusStr = when (status) {
                BluetoothGatt.GATT_SUCCESS -> "SUCCESS"
                else -> "ERROR ($status)"
            }
            val stateStr = when (newState) {
                BluetoothProfile.STATE_CONNECTED -> "CONNECTED"
                BluetoothProfile.STATE_DISCONNECTED -> "DISCONNECTED"
                BluetoothProfile.STATE_CONNECTING -> "CONNECTING"
                BluetoothProfile.STATE_DISCONNECTING -> "DISCONNECTING"
                else -> "UNKNOWN ($newState)"
            }
            log("Connection state: $statusStr, State: $stateStr")

            mainHandler.post {
                when (newState) {
                    BluetoothProfile.STATE_CONNECTED -> {
                        connectionStatus.value = "Connected"
                        statusMessage.value = "✓ Connected! Discovering services..."
                        log("✓ Successfully connected to device")

                        mainHandler.postDelayed({
                            try {
                                val result = gatt?.discoverServices()
                                log("discoverServices() called, result: $result")
                            } catch (e: SecurityException) {
                                log("Error discovering services: ${e.message}")
                            }
                        }, 600)
                    }

                    BluetoothProfile.STATE_DISCONNECTED -> {
                        connectionStatus.value = "Disconnected"
                        statusMessage.value = "Disconnected from device"
                        connectedDevice.value = null
                        log("Device disconnected")

                        try {
                            gatt?.close()
                        } catch (e: Exception) {
                            log("Error closing GATT: ${e.message}")
                        }

                        updateLastSyncTime()

                        if (savedDeviceAddress.value != null && autoSyncEnabled.value) {
                            mainHandler.postDelayed({
                                startListening()
                            }, 3000)
                        }
                    }
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            log("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
            log("Services discovered, status: $status")

            if (status != BluetoothGatt.GATT_SUCCESS) {
                log("❌ Service discovery failed with status: $status")
                mainHandler.post {
                    statusMessage.value = "❌ Service discovery failed"
                }
                return
            }

            val services = gatt?.services ?: return
            log("Found ${services.size} services:")

            services.forEach { service ->
                val serviceName = getServiceName(service.uuid)
                log("📦 Service: $serviceName")
                log("   UUID: ${service.uuid}")

                service.characteristics.forEach { char ->
                    val props = getPropsString(char.properties)
                    val charName = getCharacteristicName(char.uuid)
                    log("   📄 $charName [$props]")
                    log("      UUID: ${char.uuid}")
                }
            }

            mainHandler.post {
                statusMessage.value = "✓ Ready! Step on scale..."
            }

            subscribeToWeightMeasurement(gatt)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleCharacteristicData(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?
        ) {
            characteristic?.value?.let {
                handleCharacteristicData(characteristic.uuid, it)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt?,
            descriptor: BluetoothGattDescriptor?,
            status: Int
        ) {
            val success = status == BluetoothGatt.GATT_SUCCESS
            log("Descriptor write ${if (success) "✓ successful" else "❌ failed"}")

            if (success) {
                mainHandler.post {
                    statusMessage.value = "✓ Ready! Step on scale to measure..."
                }
            }
        }
    }

    private fun getServiceName(uuid: UUID): String {
        return when (uuid) {
            WEIGHT_SCALE_SERVICE -> "Weight Scale Service"
            BODY_COMPOSITION_SERVICE -> "Body Composition Service"
            UUID.fromString("0000180A-0000-1000-8000-00805f9b34fb") -> "Device Information"
            UUID.fromString("00001800-0000-1000-8000-00805f9b34fb") -> "Generic Access"
            UUID.fromString("00001801-0000-1000-8000-00805f9b34fb") -> "Generic Attribute"
            else -> "Unknown Service"
        }
    }

    private fun getCharacteristicName(uuid: UUID): String {
        return when (uuid) {
            WEIGHT_MEASUREMENT_CHAR -> "Weight Measurement"
            BODY_COMPOSITION_CHAR -> "Body Composition Measurement"
            UUID.fromString("00002A29-0000-1000-8000-00805f9b34fb") -> "Manufacturer Name"
            UUID.fromString("00002A24-0000-1000-8000-00805f9b34fb") -> "Model Number"
            else -> "Characteristic"
        }
    }

    private fun getPropsString(props: Int): String {
        val list = mutableListOf<String>()
        if (props and BluetoothGattCharacteristic.PROPERTY_READ != 0) list.add("Read")
        if (props and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) list.add("Write")
        if (props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) list.add("WriteNoResp")
        if (props and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) list.add("Notify")
        if (props and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) list.add("Indicate")
        return list.joinToString(", ")
    }

    private fun handleCharacteristicData(uuid: UUID, data: ByteArray) {
        val hex = data.joinToString(" ") { String.format("%02X", it) }
        log("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        log("📥 Received data from: ${getCharacteristicName(uuid)}")
        log("   Raw bytes: $hex")
        log("   Length: ${data.size} bytes")

        mainHandler.post {
            val weight = parseWeightData(data)
            if (weight != null && weight in 20.0..300.0) {
                log("✓ Valid weight parsed: $weight kg")
                updateWeight(weight)
            } else {
                log("⚠️ Could not parse valid weight from data")
            }
        }
    }

    private fun subscribeToWeightMeasurement(gatt: BluetoothGatt?) {
        if (gatt == null) return
        log("Subscribing to weight notifications...")

        // Try standard Weight Scale Service first
        val weightService = gatt.getService(WEIGHT_SCALE_SERVICE)
        if (weightService != null) {
            log("✓ Found Weight Scale Service")
            val weightChar = weightService.getCharacteristic(WEIGHT_MEASUREMENT_CHAR)
            if (weightChar != null) {
                log("✓ Found Weight Measurement characteristic")
                enableNotifications(gatt, weightChar)
                return
            }
        }

        // Try Body Composition Service
        val bodyCompService = gatt.getService(BODY_COMPOSITION_SERVICE)
        if (bodyCompService != null) {
            log("✓ Found Body Composition Service")
            val bodyCompChar = bodyCompService.getCharacteristic(BODY_COMPOSITION_CHAR)
            if (bodyCompChar != null) {
                log("✓ Found Body Composition characteristic")
                enableNotifications(gatt, bodyCompChar)
                return
            }
        }

        // Fallback: Subscribe to all notifiable characteristics
        log("Standard services not found, trying all notifiable characteristics...")
        gatt.services.forEach { service ->
            service.characteristics.forEach { char ->
                if (char.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 ||
                    char.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
                    log("Subscribing to ${char.uuid}")
                    enableNotifications(gatt, char)
                }
            }
        }
    }

    private fun enableNotifications(gatt: BluetoothGatt, char: BluetoothGattCharacteristic): Boolean {
        try {
            if (!gatt.setCharacteristicNotification(char, true)) {
                log("❌ Failed to set local notification for ${char.uuid}")
                return false
            }

            val descriptor = char.getDescriptor(CCC_DESCRIPTOR)
            if (descriptor == null) {
                log("⚠️ CCC descriptor not found for ${char.uuid}")
                return false
            }

            val value = if (char.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
                log("Enabling INDICATIONS for ${char.uuid}")
                BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            } else {
                log("Enabling NOTIFICATIONS for ${char.uuid}")
                BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, value)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = value
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }

            return true
        } catch (e: SecurityException) {
            log("❌ Security exception enabling notifications: ${e.message}")
            return false
        }
    }

    private fun parseWeightData(data: ByteArray): Double? {
        if (data.isEmpty()) return null

        log("Parsing weight data (${data.size} bytes)...")

        // Standard Weight Measurement format (Bluetooth SIG)
        if (data.size >= 3) {
            val flags = data[0].toInt() and 0xFF
            val isImperial = (flags and 0x01) != 0

            val rawWeight = ((data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8))

            // Resolution is 0.005 kg or 0.01 lb
            val weight = if (isImperial) {
                rawWeight * 0.01 * 0.453592 // Convert lbs to kg
            } else {
                rawWeight * 0.005
            }

            log("   Flags: 0x${String.format("%02X", flags)}, Imperial: $isImperial")
            log("   Raw value: $rawWeight, Calculated: $weight kg")

            if (weight in 20.0..300.0) {
                return (weight * 10).roundToInt() / 10.0
            }
        }

        // Alternative format: simple 16-bit value with 0.1 resolution
        if (data.size >= 2) {
            val alt = ((data[0].toInt() and 0xFF) or ((data[1].toInt() and 0xFF) shl 8)) * 0.1
            log("   Alternative parse: $alt kg")
            if (alt in 20.0..300.0) {
                return (alt * 10).roundToInt() / 10.0
            }
        }

        // Another alternative: value at offset 1 with 0.01 resolution
        if (data.size >= 4) {
            val alt2 = ((data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)) * 0.01
            log("   Alternative parse 2: $alt2 kg")
            if (alt2 in 20.0..300.0) {
                return (alt2 * 10).roundToInt() / 10.0
            }
        }

        return null
    }

    private fun updateWeight(weight: Double) {
        lastWeight.value = weight

        calculateBMI()
        calculateBMR()

        syncToGoogleFit(weight)

        val timestamp = System.currentTimeMillis()
        val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))
        val record = WeightRecord(
            weight = weight,
            timestamp = timestamp,
            dateString = dateStr,
            bmi = bmiValue.value,
            bodyFat = bodyFatPercentage.value,
            muscleMass = muscleMass.value,
            source = "scale"
        )
        addWeightRecord(record)

        calculateWeeklySummary()
        generateInsights()

        statusMessage.value = "⚖️ Weight: ${String.format("%.1f", weight)} kg"
        saveData()
        log("✓ Weight updated: $weight kg, BMI: ${bmiValue.value}")

        // Auto-disconnect after getting the reading
        mainHandler.postDelayed({
            disconnect()
        }, 3000)
    }

    private fun addWeightRecord(record: WeightRecord) {
        val existingIndex = weightHistory.value.indexOfFirst {
            abs(it.timestamp - record.timestamp) < 60000 // Within 1 minute
        }

        val newHistory = if (existingIndex >= 0) {
            weightHistory.value.toMutableList().apply {
                set(existingIndex, record)
            }
        } else {
            (listOf(record) + weightHistory.value)
                .sortedByDescending { it.timestamp }
                .take(100)
        }

        weightHistory.value = newHistory
        saveWeightHistory(newHistory)
    }

    private fun updateLastSyncTime() {
        val time = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
        lastSyncTime.value = time
        prefs.edit().putString("last_sync_time", time).apply()
    }

    fun disconnect() {
        log("Disconnecting from device...")
        try {
            gattClient?.disconnect()
            gattClient?.close()
        } catch (e: SecurityException) {
            log("Error disconnecting: ${e.message}")
        }
        gattClient = null
        connectedDevice.value = null
        connectionStatus.value = "Not Connected"
        statusMessage.value = "Disconnected"
    }

    // ==================== SENSORS ====================

    private fun setupSensors() {
        sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        heartRateSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HEART_RATE)

        log("Step sensor available: ${stepSensor != null}")
        log("Heart rate sensor available: ${heartRateSensor != null}")
    }

    fun startStepCounter() {
        stepSensor?.let { sensor ->
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }

            if (hasPermission) {
                sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
                log("✓ Step counter started")
            } else {
                log("⚠️ Activity recognition permission not granted")
            }
        }
    }

    fun stopStepCounter() {
        sensorManager?.unregisterListener(this)
        log("Step counter stopped")
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_STEP_COUNTER -> handleStepCount(event.values[0].toInt())
            Sensor.TYPE_HEART_RATE -> handleHeartRate(event.values[0].toInt())
        }
    }

    private fun handleStepCount(totalSteps: Int) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedDate = prefs.getString("step_date", "")

        if (savedDate != today) {
            initialSteps = totalSteps
            prefs.edit()
                .putString("step_date", today)
                .putInt("initial_steps", initialSteps)
                .apply()
        } else if (initialSteps == -1) {
            initialSteps = prefs.getInt("initial_steps", totalSteps)
        }

        todaySteps.value = (totalSteps - initialSteps).coerceAtLeast(0)

        // Calculate distance (average stride length ~0.75m)
        todayDistance.value = todaySteps.value * 0.00075

        // Estimate calories burned (rough estimate: 0.04 cal per step)
        todayCaloriesBurned.value = (todaySteps.value * 0.04).roundToInt()

        saveData()
    }

    private fun handleHeartRate(bpm: Int) {
        if (bpm in 40..220) {
            currentHeartRate.value = bpm

            val record = HeartRateRecord(
                timestamp = System.currentTimeMillis(),
                bpm = bpm,
                type = "active",
                zone = getHeartRateZone(bpm)
            )

            heartRateHistory.value = (listOf(record) + heartRateHistory.value).take(1000)
        }
    }

    private fun getHeartRateZone(bpm: Int): String {
        val maxHR = 220 - userAge.value
        val percentage = (bpm.toFloat() / maxHR) * 100

        return when {
            percentage < 60 -> "Rest"
            percentage < 70 -> "Fat Burn"
            percentage < 80 -> "Cardio"
            percentage < 90 -> "Peak"
            else -> "Maximum"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        log("Sensor accuracy changed: ${sensor?.name}, accuracy: $accuracy")
    }

    // ==================== WATER TRACKING ====================

    fun addWater(liters: Double) {
        waterIntake.value += liters
        lastWaterIntakeTime.value = System.currentTimeMillis()

        val entry = Pair(System.currentTimeMillis(), liters)
        dailyWaterLog.value = dailyWaterLog.value + entry

        saveData()
        calculateWeeklySummary()
        generateInsights()

        val ml = (liters * 1000).roundToInt()
        statusMessage.value = "💧 +${ml}ml added"
        log("Water added: ${ml}ml, Total: ${String.format("%.2f", waterIntake.value)}L")
    }

    fun removeLastWater() {
        if (dailyWaterLog.value.isNotEmpty()) {
            val last = dailyWaterLog.value.last()
            waterIntake.value = (waterIntake.value - last.second).coerceAtLeast(0.0)
            dailyWaterLog.value = dailyWaterLog.value.dropLast(1)
            saveData()
            statusMessage.value = "💧 Last entry removed"
        }
    }

    fun resetWater() {
        waterIntake.value = 0.0
        dailyWaterLog.value = emptyList()
        lastWaterIntakeTime.value = null
        saveData()
        log("Water intake reset")
    }

    // ==================== REMINDERS ====================

    fun setReminderInterval(minutes: Int) {
        reminderInterval.value = minutes
        prefs.edit().putInt("reminder_interval", minutes).apply()

        if (remindersEnabled.value) {
            stopReminders()
            startReminders()
        }

        log("Reminder interval set to $minutes minutes")
    }

    fun startReminders() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMillis = reminderInterval.value * 60 * 1000L
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + intervalMillis,
            intervalMillis,
            pendingIntent
        )

        remindersEnabled.value = true
        prefs.edit().putBoolean("reminders_enabled", true).apply()
        statusMessage.value = "🔔 Reminders enabled (every ${reminderInterval.value} min)"
        log("Water reminders started: every ${reminderInterval.value} minutes")
    }

    fun stopReminders() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        remindersEnabled.value = false
        prefs.edit().putBoolean("reminders_enabled", false).apply()
        log("Water reminders stopped")
    }

    // ==================== DATA PERSISTENCE ====================

    private fun saveData() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        prefs.edit()
            .putString("data_date", today)
            .putFloat("water_intake", waterIntake.value.toFloat())
            .putInt("today_steps", todaySteps.value)
            .putFloat("last_weight", lastWeight.value.toFloat())
            .putFloat("last_sleep", lastNightSleep.value.toFloat())
            .putInt("today_calories", todayCalories.value)
            .putInt("today_active_minutes", todayActiveMinutes.value)
            .apply()
    }

    private fun saveWeightHistory(history: List<WeightRecord>) {
        val json = history.joinToString(";") {
            "${it.weight},${it.timestamp},${it.dateString},${it.bmi}"
        }
        prefs.edit().putString(PREF_WEIGHT_HISTORY, json).apply()
    }

    private fun parseWeightHistory(json: String): List<WeightRecord> {
        return json.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size >= 3) {
                try {
                    WeightRecord(
                        weight = parts[0].toDouble(),
                        timestamp = parts[1].toLong(),
                        dateString = parts.drop(2).dropLast(if (parts.size > 3) 1 else 0).joinToString(","),
                        bmi = if (parts.size > 3) parts.last().toDoubleOrNull() ?: 0.0 else 0.0
                    )
                } catch (e: Exception) {
                    null
                }
            } else null
        }
    }

    // ==================== CLEANUP ====================

    override fun onCleared() {
        super.onCleared()
        log("HealthViewModel being cleared...")
        stopStepCounter()
        stopListening()
        disconnect()
        mainHandler.removeCallbacksAndMessages(null)
        log("HealthViewModel cleared")
    }
}