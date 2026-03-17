package com.sunsafe.app.presentation.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sunsafe.app.domain.model.SkinType
import com.sunsafe.app.presentation.theme.SunOrange

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val prefs by viewModel.preferences.collectAsState()
    var showSkinTypeDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(16.dp)
            )
        }

        // ---- Skin Profile Section ----
        item { SectionHeader(title = "Skin Profile") }

        item {
            SettingsRow(
                icon = Icons.Default.Person,
                title = "Skin Type",
                subtitle = "${prefs.skinType.label} — ${prefs.skinType.description}",
                onClick = { showSkinTypeDialog = true }
            )
        }

        item {
            SettingsSliderRow(
                icon = Icons.Default.Shield,
                title = "SPF Factor",
                subtitle = if (prefs.spfFactor == 1.0) "No sunscreen" else "SPF ${prefs.spfFactor.toInt()}",
                value = prefs.spfFactor.toFloat(),
                valueRange = 1f..100f,
                onValueChange = { viewModel.updateSpf(it.toDouble()) },
                valueLabel = { v -> if (v == 1f) "None" else "SPF ${v.toInt()}" }
            )
        }

        // ---- Notifications Section ----
        item { SectionHeader(title = "Notifications") }

        item {
            SettingsSwitchRow(
                icon = Icons.Default.Notifications,
                title = "Enable Notifications",
                subtitle = "UV alerts, daily reminders, exposure warnings",
                checked = prefs.notificationsEnabled,
                onToggle = { viewModel.updateNotifications(it) }
            )
        }

        if (prefs.notificationsEnabled) {
            item {
                SettingsRow(
                    icon = Icons.Default.Schedule,
                    title = "Daily Reminder Time",
                    subtitle = "%02d:%02d".format(prefs.dailyReminderHour, prefs.dailyReminderMinute),
                    onClick = { showReminderTimeDialog = true }
                )
            }

            item {
                SettingsSliderRow(
                    icon = Icons.Default.Warning,
                    title = "UV Alert Threshold",
                    subtitle = "Alert when UV ≥ ${prefs.uvAlertThreshold.toInt()}",
                    value = prefs.uvAlertThreshold.toFloat(),
                    valueRange = 3f..11f,
                    onValueChange = { viewModel.updateUvThreshold(it.toDouble()) },
                    valueLabel = { v -> "UV ${v.toInt()}" }
                )
            }
        }

        // ---- About Section ----
        item { SectionHeader(title = "About") }

        item {
            SettingsRow(
                icon = Icons.Default.Info,
                title = "SunSafe",
                subtitle = "Version 1.0.0 — UV tracking & skin protection",
                onClick = {}
            )
        }

        item {
            SettingsRow(
                icon = Icons.Default.Science,
                title = "UV Data Source",
                subtitle = "OpenWeatherMap One Call API 3.0",
                onClick = {}
            )
        }

        item {
            SettingsRow(
                icon = Icons.Default.Book,
                title = "Skin Type Reference",
                subtitle = "Based on Fitzpatrick Scale (Dermatology standard)",
                onClick = {}
            )
        }
    }

    // ---- Dialogs ----
    if (showSkinTypeDialog) {
        SkinTypeDialog(
            currentType = prefs.skinType,
            onSelect = { skinType ->
                viewModel.updateSkinType(skinType)
                showSkinTypeDialog = false
            },
            onDismiss = { showSkinTypeDialog = false }
        )
    }

    if (showReminderTimeDialog) {
        TimePickerDialog(
            currentHour = prefs.dailyReminderHour,
            currentMinute = prefs.dailyReminderMinute,
            onConfirm = { hour, minute ->
                viewModel.updateReminderTime(hour, minute)
                showReminderTimeDialog = false
            },
            onDismiss = { showReminderTimeDialog = false }
        )
    }
}

// ============================================================
// Reusable Settings Row Composables
// ============================================================

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = SunOrange,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(8.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
}

@Composable
fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(8.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = SunOrange, checkedTrackColor = SunOrange.copy(0.3f))
        )
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
}

@Composable
fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueLabel: (Float) -> String
) {
    var localValue by remember(value) { mutableFloatStateOf(value) }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(8.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                valueLabel(localValue),
                style = MaterialTheme.typography.titleSmall,
                color = SunOrange,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onValueChange(localValue) },
            valueRange = valueRange,
            modifier = Modifier.padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(thumbColor = SunOrange, activeTrackColor = SunOrange)
        )
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
}

// ============================================================
// Dialogs
// ============================================================

@Composable
fun SkinTypeDialog(
    currentType: SkinType,
    onSelect: (SkinType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Skin Type") },
        text = {
            Column {
                Text(
                    "The Fitzpatrick Scale classifies skin by how it reacts to sun exposure.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                SkinType.entries.forEach { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (type == currentType) SunOrange.copy(0.1f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .clickable { onSelect(type) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = type == currentType,
                            onClick = { onSelect(type) },
                            colors = RadioButtonDefaults.colors(selectedColor = SunOrange)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(type.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(type.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun TimePickerDialog(
    currentHour: Int,
    currentMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var hour by remember { mutableIntStateOf(currentHour) }
    var minute by remember { mutableIntStateOf(currentMinute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reminder Time") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Set your daily sunscreen reminder time", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hour picker
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { hour = (hour + 1) % 24 }) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
                        }
                        Text("%02d".format(hour), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { hour = (hour - 1 + 24) % 24 }) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                    Text(":", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                    // Minute picker
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { minute = (minute + 5) % 60 }) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
                        }
                        Text("%02d".format(minute), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { minute = ((minute - 5 + 60) % 60) }) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(hour, minute) }, colors = ButtonDefaults.buttonColors(containerColor = SunOrange)) {
                Text("Set Reminder")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
