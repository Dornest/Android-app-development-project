package com.sunsafe.app.presentation.ui.onboarding

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sunsafe.app.domain.model.SkinType
import com.sunsafe.app.domain.usecase.UpdatePreferencesUseCase
import com.sunsafe.app.presentation.theme.SunOrange
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val updatePreferencesUseCase: UpdatePreferencesUseCase
) : ViewModel() {
    fun completeOnboarding(skinType: SkinType) {
        viewModelScope.launch {
            updatePreferencesUseCase.updateSkinType(skinType)
            updatePreferencesUseCase.setOnboardingComplete()
        }
    }
}

data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val iconTint: Color
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    var selectedSkinType by remember { mutableStateOf(SkinType.TYPE_II) }

    val pages = listOf(
        OnboardingPage(Icons.Default.WbSunny, "Welcome to SunSafe", "Monitor UV levels, track sun exposure, and protect your skin in real time.", SunOrange),
        OnboardingPage(Icons.Default.LocationOn, "Real-Time UV Index", "We use your location to fetch the current UV index from OpenWeatherMap's weather API.", Color(0xFF03A9F4)),
        OnboardingPage(Icons.Default.Timer, "Track Exposure", "Log sessions manually or enable auto-tracking using your device's light sensor.", Color(0xFF4CAF50)),
        OnboardingPage(Icons.Default.Notifications, "Smart Alerts", "Receive UV warnings, daily sunscreen reminders, and safe exposure notifications.", Color(0xFFF44336)),
        OnboardingPage(Icons.Default.Person, "Your Skin Type", "Tell us your skin type so we can calculate your personal safe exposure time.", SunOrange)
    )

    val pagerState = rememberPagerState { pages.size }

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { pageIndex ->
            val page = pages[pageIndex]
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(page.iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(page.icon, contentDescription = null, tint = page.iconTint, modifier = Modifier.size(60.dp))
                }

                Spacer(Modifier.height(32.dp))
                Text(page.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(page.description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // Skin type selection on last page
                if (pageIndex == pages.lastIndex) {
                    Spacer(Modifier.height(24.dp))
                    Text("Select your Fitzpatrick skin type:", style = MaterialTheme.typography.titleSmall, color = SunOrange)
                    Spacer(Modifier.height(12.dp))
                    SkinType.entries.forEach { type ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedSkinType == type,
                                onClick = { selectedSkinType = type },
                                colors = RadioButtonDefaults.colors(selectedColor = SunOrange)
                            )
                            Column {
                                Text(type.label, style = MaterialTheme.typography.titleSmall)
                                Text(type.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Page dots
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            repeat(pages.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(if (isSelected) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) SunOrange else SunOrange.copy(0.3f))
                )
            }
        }

        // Next / Get Started button
        Button(
            onClick = {
                if (pagerState.currentPage == pages.lastIndex) {
                    viewModel.completeOnboarding(selectedSkinType)
                    onComplete()
                } else {
                    // Advance pager
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(bottom = 32.dp).height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SunOrange)
        ) {
            Text(
                text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Next",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
