# ☀️ SunSafe — Android UV Exposure Tracker

A production-ready Android application built in **Kotlin** with **Jetpack Compose** that monitors real-time UV levels, tracks sun exposure, calculates personalized safe exposure time, and sends smart skin protection alerts.

---

## 📁 Complete Project Structure

```
SunSafe/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/sunsafe/app/
│   │       │   ├── SunSafeApplication.kt           # Hilt app, notification channels
│   │       │   ├── data/
│   │       │   │   ├── local/
│   │       │   │   │   ├── SunSafeDatabase.kt       # Room database definition
│   │       │   │   │   ├── dao/Daos.kt              # ExposureSessionDao, UvCacheDao
│   │       │   │   │   └── entities/Entities.kt     # DB table entities + converters
│   │       │   │   ├── remote/
│   │       │   │   │   ├── api/OpenWeatherMapService.kt  # Retrofit API interface
│   │       │   │   │   └── models/ApiModels.kt      # API response data classes
│   │       │   │   └── repository/
│   │       │   │       ├── RepositoryImpl.kt        # UV + Exposure repos
│   │       │   │       └── PreferencesRepositoryImpl.kt  # DataStore prefs
│   │       │   ├── di/
│   │       │   │   └── AppModule.kt                 # Hilt DI bindings
│   │       │   ├── domain/
│   │       │   │   ├── model/Models.kt              # UvData, ExposureSession, SkinType…
│   │       │   │   ├── repository/Repositories.kt   # Repository interfaces
│   │       │   │   └── usecase/UseCases.kt          # Business logic use cases
│   │       │   ├── presentation/
│   │       │   │   ├── MainActivity.kt              # Single Activity + Navigation
│   │       │   │   ├── theme/                       # Theme, Color, Typography, Shapes
│   │       │   │   └── ui/
│   │       │   │       ├── home/                    # HomeScreen + HomeViewModel
│   │       │   │       ├── history/                 # HistoryScreen + HistoryViewModel
│   │       │   │       ├── settings/                # SettingsScreen + SettingsViewModel
│   │       │   │       └── onboarding/              # OnboardingScreen + ViewModel
│   │       │   ├── service/
│   │       │   │   └── SunExposureService.kt        # Foreground tracking service
│   │       │   ├── util/
│   │       │   │   ├── LocationHelper.kt            # FusedLocationProviderClient wrapper
│   │       │   │   ├── LightSensorManager.kt        # Ambient light sensor Flow
│   │       │   │   ├── NotificationHelper.kt        # All notification builders
│   │       │   │   ├── PdfReportGenerator.kt        # iText PDF generation
│   │       │   │   └── BootReceiver.kt              # Re-schedule workers after reboot
│   │       │   └── worker/
│   │       │       └── Workers.kt                   # DailyReminderWorker, UvCheckWorker
│   │       ├── AndroidManifest.xml
│   │       └── res/
│   │           ├── drawable/ic_sun_notification.xml
│   │           ├── values/strings.xml
│   │           ├── values/themes.xml
│   │           └── xml/
│   │               ├── file_paths.xml
│   │               ├── backup_rules.xml
│   │               └── data_extraction_rules.xml
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── gradle/
│   └── libs.versions.toml                           # Version catalog
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 🚀 Step-by-Step Setup in Android Studio

### Prerequisites
- **Android Studio Ladybug (2024.2.1)** or later
- **JDK 17** (bundled with Android Studio)
- **Android SDK** with API 35 (install via SDK Manager)
- **Git** (optional, for version control)

### Step 1 — Clone / Create the Project

**Option A — Use this source directly:**
1. Create a new empty Android Studio project
2. Replace all generated files with the files in this package
3. Keep the same package name: `com.sunsafe.app`

**Option B — Fresh project:**
1. Open Android Studio → **New Project**
2. Select **Empty Activity** (Jetpack Compose)
3. Set:
   - Name: `SunSafe`
   - Package: `com.sunsafe.app`
   - Save Location: your preferred path
   - Language: **Kotlin**
   - Min SDK: **API 26 (Android 8.0)**
4. Click **Finish**
5. Replace the generated files with all files from this package

### Step 2 — Install All Source Files

Copy files maintaining the exact directory structure shown above.
The critical paths are:
```
app/src/main/java/com/sunsafe/app/   ← all Kotlin source files
app/src/main/res/                    ← all resource files
app/src/main/AndroidManifest.xml
app/build.gradle.kts
gradle/libs.versions.toml
settings.gradle.kts
gradle.properties
```

### Step 3 — Get Your OpenWeatherMap API Key

1. Go to **https://openweathermap.org/api**
2. Click **"Sign Up"** → Create a free account
3. After email verification, log in
4. Navigate to **My Account → API Keys**
5. Copy your **Default API Key** (or create a new one)
6. Subscribe to **"One Call API 3.0"** (free tier: 1,000 calls/day)
   - Go to https://openweathermap.org/api/one-call-3
   - Click Subscribe → select "Free" plan

### Step 4 — Add Your API Key to the Project

Open `app/build.gradle.kts` and find:

```kotlin
buildConfigField("String", "OWM_API_KEY", "\"YOUR_OPENWEATHERMAP_API_KEY_HERE\"")
```

Replace with your actual key:
```kotlin
buildConfigField("String", "OWM_API_KEY", "\"a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4\"")
```

> ⚠️ **Security Note:** Never commit your real API key to a public git repository.
> For production, use `local.properties` + `buildConfigField` pattern or Android Keystore.

**Safer approach using local.properties:**
1. Open `local.properties` (root of project, gitignored by default)
2. Add: `owm.api.key=your_actual_key_here`
3. In `build.gradle.kts`:
```kotlin
import java.util.Properties
val localProps = Properties().apply {
    load(rootProject.file("local.properties").inputStream())
}
buildConfigField("String", "OWM_API_KEY", "\"${localProps["owm.api.key"]}\"")
```

### Step 5 — Sync Gradle

1. Click **"Sync Now"** in the yellow banner, OR
2. Menu: **File → Sync Project with Gradle Files**
3. Wait for all dependencies to download (~2–5 minutes first time)

If sync fails, common fixes:
- Check your internet connection
- Verify `settings.gradle.kts` includes JitPack: `maven { url = uri("https://jitpack.io") }`
- Invalidate caches: **File → Invalidate Caches / Restart**

### Step 6 — Add Placeholder App Icons

Android Studio requires launcher icons. Add them via:
1. Right-click `res/` → **New → Image Asset**
2. Select **Launcher Icons (Adaptive and Legacy)**
3. Choose a sun icon or import a PNG
4. Click **Next → Finish**

Or use the provided `ic_sun_notification.xml` as a temporary placeholder.

### Step 7 — Run the App

**On a physical device (recommended for GPS + light sensor):**
1. Enable **Developer Options** on your phone:
   - Settings → About Phone → tap "Build Number" 7 times
2. Enable **USB Debugging**: Developer Options → USB Debugging
3. Connect via USB
4. Select your device in the Android Studio toolbar
5. Click the **▶ Run** button (or Shift+F10)

**On an emulator:**
1. Click the **AVD Manager** icon in Android Studio
2. Create a **Pixel 7** device with **API 35 / Google APIs**
3. Run the app
4. Note: GPS and light sensor simulation is limited on emulators

---

## 🔧 Architecture Deep-Dive

### MVVM + Clean Architecture

```
┌─────────────────────────────────────────────┐
│              Presentation Layer              │
│  Composable Screens ↔ ViewModels            │
│  (HomeScreen, HistoryScreen, SettingsScreen) │
└──────────────────┬──────────────────────────┘
                   │ collect StateFlow
┌──────────────────▼──────────────────────────┐
│               Domain Layer                  │
│  Use Cases (pure business logic)            │
│  Repository Interfaces (contracts)          │
│  Domain Models (UvData, ExposureSession…)   │
└──────────────────┬──────────────────────────┘
                   │ implement interfaces
┌──────────────────▼──────────────────────────┐
│               Data Layer                    │
│  UvRepositoryImpl    → Retrofit + Room      │
│  ExposureRepositoryImpl → Room Database     │
│  PreferencesRepositoryImpl → DataStore      │
└─────────────────────────────────────────────┘
```

### Data Flow: UV Index Fetch
```
HomeScreen → HomeViewModel.loadData()
  → LocationHelper.getLastKnownLocation()    [GPS]
  → GetCurrentUvDataUseCase(lat, lon)
     → UvRepositoryImpl.getCurrentUvData()
        → OpenWeatherMapService.getOneCallData()  [API]
        → UvCacheDao.insertOrReplace()            [Cache to Room]
        ← UvData domain model
  → _currentUvData.value = uvData
  → CalculateSafeExposureUseCase()
HomeScreen recomposes automatically via StateFlow
```

### Sensor Pipeline: Light Sensor → Exposure Tracking
```
User enables Auto Tracking
  → SunExposureService.startForeground()
  → LightSensorManager.luxReadingsFlow()
     → SensorEventListener → Flow<Float>
  → handleSunStateChange(lux > 10,000 lux?)
     → YES: start 60-second timer
             every 60s: exposedMinutes++
             → notificationHelper.updateTrackingNotification()
             → checkExposureLimit() → post warning if exceeded
     → NO:  stop timer, saveCurrentSession() to Room
```

### Background Workers
```
WorkManager schedules:
├── DailyReminderWorker  (periodic, 24h)
│   └── Posts "Apply sunscreen" notification at user-set time
└── UvCheckWorker        (periodic, 30min)
    └── Checks UV index → posts alert if above threshold
```

---

## 📱 Feature Reference

### UV Categories (WHO Standard)
| UV Index | Category  | Recommended Action              |
|----------|-----------|----------------------------------|
| 0–2      | Low       | No protection needed             |
| 3–5      | Moderate  | Seek shade during midday hours   |
| 6–7      | High      | Protection required              |
| 8–10     | Very High | Extra protection — minimize time |
| 11+      | Extreme   | Avoid sun exposure               |

### Fitzpatrick Skin Type Scale
| Type | Description                    | Base Safe Time (UV=1) |
|------|--------------------------------|------------------------|
| I    | Always burns, never tans       | 67 min                |
| II   | Usually burns, tans slightly   | 100 min               |
| III  | Burns moderately, tans evenly  | 200 min               |
| IV   | Burns minimally, tans well     | 300 min               |
| V    | Rarely burns, tans profusely   | 400 min               |
| VI   | Never burns, deeply pigmented  | 500 min               |

**Safe Exposure Formula:**
```
SafeMinutes = (BaseMinutesAtUV1 / CurrentUVIndex) × SPFFactor
```

### Notification Types
| Channel             | Trigger                          | Priority |
|--------------------|----------------------------------|----------|
| UV Alert            | UV ≥ user threshold (default 6) | High     |
| Daily Reminder      | User-set time (default 9:00 AM) | Default  |
| Exposure Warning    | Safe time exceeded               | High     |
| Tracking Service    | While background tracking runs   | Low      |

---

## 📦 Building the APK

### Debug APK (for testing)
```bash
# In Android Studio Terminal (View → Terminal):
./gradlew assembleDebug

# Output location:
# app/build/outputs/apk/debug/app-debug.apk
```

### Release APK (for distribution)

**Step 1: Create a keystore**
```bash
keytool -genkey -v -keystore sunsafe-release.jks \
  -alias sunsafe -keyalg RSA -keysize 2048 \
  -validity 10000
```
Enter your details when prompted. **Keep this file safe — you can never recover it.**

**Step 2: Configure signing in `app/build.gradle.kts`**
```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("../sunsafe-release.jks")
            storePassword = "YOUR_STORE_PASSWORD"
            keyAlias = "sunsafe"
            keyPassword = "YOUR_KEY_PASSWORD"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }
}
```

**Step 3: Build**
```bash
./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

**Step 4: Build AAB (required for Play Store)**
```bash
./gradlew bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab
```

---

## 🏪 Publishing to Google Play Store

### Prerequisites
- Google Play Developer account ($25 one-time fee)
  - Register at: https://play.google.com/console/signup
- Release-signed AAB file (see above)
- App screenshots (phone, 7-inch tablet)
- App icon: 512×512 PNG
- Feature graphic: 1024×500 PNG
- Privacy Policy URL (required for apps using location)

### Step-by-Step Publication

1. **Create a new app** in Google Play Console:
   - Click "Create app"
   - App name: SunSafe
   - Default language: English
   - App or game: App
   - Free or paid: Free
   - Accept policies

2. **Complete the Store Listing:**
   - Short description (80 chars max)
   - Full description (4000 chars max)
   - Screenshots (minimum 2 phone screenshots)
   - App icon (512×512 PNG)
   - Feature graphic (1024×500 PNG)

3. **Content Rating:**
   - Fill out the content rating questionnaire
   - SunSafe will receive "Everyone" rating

4. **Privacy Policy:**
   - Required because the app uses Location permissions
   - Host a privacy policy at any URL
   - Free option: use GitHub Pages or a Google Doc

5. **App Content:**
   - Complete "App content" section
   - Declare location permission usage
   - Confirm no sensitive data is collected without consent

6. **Upload AAB:**
   - Production → Releases → Create new release
   - Upload your `app-release.aab`
   - Add release notes

7. **Review and Publish:**
   - Click "Review release"
   - Fix any policy warnings
   - Click "Start rollout to Production"
   - Initial review takes 1–7 days

---

## 🔐 Permissions Explained

| Permission | Why Needed | Required? |
|---|---|---|
| ACCESS_FINE_LOCATION | Precise GPS for UV index lookup | Yes |
| ACCESS_COARSE_LOCATION | Fallback location | Yes |
| ACCESS_BACKGROUND_LOCATION | Location in background service | Optional |
| INTERNET | OpenWeatherMap API calls | Yes |
| POST_NOTIFICATIONS | UV alerts, reminders (Android 13+) | Yes |
| FOREGROUND_SERVICE | Background exposure tracking | Yes |
| WRITE_EXTERNAL_STORAGE | PDF export (API ≤ 28 only) | Legacy only |
| RECEIVE_BOOT_COMPLETED | Re-schedule workers after reboot | Yes |

---

## 🐛 Troubleshooting

### Build Fails: "Could not resolve MPAndroidChart"
Ensure `settings.gradle.kts` has JitPack:
```kotlin
maven { url = uri("https://jitpack.io") }
```

### Build Fails: "Hilt processor error"
- Check `ksp` plugin version matches Kotlin version in `libs.versions.toml`
- KSP `2.0.0-1.0.21` must match Kotlin `2.0.0`

### "API key invalid" at runtime
- Verify your OWM key is active (takes up to 2 hours after creation)
- Check the key is correctly placed in `build.gradle.kts`
- Rebuild the project after changing `buildConfigField`

### No UV data / location timeout
- Test on a physical device, not emulator
- Grant both ACCESS_FINE_LOCATION and ACCESS_COARSE_LOCATION
- Check that location services are enabled on the device

### PDF export fails
- Check WRITE_EXTERNAL_STORAGE permission on API ≤ 28
- On API 29+, no storage permission needed (uses app-specific directory)
- Verify a PDF viewer app is installed for sharing

### Light sensor shows no data
- Most phones have a light sensor; tablets may not
- Check `LightSensorManager.isAvailable` before using
- The app gracefully falls back to a timer if no sensor is present

---

## 🏗️ Key Libraries Used

| Library | Version | Purpose |
|---------|---------|---------|
| Jetpack Compose BOM | 2024.06.00 | Declarative UI |
| Hilt | 2.51.1 | Dependency Injection |
| Room | 2.6.1 | Local SQLite database |
| Retrofit | 2.11.0 | HTTP client for OWM API |
| OkHttp | 4.12.0 | HTTP logging interceptor |
| DataStore | 1.1.1 | User preferences storage |
| WorkManager | 2.9.0 | Background task scheduling |
| Navigation Compose | 2.7.7 | Screen navigation |
| Play Services Location | 21.3.0 | Fused GPS location |
| MPAndroidChart | 3.1.0 | Bar/line charts in history |
| iText 5 | 5.5.13.3 | PDF generation & export |
| Accompanist Permissions | 0.34.0 | Runtime permissions in Compose |
| Coil | 2.6.0 | Async image loading |
| Gson | 2.11.0 | JSON serialization |
| Core Splashscreen | 1.0.1 | Android 12+ splash screen |

---

## 🔄 Extending the App

### Add a new UV data provider
1. Create a new `ApiService` interface in `data/remote/api/`
2. Add a new `@Provides` in `AppModule.kt`
3. Update `UvRepositoryImpl` to try the new source as fallback

### Add a new notification type
1. Create a new channel in `SunSafeApplication.createNotificationChannels()`
2. Add a `postXxx()` method in `NotificationHelper`
3. Trigger it from a ViewModel or Worker

### Add wear OS support
1. Create a `:wear` module
2. Share domain layer as a common module
3. Sync UV data via Wearable Data Layer API

---

## 📄 License

MIT License — free to use, modify, and distribute.
