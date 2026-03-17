package com.sunsafe.app.presentation.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.*
import com.sunsafe.app.domain.model.HourlyUv
import com.sunsafe.app.domain.model.UvCategory
import com.sunsafe.app.domain.model.UvData
import com.sunsafe.app.domain.usecase.TodayExposureState
import com.sunsafe.app.presentation.theme.*

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val uvData by viewModel.currentUvData.collectAsState()
    val cachedUv by viewModel.cachedUvData.collectAsState()
    val todayExposure by viewModel.todayExposure.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var showLogDialog by remember { mutableStateOf(false) }

    // ---- Permissions ----
    val locationPermissions = rememberMultiplePermissionsState(
        listOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    LaunchedEffect(locationPermissions.allPermissionsGranted) {
        if (locationPermissions.allPermissionsGranted) {
            viewModel.loadData()
        }
    }

    if (!locationPermissions.allPermissionsGranted) {
        PermissionRequestScreen(
            onRequest = { locationPermissions.launchMultiplePermissionRequest() }
        )
        return
    }

    // ---- Main Content ----
    val displayUv = uvData ?: cachedUv

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Top UV Card
        item {
            UvIndexCard(
                uvData = displayUv,
                isLoading = uiState is HomeUiState.Loading,
                isFromCache = (uiState as? HomeUiState.Success)?.isFromCache == true,
                onRefresh = { viewModel.loadData() }
            )
        }

        // Error / No Location banner
        if (uiState is HomeUiState.Error || uiState is HomeUiState.NoLocation) {
            item {
                StatusBanner(uiState = uiState, onRetry = { viewModel.loadData() })
            }
        }

        // Exposure Progress Card
        item {
            todayExposure?.let { exposure ->
                ExposureProgressCard(
                    exposure = exposure,
                    onLogManual = { showLogDialog = true }
                )
            }
        }

        // Auto-Tracking Toggle
        item {
            AutoTrackingCard(
                isEnabled = prefs.autoTrackingEnabled,
                onToggle = { enabled ->
                    viewModel.toggleAutoTracking(enabled)
                }
            )
        }

        // Hourly UV Forecast
        item {
            displayUv?.let { uv ->
                if (uv.hourlyForecast.isNotEmpty()) {
                    HourlyForecastCard(hourlyForecast = uv.hourlyForecast)
                }
            }
        }

        // Skin Type Info
        item {
            SkinTypeInfoCard(
                skinType = todayExposure?.skinType?.label ?: "Type II",
                safeMinutes = todayExposure?.safeExposureMinutes ?: 0,
                uvIndex = displayUv?.uvIndex ?: 0.0
            )
        }
    }

    // Log Manual Session Dialog
    if (showLogDialog) {
        LogExposureDialog(
            onDismiss = { showLogDialog = false },
            onConfirm = { minutes ->
                viewModel.logManualSession(minutes)
                showLogDialog = false
            }
        )
    }
}

// ============================================================
// Sub-Composables
// ============================================================

@Composable
fun UvIndexCard(
    uvData: UvData?,
    isLoading: Boolean,
    isFromCache: Boolean,
    onRefresh: () -> Unit
) {
    val uvCategory = uvData?.uvCategory ?: UvCategory.LOW
    val uvColor = uvCategoryColor(uvCategory)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(uvColor.copy(alpha = 0.85f), uvColor.copy(alpha = 0.4f))
                )
            )
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            // Location & Refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = uvData?.cityName ?: "Locating…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isFromCache) {
                        Text("Cached", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Big UV Number
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(80.dp))
            } else {
                Text(
                    text = uvData?.uvIndex?.let { "%.1f".format(it) } ?: "--",
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Text(
                text = uvCategory.label.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = uvCategory.description,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            // UV Scale Bar
            UvScaleBar(currentUv = uvData?.uvIndex ?: 0.0)
        }
    }
}

@Composable
fun UvScaleBar(currentUv: Double) {
    val maxUv = 12.0
    val progress = (currentUv / maxUv).coerceIn(0.0, 1.0).toFloat()

    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(listOf(Color.White, Color.White.copy(0.8f)))
                    )
            )
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text("0", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
            Text("3", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
            Text("6", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
            Text("8", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
            Text("11+", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.7f))
        }
    }
}

@Composable
fun ExposureProgressCard(
    exposure: TodayExposureState,
    onLogManual: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Exposure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onLogManual) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log")
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Circular exposure gauge
                ExposureGauge(
                    percentage = exposure.exposurePercentage,
                    exposedMinutes = exposure.totalExposedMinutes,
                    safeMinutes = exposure.safeExposureMinutes,
                    isOverLimit = exposure.isOverLimit
                )

                Spacer(Modifier.width(24.dp))

                // Stats column
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatItem(
                        label = "Exposed",
                        value = "${exposure.totalExposedMinutes} min",
                        icon = Icons.Default.WbSunny,
                        color = SunOrange
                    )
                    StatItem(
                        label = "Safe Limit",
                        value = if (exposure.safeExposureMinutes == Int.MAX_VALUE) "∞" else "${exposure.safeExposureMinutes} min",
                        icon = Icons.Default.Shield,
                        color = UvLowColor
                    )
                    StatItem(
                        label = "Remaining",
                        value = if (exposure.isOverLimit) "Exceeded!" else "${exposure.remainingMinutes} min",
                        icon = Icons.Default.Timer,
                        color = if (exposure.isOverLimit) UvVeryHighColor else SkyBlue
                    )
                }
            }
        }
    }
}

@Composable
fun ExposureGauge(
    percentage: Float,
    exposedMinutes: Int,
    safeMinutes: Int,
    isOverLimit: Boolean
) {
    val gaugeColor = when {
        isOverLimit -> UvVeryHighColor
        percentage > 0.75f -> UvHighColor
        percentage > 0.5f -> UvModerateColor
        else -> UvLowColor
    }

    val animatedProgress by animateFloatAsState(
        targetValue = percentage,
        animationSpec = tween(durationMillis = 800, easing = EaseOutCubic),
        label = "gaugeProgress"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(120.dp)) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val sweepAngle = animatedProgress * 270f

            // Background arc (grey)
            drawArc(
                color = Color.LightGray.copy(alpha = 0.3f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke
            )
            // Foreground arc (progress)
            drawArc(
                color = gaugeColor,
                startAngle = 135f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = stroke
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${exposedMinutes}",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = gaugeColor
            )
            Text("min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatItem(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AutoTrackingCard(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) SunOrange.copy(0.1f) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Auto Tracking",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Uses light sensor to detect sun exposure",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = SunOrange, checkedTrackColor = SunOrange.copy(0.3f))
            )
        }
    }
}

@Composable
fun HourlyForecastCard(hourlyForecast: List<HourlyUv>) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Hourly UV Forecast", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hourlyForecast.take(12)) { hourly ->
                    HourlyUvItem(hourly = hourly)
                }
            }
        }
    }
}

@Composable
fun HourlyUvItem(hourly: HourlyUv) {
    val category = UvCategory.fromUvIndex(hourly.uvIndex)
    val color = uvCategoryColor(category)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = "${hourly.hour}:00",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "%.0f".format(hourly.uvIndex),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun SkinTypeInfoCard(skinType: String, safeMinutes: Int, uvIndex: Double) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Skin Profile: $skinType", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "At UV ${"%.1f".format(uvIndex)}: safe for ${if (safeMinutes == Int.MAX_VALUE) "extended time" else "$safeMinutes min"} without SPF",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.8f)
                )
            }
        }
    }
}

@Composable
fun StatusBanner(uiState: HomeUiState, onRetry: () -> Unit) {
    val (message, color) = when (uiState) {
        is HomeUiState.Error -> Pair("⚠️ ${uiState.message}", MaterialTheme.colorScheme.errorContainer)
        HomeUiState.NoLocation -> Pair("📍 Unable to get location. Showing cached data.", SunYellow.copy(0.3f))
        else -> return
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        color = color,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
fun PermissionRequestScreen(onRequest: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(72.dp), tint = SunOrange)
        Spacer(Modifier.height(16.dp))
        Text("Location Required", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "SunSafe needs your location to fetch the local UV index and calculate safe sun exposure time.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequest, colors = ButtonDefaults.buttonColors(containerColor = SunOrange)) {
            Text("Grant Location Access")
        }
    }
}

@Composable
fun LogExposureDialog(onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var minutes by remember { mutableStateOf(30) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Sun Exposure") },
        text = {
            Column {
                Text("How many minutes were you in the sun?")
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconButton(onClick = { if (minutes > 5) minutes -= 5 }) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                    }
                    Text("$minutes min", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { if (minutes < 480) minutes += 5 }) {
                        Icon(Icons.Default.Add, contentDescription = "Increase")
                    }
                }
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = it.toInt() },
                    valueRange = 5f..480f,
                    steps = 94,
                    colors = SliderDefaults.colors(thumbColor = SunOrange, activeTrackColor = SunOrange)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(minutes) },
                colors = ButtonDefaults.buttonColors(containerColor = SunOrange)
            ) { Text("Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---- Helper ----
fun uvCategoryColor(category: UvCategory): Color = when (category) {
    UvCategory.LOW -> UvLowColor
    UvCategory.MODERATE -> UvModerateColor
    UvCategory.HIGH -> UvHighColor
    UvCategory.VERY_HIGH -> UvVeryHighColor
    UvCategory.EXTREME -> UvExtremeColor
}
