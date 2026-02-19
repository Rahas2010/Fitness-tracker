package com.rahas.healthtracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ==================== ACTIVITY ====================

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: HealthViewModel

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            Toast.makeText(this, "✓ All permissions granted!", Toast.LENGTH_SHORT).show()
            viewModel.startStepCounter()
        } else {
            Toast.makeText(this, "Some permissions were denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = HealthViewModel(application)
        requestAllPermissions()

        setContent {
            HealthTrackerTheme {
                HealthDashboard(viewModel)
            }
        }
    }

    private fun requestAllPermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }

        permissions.add(Manifest.permission.BODY_SENSORS)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        } else {
            viewModel.startStepCounter()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.startStepCounter()
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopStepCounter()
    }
}

// ==================== THEME ====================

@Composable
fun HealthTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF007AFF),
            secondary = Color(0xFF5856D6),
            tertiary = Color(0xFF34C759),
            background = Color(0xFFF2F2F7),
            surface = Color.White,
            error = Color(0xFFFF3B30),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = Color(0xFF1C1C1E),
            onSurface = Color(0xFF1C1C1E)
        ),
        typography = Typography(
            displayLarge = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 57.sp,
                letterSpacing = (-0.25).sp
            ),
            headlineLarge = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                letterSpacing = 0.sp
            ),
            titleLarge = TextStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = 0.sp
            ),
            bodyLarge = TextStyle(
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                letterSpacing = 0.sp
            )
        ),
        content = content
    )
}

// ==================== COLOR PALETTE ====================

object AppColors {
    // Primary Colors
    val Blue = Color(0xFF007AFF)
    val Green = Color(0xFF34C759)
    val Orange = Color(0xFFFF9500)
    val Red = Color(0xFFFF3B30)
    val Purple = Color(0xFF5856D6)
    val Pink = Color(0xFFFF2D55)
    val Teal = Color(0xFF5AC8FA)
    val Indigo = Color(0xFF5856D6)
    val Yellow = Color(0xFFFFCC00)
    val Mint = Color(0xFF00C7BE)
    val Cyan = Color(0xFF32ADE6)

    // Background Gradients
    val BackgroundStart = Color(0xFFE8F4FD)
    val BackgroundMiddle = Color(0xFFFFFBFE)
    val BackgroundEnd = Color(0xFFF5F0FF)

    // Glass Effect Colors
    val GlassWhite = Color.White.copy(alpha = 0.72f)
    val GlassBorder = Color.White.copy(alpha = 0.5f)
    val GlassHighlight = Color.White.copy(alpha = 0.8f)

    // Text Colors
    val TextPrimary = Color(0xFF1C1C1E)
    val TextSecondary = Color(0xFF8E8E93)
    val TextTertiary = Color(0xFFC7C7CC)

    // Card Gradients
    fun weightCardGradient() = listOf(
        Orange.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Orange.copy(alpha = 0.05f)
    )

    fun bmiCardGradient() = listOf(
        Blue.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Blue.copy(alpha = 0.05f)
    )

    fun progressCardGradient() = listOf(
        Green.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Green.copy(alpha = 0.05f)
    )

    fun heartCardGradient() = listOf(
        Red.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Red.copy(alpha = 0.05f)
    )

    fun sleepCardGradient() = listOf(
        Indigo.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Indigo.copy(alpha = 0.05f)
    )

    fun stepsCardGradient() = listOf(
        Blue.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Blue.copy(alpha = 0.05f)
    )

    fun waterCardGradient() = listOf(
        Cyan.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.6f),
        Cyan.copy(alpha = 0.05f)
    )

    fun defaultCardGradient() = listOf(
        Color.White.copy(alpha = 0.7f),
        Color.White.copy(alpha = 0.5f),
        Color.White.copy(alpha = 0.3f)
    )
}

// ==================== GLASSMORPHISM COMPONENTS ====================

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = AppColors.defaultCardGradient(),
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.04f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        AppColors.GlassHighlight,
                        AppColors.GlassBorder,
                        Color.White.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        content()
    }
}

@Composable
fun GlassIconBox(
    icon: String,
    backgroundColor: Color,
    size: Dp = 52.dp,
    iconSize: Int = 24,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = backgroundColor.copy(alpha = 0.3f)
            )
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.25f),
                        backgroundColor.copy(alpha = 0.15f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon,
            fontSize = iconSize.sp
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color = AppColors.Green,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.15f))
            .border(
                width = 1.dp,
                color = color.copy(alpha = 0.3f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
fun TrendIndicator(
    trend: String,
    percentChange: Double,
    modifier: Modifier = Modifier
) {
    val color = when (trend) {
        "increasing" -> AppColors.Green
        "decreasing" -> AppColors.Red
        else -> AppColors.TextSecondary
    }

    val arrow = when (trend) {
        "increasing" -> "↑"
        "decreasing" -> "↓"
        else -> "→"
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = arrow,
            fontSize = 14.sp,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${String.format("%.1f", kotlin.math.abs(percentChange))}%",
            fontSize = 12.sp,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

// ==================== ANIMATED BACKGROUND ====================

@Composable
fun AnimatedBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "background")

    val blob1Scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob1Scale"
    )

    val blob2Scale by infiniteTransition.animateFloat(
        initialValue = 1.1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob2Scale"
    )

    val blob3Scale by infiniteTransition.animateFloat(
        initialValue = 1.05f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob3Scale"
    )

    val blob1Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob1Offset"
    )

    val blob2Offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -25f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob2Offset"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Top-right blue blob
        Box(
            modifier = Modifier
                .offset(x = 180.dp + blob1Offset.dp, y = (-60).dp)
                .size((280 * blob1Scale).dp)
                .blur(90.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF60A5FA).copy(alpha = 0.35f),
                            Color(0xFF60A5FA).copy(alpha = 0f)
                        )
                    )
                )
        )

        // Bottom-left purple blob
        Box(
            modifier = Modifier
                .offset(x = (-100).dp + blob2Offset.dp, y = 550.dp)
                .size((320 * blob2Scale).dp)
                .blur(100.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFA78BFA).copy(alpha = 0.32f),
                            Color(0xFFA78BFA).copy(alpha = 0f)
                        )
                    )
                )
        )

        // Center pink blob
        Box(
            modifier = Modifier
                .offset(x = 80.dp, y = 280.dp)
                .size((350 * blob3Scale).dp)
                .blur(120.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF472B6).copy(alpha = 0.15f),
                            Color(0xFFF472B6).copy(alpha = 0f)
                        )
                    )
                )
        )

        // Top-left cyan accent
        Box(
            modifier = Modifier
                .offset(x = (-50).dp, y = 100.dp)
                .size((200 * blob1Scale).dp)
                .blur(80.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.2f),
                            Color(0xFF22D3EE).copy(alpha = 0f)
                        )
                    )
                )
        )

        // Bottom-right green accent
        Box(
            modifier = Modifier
                .offset(x = 250.dp, y = 700.dp)
                .size((180 * blob2Scale).dp)
                .blur(70.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4ADE80).copy(alpha = 0.18f),
                            Color(0xFF4ADE80).copy(alpha = 0f)
                        )
                    )
                )
        )
    }
}

// ==================== MAIN DASHBOARD ====================

@Composable
fun HealthDashboard(viewModel: HealthViewModel) {
    var showBluetoothModal by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current

    val today = remember {
        SimpleDateFormat("MMMM d", Locale.getDefault()).format(Date())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        AppColors.BackgroundStart,
                        AppColors.BackgroundMiddle,
                        AppColors.BackgroundEnd
                    ),
                    start = Offset(Float.POSITIVE_INFINITY, 0f),
                    end = Offset(0f, Float.POSITIVE_INFINITY)
                )
            )
    ) {
        // Animated background blobs
        AnimatedBackground()

        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 32.dp)
        ) {
            // Header
            HeaderSection(
                today = today,
                viewModel = viewModel,
                onScaleClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showBluetoothModal = true
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Weight Card
            WeightCard(viewModel = viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // BMI & Progress Row
            BMIProgressRow(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Weight Trend Section
            WeightTrendSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Body Composition Section
            BodyCompositionSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Daily Metrics Section
            DailyMetricsSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Add Water Section
            AddWaterSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Health Insights Section
            HealthInsightsSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Weekly Summary Section
            WeeklySummarySection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Achievements Section
            AchievementsSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Quick Actions Section
            QuickActionsSection(viewModel = viewModel)

            Spacer(modifier = Modifier.height(28.dp))

            // Water Reminders Section
            WaterRemindersSection(viewModel = viewModel)
        }

        // Bluetooth Modal
        if (showBluetoothModal) {
            BluetoothModal(
                viewModel = viewModel,
                onDismiss = { showBluetoothModal = false }
            )
        }
    }
}

// ==================== HEADER SECTION ====================

@Composable
fun HeaderSection(
    today: String,
    viewModel: HealthViewModel,
    onScaleClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 56.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column {
            Text(
                text = "Health",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
                letterSpacing = (-1).sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = today,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.TextSecondary
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Scale Button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                AppColors.Blue.copy(alpha = 0.18f),
                                AppColors.Blue.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = AppColors.Blue.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable { onScaleClick() }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📶", fontSize = 14.sp)
                    Text(
                        text = "Scale",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Blue
                    )
                }
            }

            // Connected Badge
            AnimatedVisibility(
                visible = viewModel.connectedDevice.value != null,
                enter = fadeIn() + slideInHorizontally { it },
                exit = fadeOut() + slideOutHorizontally { it }
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.Green.copy(alpha = 0.15f))
                        .border(
                            width = 1.dp,
                            color = AppColors.Green.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pulsing dot
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val alpha by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 0.4f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(800, easing = EaseInOutSine),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseAlpha"
                        )

                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(AppColors.Green.copy(alpha = alpha))
                        )

                        Text(
                            text = viewModel.savedDeviceName.value ?: "Connected",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Green
                        )
                    }
                }
            }

            // Listening Badge
            AnimatedVisibility(
                visible = viewModel.isListening.value && viewModel.connectedDevice.value == null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.Orange.copy(alpha = 0.15f))
                        .border(
                            width = 1.dp,
                            color = AppColors.Orange.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("👂", fontSize = 12.sp)
                        Text(
                            text = "Listening",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Orange
                        )
                    }
                }
            }
        }
    }
}

// ==================== WEIGHT CARD ====================

@Composable
fun WeightCard(viewModel: HealthViewModel) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        gradientColors = AppColors.weightCardGradient(),
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.padding(28.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "Current Weight",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format("%.1f", viewModel.lastWeight.value),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                            letterSpacing = (-2).sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "kg",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.TextSecondary,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }

                GlassIconBox(
                    icon = "⚖️",
                    backgroundColor = AppColors.Orange,
                    size = 56.dp,
                    iconSize = 28
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.5f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WeightStatItem(
                    label = "Goal",
                    value = "${viewModel.weightGoal.value.toInt()} kg",
                    color = AppColors.TextPrimary
                )
                WeightStatItem(
                    label = "To Goal",
                    value = String.format("%.1f kg", viewModel.getWeightToGoal()),
                    color = AppColors.Green
                )
                WeightStatItem(
                    label = "Lost",
                    value = String.format("%.1f kg", viewModel.getWeightLost()),
                    color = AppColors.Green
                )
            }

            // Last sync time
            viewModel.lastSyncTime.value?.let { syncTime ->
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Last sync: $syncTime",
                        fontSize = 12.sp,
                        color = AppColors.TextTertiary
                    )
                }
            }
        }
    }
}

@Composable
fun WeightStatItem(
    label: String,
    value: String,
    color: Color
) {
    Column {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ==================== BMI & PROGRESS ROW ====================

@Composable
fun BMIProgressRow(viewModel: HealthViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // BMI Card
        GlassCard(
            modifier = Modifier.weight(1f),
            gradientColors = AppColors.bmiCardGradient()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "BMI",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary
                    )
                    GlassIconBox(
                        icon = "📊",
                        backgroundColor = AppColors.Blue,
                        size = 36.dp,
                        iconSize = 18
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = String.format("%.1f", viewModel.bmiValue.value),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    letterSpacing = (-1).sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                StatusBadge(
                    text = viewModel.getBMIStatus(),
                    color = when (viewModel.getBMIStatus()) {
                        "Normal" -> AppColors.Green
                        "Underweight" -> AppColors.Orange
                        else -> AppColors.Red
                    }
                )
            }
        }

        // Progress Card
        GlassCard(
            modifier = Modifier.weight(1f),
            gradientColors = AppColors.progressCardGradient()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "Progress",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary
                    )
                    GlassIconBox(
                        icon = "🎯",
                        backgroundColor = AppColors.Green,
                        size = 36.dp,
                        iconSize = 18
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "${viewModel.getWeightProgress()}%",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary,
                    letterSpacing = (-1).sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppColors.Green.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(viewModel.getWeightProgress() / 100f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        AppColors.Green,
                                        AppColors.Green.copy(alpha = 0.7f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

// ==================== WEIGHT TREND SECTION ====================

@Composable
fun WeightTrendSection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Weight Trend",
            icon = "📈"
        )

        Spacer(modifier = Modifier.height(16.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            gradientColors = AppColors.defaultCardGradient()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                val history = viewModel.weightHistory.value.take(7).reversed()

                if (history.isNotEmpty()) {
                    // Mini chart
                    WeightMiniChart(history = history)

                    Spacer(modifier = Modifier.height(20.dp))

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.4f),
                        thickness = 1.dp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Last 7 days",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.TextSecondary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val change = if (history.size >= 2) {
                                history.first().weight - history.last().weight
                            } else 0.0

                            Text(
                                text = if (change > 0) "↑" else if (change < 0) "↓" else "→",
                                fontSize = 16.sp,
                                color = if (change > 0) AppColors.Red
                                else if (change < 0) AppColors.Green
                                else AppColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${String.format("%.1f", kotlin.math.abs(change))} kg",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (change > 0) AppColors.Red
                                else if (change < 0) AppColors.Green
                                else AppColors.TextSecondary
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("📊", fontSize = 48.sp)
                            Text(
                                text = "No weight data yet",
                                fontSize = 16.sp,
                                color = AppColors.TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Connect your scale to start tracking",
                                fontSize = 14.sp,
                                color = AppColors.TextTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeightMiniChart(history: List<WeightRecord>) {
    if (history.isEmpty()) return

    val minWeight = history.minOfOrNull { it.weight } ?: 70.0
    val maxWeight = history.maxOfOrNull { it.weight } ?: 80.0
    val range = (maxWeight - minWeight).coerceAtLeast(1.0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        history.forEach { record ->
            val heightPercent = ((record.weight - minWeight) / range).toFloat()
            val barHeight = (60 + (heightPercent * 80)).dp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = String.format("%.1f", record.weight),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    AppColors.Orange,
                                    AppColors.Orange.copy(alpha = 0.4f)
                                )
                            )
                        )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = record.dateString.take(6),
                    fontSize = 10.sp,
                    color = AppColors.TextTertiary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ==================== BODY COMPOSITION SECTION ====================

@Composable
fun BodyCompositionSection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Body Composition",
            icon = "🧬"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            viewModel.bodyComposition.value.forEach { item ->
                BodyCompositionCard(item = item)
            }
        }
    }
}

@Composable
fun BodyCompositionCard(item: BodyComposition) {
    GlassCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.metric,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format("%.1f", item.value),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.unit,
                        fontSize = 14.sp,
                        color = AppColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    text = item.status,
                    color = when (item.status) {
                        "Normal", "Good", "Optimal", "Healthy" -> AppColors.Green
                        "High", "Low" -> AppColors.Red
                        else -> AppColors.Orange
                    }
                )

                if (item.percentChange != 0.0) {
                    TrendIndicator(
                        trend = item.trend,
                        percentChange = item.percentChange
                    )
                }
            }
        }
    }
}

// ==================== DAILY METRICS SECTION ====================

@Composable
fun DailyMetricsSection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Daily Metrics",
            icon = "📱"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Heart Rate Card
            MetricCard(
                icon = "❤️",
                title = "Heart Rate",
                value = "${viewModel.currentHeartRate.value}",
                unit = "bpm",
                subtitle = "Normal • Resting",
                accentColor = AppColors.Red,
                gradientColors = AppColors.heartCardGradient(),
                progress = null
            )

            // Sleep Card
            MetricCard(
                icon = "🌙",
                title = "Sleep",
                value = viewModel.formatSleepDuration(viewModel.lastNightSleep.value),
                unit = "",
                subtitle = viewModel.sleepQuality.value,
                accentColor = AppColors.Indigo,
                gradientColors = AppColors.sleepCardGradient(),
                progress = viewModel.getSleepProgress()
            )

            // Steps Card
            MetricCard(
                icon = "👟",
                title = "Steps",
                value = "%,d".format(viewModel.todaySteps.value),
                unit = "",
                subtitle = "Goal: ${"%,d".format(viewModel.stepGoal.value)} steps",
                accentColor = AppColors.Blue,
                gradientColors = AppColors.stepsCardGradient(),
                progress = viewModel.getStepProgress()
            )

            // Water Card
            MetricCard(
                icon = "💧",
                title = "Water",
                value = String.format("%.1f", viewModel.waterIntake.value),
                unit = "L",
                subtitle = "Goal: ${viewModel.waterGoal.value} L",
                accentColor = AppColors.Cyan,
                gradientColors = AppColors.waterCardGradient(),
                progress = viewModel.getWaterProgress()
            )
        }
    }
}

@Composable
fun MetricCard(
    icon: String,
    title: String,
    value: String,
    unit: String,
    subtitle: String,
    accentColor: Color,
    gradientColors: List<Color>,
    progress: Float?
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = gradientColors,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.padding(26.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = value,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextPrimary,
                            letterSpacing = (-1).sp
                        )
                        if (unit.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = unit,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppColors.TextSecondary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }
                }

                GlassIconBox(
                    icon = icon,
                    backgroundColor = accentColor,
                    size = 48.dp,
                    iconSize = 24
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Progress bar if applicable
            progress?.let { prog ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(prog.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor,
                                        accentColor.copy(alpha = 0.7f)
                                    )
                                )
                            )
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.4f),
                thickness = 1.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = subtitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = AppColors.TextSecondary
            )
        }
    }
}

// ==================== ADD WATER SECTION ====================

@Composable
fun AddWaterSection(viewModel: HealthViewModel) {
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Add Water",
            icon = "💧"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                Triple("+150ml", 0.15, "🥤"),
                Triple("+250ml", 0.25, "🥛"),
                Triple("+500ml", 0.5, "🍶")
            ).forEach { (label, amount, icon) ->
                WaterButton(
                    label = label,
                    icon = icon,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.addWater(amount)
                    }
                )
            }
        }
    }
}

@Composable
fun WaterButton(
    label: String,
    icon: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.clickable { onClick() },
        gradientColors = listOf(
            AppColors.Cyan.copy(alpha = 0.1f),
            Color.White.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(icon, fontSize = 22.sp)
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Cyan
            )
        }
    }
}

// ==================== HEALTH INSIGHTS SECTION ====================

@Composable
fun HealthInsightsSection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Health Insights",
            icon = "💡"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            viewModel.healthInsights.value.take(3).forEach { insight ->
                InsightCard(insight = insight)
            }
        }
    }
}

@Composable
fun InsightCard(insight: HealthInsight) {
    val categoryColor = when (insight.category) {
        "sleep" -> AppColors.Indigo
        "hydration" -> AppColors.Cyan
        "weight" -> AppColors.Orange
        "activity" -> AppColors.Green
        else -> AppColors.Blue
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = listOf(
            categoryColor.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = insight.iconEmoji,
                fontSize = 28.sp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = insight.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = insight.description,
                    fontSize = 14.sp,
                    color = AppColors.TextSecondary,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// ==================== WEEKLY SUMMARY SECTION ====================

@Composable
fun WeeklySummarySection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "This Week",
            icon = "📅"
        )

        Spacer(modifier = Modifier.height(16.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(24.dp)) {
                val summary = viewModel.weeklySummary.value

                SummaryRow(
                    icon = "📉",
                    iconColor = AppColors.Green,
                    label = "Weight Lost",
                    value = "${String.format("%.1f", summary.weightLost)} kg"
                )

                SummaryDivider()

                SummaryRow(
                    icon = "🌙",
                    iconColor = AppColors.Indigo,
                    label = "Avg Sleep",
                    value = viewModel.formatSleepDuration(summary.avgSleep)
                )

                SummaryDivider()

                SummaryRow(
                    icon = "👟",
                    iconColor = AppColors.Blue,
                    label = "Avg Steps",
                    value = "%,d".format(summary.avgSteps)
                )

                SummaryDivider()

                SummaryRow(
                    icon = "💧",
                    iconColor = AppColors.Cyan,
                    label = "Avg Water",
                    value = "${String.format("%.1f", summary.avgWater)} L"
                )

                SummaryDivider()

                SummaryRow(
                    icon = "❤️",
                    iconColor = AppColors.Red,
                    label = "Avg Heart Rate",
                    value = "${summary.avgHeartRate} bpm"
                )

                SummaryDivider()

                SummaryRow(
                    icon = "🔥",
                    iconColor = AppColors.Orange,
                    label = "Calories Burned",
                    value = "%,d kcal".format(summary.totalCaloriesBurned),
                    showDivider = false
                )
            }
        }
    }
}

@Composable
fun SummaryRow(
    icon: String,
    iconColor: Color,
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(icon, fontSize = 22.sp)
            Text(
                text = label,
                fontSize = 15.sp,
                color = AppColors.TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }

        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
    }
}

@Composable
fun SummaryDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.4f),
        thickness = 1.dp
    )
}

// ==================== ACHIEVEMENTS SECTION ====================

@Composable
fun AchievementsSection(viewModel: HealthViewModel) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Achievements",
            icon = "🏆"
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(viewModel.achievements.value) { achievement ->
                AchievementCard(achievement = achievement)
            }
        }
    }
}

@Composable
fun AchievementCard(achievement: Achievement) {
    val isUnlocked = achievement.unlockedAt != null

    GlassCard(
        modifier = Modifier.width(140.dp),
        gradientColors = if (isUnlocked) {
            listOf(
                AppColors.Yellow.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.6f)
            )
        } else {
            AppColors.defaultCardGradient()
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = achievement.icon,
                fontSize = 36.sp,
                modifier = Modifier.alpha(if (isUnlocked) 1f else 0.4f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = achievement.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isUnlocked) AppColors.TextPrimary else AppColors.TextTertiary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (!isUnlocked) {
                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AppColors.TextTertiary.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(achievement.progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(AppColors.Blue)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${(achievement.progress * 100).toInt()}%",
                    fontSize = 11.sp,
                    color = AppColors.TextTertiary
                )
            } else {
                Text(
                    text = "✓ Unlocked",
                    fontSize = 11.sp,
                    color = AppColors.Green,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ==================== QUICK ACTIONS SECTION ====================

@Composable
fun QuickActionsSection(viewModel: HealthViewModel) {
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        SectionHeader(
            title = "Quick Actions",
            icon = "⚡"
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionButton(
                icon = "⚖️",
                label = "Log Weight",
                color = AppColors.Orange,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // Open weight logging
                }
            )

            QuickActionButton(
                icon = "🏃",
                label = "Start Workout",
                color = AppColors.Green,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // Start workout
                }
            )

            QuickActionButton(
                icon = "🧘",
                label = "Meditate",
                color = AppColors.Purple,
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    // Start meditation
                }
            )
        }
    }
}

@Composable
fun QuickActionButton(
    icon: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.clickable { onClick() },
        gradientColors = listOf(
            color.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(icon, fontSize = 28.sp)
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ==================== WATER REMINDERS SECTION ====================

@Composable
fun WaterRemindersSection(viewModel: HealthViewModel) {
    val haptic = LocalHapticFeedback.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("🔔", fontSize = 24.sp)

                Column {
                    Text(
                        text = "Water Reminders",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = if (viewModel.remindersEnabled.value)
                            "Every ${viewModel.reminderInterval.value} min"
                        else "Off",
                        fontSize = 14.sp,
                        color = AppColors.TextSecondary
                    )
                }
            }

            Switch(
                checked = viewModel.remindersEnabled.value,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (it) viewModel.startReminders() else viewModel.stopReminders()
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AppColors.Cyan,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppColors.TextTertiary.copy(alpha = 0.3f)
                )
            )
        }
    }
}

// ==================== SECTION HEADER ====================

@Composable
fun SectionHeader(
    title: String,
    icon: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(start = 4.dp)
    ) {
        Text(icon, fontSize = 22.sp)
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
    }
}

// ==================== BLUETOOTH MODAL ====================

@Composable
fun BluetoothModal(
    viewModel: HealthViewModel,
    onDismiss: () -> Unit
) {
    var showDebugLog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            // Modal Content
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xFFF8FAFC)
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    // Handle bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AppColors.TextTertiary)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Omron Scale",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = "Connect via Bluetooth",
                                fontSize = 15.sp,
                                color = AppColors.TextSecondary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { showDebugLog = !showDebugLog }) {
                                Text(
                                    text = if (showDebugLog) "📋" else "🔧",
                                    fontSize = 22.sp
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Text("✕", fontSize = 26.sp, color = AppColors.TextSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Debug Log
                    AnimatedVisibility(
                        visible = showDebugLog,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Debug Log",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextPrimary
                                    )
                                    TextButton(onClick = { viewModel.clearLogs() }) {
                                        Text(
                                            text = "Clear",
                                            fontSize = 13.sp,
                                            color = AppColors.Red
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .background(
                                            Color.Black.copy(alpha = 0.05f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = viewModel.debugLog.value.takeLast(100).joinToString("\n"),
                                        fontSize = 10.sp,
                                        color = AppColors.TextSecondary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    if (viewModel.connectedDevice.value != null) {
                        // Connected State
                        ConnectedStateContent(viewModel = viewModel, haptic = haptic)
                    } else {
                        // Disconnected State
                        DisconnectedStateContent(viewModel = viewModel, haptic = haptic)
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
fun ConnectedStateContent(
    viewModel: HealthViewModel,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = listOf(
            AppColors.Green.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Connected",
                    fontSize = 13.sp,
                    color = AppColors.TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = viewModel.savedDeviceName.value ?: "Device",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 0.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "pulseAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AppColors.Green.copy(alpha = alpha))
                    )

                    Text(
                        text = viewModel.connectionStatus.value,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.Green
                    )
                }
            }

            Text("✓", fontSize = 42.sp, color = AppColors.Green)
        }
    }

    // Status message
    if (viewModel.statusMessage.value.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            gradientColors = listOf(
                AppColors.Blue.copy(alpha = 0.1f),
                Color.White.copy(alpha = 0.6f)
            )
        ) {
            Text(
                text = viewModel.statusMessage.value,
                fontSize = 14.sp,
                color = AppColors.Blue,
                modifier = Modifier.padding(20.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.disconnect()
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Red),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = "Disconnect",
            modifier = Modifier.padding(vertical = 10.dp),
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun DisconnectedStateContent(
    viewModel: HealthViewModel,
    haptic: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    // Info Card
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = listOf(
            AppColors.Blue.copy(alpha = 0.1f),
            Color.White.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("📱", fontSize = 24.sp)
            Column {
                Text(
                    text = "✓ Mobile Bluetooth Support",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.Blue
                )
                Text(
                    text = "Works on Android with your phone's Bluetooth",
                    fontSize = 13.sp,
                    color = AppColors.Blue.copy(alpha = 0.8f)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Steps Card
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = listOf(
            AppColors.Yellow.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "📋 Steps to connect:",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF854D0E)
            )

            Spacer(modifier = Modifier.height(14.dp))

            listOf(
                "1. Turn ON your Omron HN-300T",
                "2. First time: Pair in Android Settings → Bluetooth",
                "3. Click \"Scan for Devices\"",
                "4. Select your scale from the list",
                "5. Step on scale to get reading"
            ).forEach { step ->
                Text(
                    text = step,
                    fontSize = 14.sp,
                    color = Color(0xFF854D0E),
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }

    // Status Message
    if (viewModel.statusMessage.value.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            gradientColors = listOf(
                AppColors.Blue.copy(alpha = 0.1f),
                Color.White.copy(alpha = 0.6f)
            )
        ) {
            Text(
                text = viewModel.statusMessage.value,
                fontSize = 14.sp,
                color = AppColors.Blue,
                modifier = Modifier.padding(20.dp)
            )
        }
    }

    // Found Devices
    if (viewModel.foundDevices.value.isNotEmpty()) {
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Available Devices:",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        viewModel.foundDevices.value.forEach { device ->
            DeviceCard(
                device = device,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.connectToFoundDevice(device)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Scan Button
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.scanForDevices()
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !viewModel.isScanning.value,
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.Blue,
            disabledContainerColor = AppColors.Blue.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (viewModel.isScanning.value) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = if (viewModel.isScanning.value) "Scanning..." else "🔍 Scan for Devices",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Browser Support Info
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        gradientColors = listOf(
            Color.Gray.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            listOf(
                "✓ Works on Android phones",
                "✓ Bluetooth must be enabled",
                "✓ Location permission required for BLE"
            ).forEach { info ->
                Text(
                    text = info,
                    fontSize = 13.sp,
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun DeviceCard(
    device: FoundDevice,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (device.isOmronDevice) {
                    Modifier.border(
                        width = 2.dp,
                        color = AppColors.Green,
                        shape = RoundedCornerShape(24.dp)
                    )
                } else Modifier
            )
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (device.isOmronDevice) "⭐" else "📶",
                fontSize = 26.sp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )

                Text(
                    text = device.address,
                    fontSize = 12.sp,
                    color = AppColors.TextSecondary
                )

                if (device.isOmronDevice) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⭐ Omron Device - Tap to connect",
                        fontSize = 12.sp,
                        color = AppColors.Green,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "RSSI",
                    fontSize = 10.sp,
                    color = AppColors.TextTertiary
                )
                Text(
                    text = "${device.rssi} dBm",
                    fontSize = 12.sp,
                    color = AppColors.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}