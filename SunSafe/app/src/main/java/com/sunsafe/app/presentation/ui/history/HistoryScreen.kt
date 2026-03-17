package com.sunsafe.app.presentation.ui.history

import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.sunsafe.app.domain.model.DailyExposureSummary
import com.sunsafe.app.presentation.theme.SunOrange
import com.sunsafe.app.presentation.theme.UvHighColor
import com.sunsafe.app.presentation.theme.UvLowColor
import com.sunsafe.app.presentation.theme.UvModerateColor

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val summaries by viewModel.dailySummaries.collectAsState()
    val isGeneratingPdf by viewModel.isGeneratingPdf.collectAsState()
    val context = LocalContext.current

    // Share launcher for PDF
    val shareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {}

    LaunchedEffect(Unit) {
        viewModel.pdfShareIntent.collect { intent ->
            shareLauncher.launch(intent)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "History",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { viewModel.generateAndSharePdf() },
                    enabled = !isGeneratingPdf && summaries.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = SunOrange)
                ) {
                    if (isGeneratingPdf) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
            }
        }

        // Bar Chart: Daily Exposure Minutes
        if (summaries.isNotEmpty()) {
            item {
                Text(
                    "Daily Exposure (minutes)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                ExposureBarChart(summaries = summaries.take(14).reversed())
                Spacer(Modifier.height(16.dp))
            }

            // UV Index Chart
            item {
                Text(
                    "Average UV Index",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(8.dp))
                UvIndexBarChart(summaries = summaries.take(14).reversed())
                Spacer(Modifier.height(16.dp))
            }

            // Stats summary
            item {
                StatsRow(summaries = summaries)
                Spacer(Modifier.height(16.dp))
            }

            // Daily Summary List
            item {
                Text(
                    "Daily Log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            items(summaries) { summary ->
                DailySummaryRow(summary = summary)
            }
        } else {
            item {
                EmptyHistoryState()
            }
        }
    }
}

@Composable
fun ExposureBarChart(summaries: List<DailyExposureSummary>) {
    AndroidView(
        factory = { context ->
            BarChart(context).apply {
                description.isEnabled = false
                setDrawGridBackground(false)
                setDrawBorders(false)
                legend.isEnabled = false
                setPinchZoom(false)
                setScaleEnabled(false)
                axisRight.isEnabled = false

                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    textColor = AndroidColor.DKGRAY
                    textSize = 10f
                    granularity = 1f
                }

                axisLeft.apply {
                    setDrawGridLines(true)
                    textColor = AndroidColor.DKGRAY
                    gridColor = AndroidColor.LTGRAY
                    axisMinimum = 0f
                }
            }
        },
        update = { chart ->
            val entries = summaries.mapIndexed { i, s ->
                BarEntry(i.toFloat(), s.totalMinutes.toFloat())
            }
            val labels = summaries.map {
                it.date.takeLast(5) // "MM-dd"
            }

            val dataSet = BarDataSet(entries, "Minutes").apply {
                color = AndroidColor.rgb(255, 152, 0)
                valueTextColor = AndroidColor.DKGRAY
                valueTextSize = 9f
            }

            chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            chart.data = BarData(dataSet).apply { barWidth = 0.7f }
            chart.animateY(600)
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .padding(horizontal = 8.dp)
    )
}

@Composable
fun UvIndexBarChart(summaries: List<DailyExposureSummary>) {
    AndroidView(
        factory = { context ->
            BarChart(context).apply {
                description.isEnabled = false
                setDrawGridBackground(false)
                legend.isEnabled = false
                setPinchZoom(false)
                setScaleEnabled(false)
                axisRight.isEnabled = false
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    textColor = AndroidColor.DKGRAY
                    textSize = 10f
                    granularity = 1f
                }
                axisLeft.apply {
                    axisMinimum = 0f
                    axisMaximum = 12f
                    setDrawGridLines(true)
                    gridColor = AndroidColor.LTGRAY
                    textColor = AndroidColor.DKGRAY
                }
            }
        },
        update = { chart ->
            val entries = summaries.mapIndexed { i, s ->
                BarEntry(i.toFloat(), s.avgUvIndex.toFloat())
            }
            val labels = summaries.map { it.date.takeLast(5) }

            val dataSet = BarDataSet(entries, "UV Index").apply {
                // Color bars by UV level
                colors = summaries.map { s ->
                    when {
                        s.avgUvIndex < 3 -> AndroidColor.rgb(76, 175, 80)
                        s.avgUvIndex < 6 -> AndroidColor.rgb(255, 193, 7)
                        s.avgUvIndex < 8 -> AndroidColor.rgb(255, 152, 0)
                        else -> AndroidColor.rgb(244, 67, 54)
                    }
                }
                valueTextSize = 9f
                valueTextColor = AndroidColor.DKGRAY
            }

            chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            chart.data = BarData(dataSet).apply { barWidth = 0.7f }
            chart.animateY(600)
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .padding(horizontal = 8.dp)
    )
}

@Composable
fun StatsRow(summaries: List<DailyExposureSummary>) {
    val totalMinutes = summaries.sumOf { it.totalMinutes }
    val avgUv = if (summaries.isNotEmpty()) summaries.map { it.avgUvIndex }.average() else 0.0
    val maxUv = summaries.maxOfOrNull { it.maxUvIndex } ?: 0.0

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatChip(label = "Total", value = "$totalMinutes min", color = SunOrange)
            StatChip(label = "Avg UV", value = "%.1f".format(avgUv), color = UvModerateColor)
            StatChip(label = "Peak UV", value = "%.1f".format(maxUv), color = UvHighColor)
            StatChip(label = "Days", value = "${summaries.size}", color = UvLowColor)
        }
    }
}

@Composable
fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DailySummaryRow(summary: DailyExposureSummary) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(summary.date, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${summary.sessionCount} session${if (summary.sessionCount != 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("${summary.totalMinutes} min", style = MaterialTheme.typography.titleSmall, color = SunOrange, fontWeight = FontWeight.Bold)
                    Text("exposed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("UV %.1f".format(summary.avgUvIndex), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("avg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun EmptyHistoryState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(72.dp), tint = SunOrange.copy(0.5f))
        Spacer(Modifier.height(16.dp))
        Text("No History Yet", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(
            "Log your first sun exposure session on the Home screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
