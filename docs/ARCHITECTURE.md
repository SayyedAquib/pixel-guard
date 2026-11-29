# Architecture

## System Overview
Pixel Guard is architected as an Android system-level application protection system. It intercepts target application foreground transitions in real-time, displays an isolated authentication layer before application interaction can occur, and coordinates session-based grace periods across the device lifecycle.

## System Diagram

```mermaid
graph TD
    User([User]) -->|Launches App| TargetApp[Target Protected App]
    OS[Android OS / SurfaceFlinger] -->|PACKAGE_USAGE_STATS| UsageEngine[AppUsageDetector / AppLockForegroundService]
    
    subgraph "Pixel Guard Core System"
        UsageEngine -->|Check Lock & Grace Period| SessionMgr[SessionManager]
        SessionMgr -->|Read Locked Set & Prefs| Repo[AppLockRepository]
        Repo -->|Preferences Flow| DataStore[(Jetpack DataStore)]
        
        SessionMgr -->|Lock Required| LockAct[LockActivity]
        LockAct -->|Hardware Auth| BioPrompt[BiometricPrompt: Titan M2 / Ultrasonic]
        LockAct -->|Custom Fallback| Keypad[Glassmorphic PIN Keypad]
        Keypad -->|PBKDF2 (200K iter) Check| Crypto[CryptoManager / Keystore]
        
        LockAct -->|Authentication Success| SessionMgr
        SessionMgr -->|Mark Temporary Session| InMemState[(In-Memory Session Cache)]
        LockAct -->|Authentication Failure >= 3| Camera[SilentCameraCapture: Camera2 Headless]
        Camera -->|Encrypted JPEG| Sandbox[(filesDir/intruders)]
        
        BioPrompt -->|Success| Dismiss[Dismiss LockActivity]
        Dismiss --> TargetApp
    end
```

## Tech Stack
- **Language**: Kotlin 2.3.20 (AGP 9 built-in Kotlin plugin + `kotlin-compose` compiler plugin)
- **UI Toolkit**: Jetpack Compose (BOM `2026.11.01`, Compose `1.13.0`) with **Material 3 `1.5.0`** (`material3` + `material3-ripple`), `androidx.graphics:graphics-shapes:1.0.1`, and 83 bundled **Material Symbols Rounded** (`ic_ms_*.xml`) vector assets (`PixelGuardIcons`)
- **Architecture**: Clean Architecture + MVVM + Unidirectional Data Flow (UDF)
- **Asynchronous & Reactive**: Kotlin Coroutines & StateFlow / SharedFlow
- **Persistence**: Jetpack DataStore Preferences
- **Security & Crypto**: AndroidKeyStore (StrongBox/Titan M2), PBKDF2WithHmacSHA256 (200,000 iterations) with 16-byte secure salt
- **Biometrics**: AndroidX Biometric 1.2.0-alpha05 (`BiometricPrompt`)
- **Camera Capture**: AndroidX CameraX (`camera-camera2` headless pipeline)
- **Build System**: Gradle 9.6.0 + Android Gradle Plugin 9.5.3
- **SDK Levels**: `compileSdk 37` (`minorApiLevel = 1`), `minSdk 33`, `targetSdk 35` (Android 15–17, Java 17 bytecode)

## Repository Structure
```
com.pixelguard.applock/
├── AppLockApplication.kt          # Global Application singleton, Notification channel setup
├── data/
│   ├── local/
│   │   ├── CryptoManager.kt       # PBKDF2WithHmacSHA256 salt & hash generator (200K iterations)
│   │   └── PreferencesDataStore.kt # DataStore preferences keys & Flow bindings
│   ├── model/
│   │   ├── AppCategory.kt         # FINANCIAL, SOCIAL, SENSITIVE, SYSTEM, OTHER
│   │   ├── AppItem.kt             # @Immutable app model with pre-rasterized 120x120 Bitmap
│   │   ├── IntruderRecord.kt      # Audit log model for intrusion captures
│   │   └── LockPreferences.kt     # Immutable settings state data class
│   └── repository/
│       ├── AppLockRepository.kt   # Repository domain contract
│       └── AppLockRepositoryImpl.kt # PackageManager loader & DataStore coordination
├── domain/
│   ├── model/
│   │   ├── AppSessionState.kt     # Explicit per-app session state (Locked, Active, Grace, Expired, etc.)
│   │   └── RateLimitState.kt      # Progressive lockout tiers (Unrestricted, Warning, Soft/Medium/Extended)
│   └── usecase/
│       ├── PatternUtils.kt        # 3x3 pattern validation & colinear midpoint geometry
│       └── SessionManager.kt      # State coordinator evaluating AppSessionState & RateLimitState
├── service/
│   ├── AppLockForegroundService.kt    # Sticky foreground detection & lifecycle service
│   ├── ForegroundMonitoringState.kt   # Explicit polling state (Uninitialized, StandbyScreenOff, Active, etc.)
│   ├── NotificationShieldState.kt     # Explicit cache readiness state (Uninitialized, SnapshotReady, Active)
│   ├── usage/
│   │   └── AppUsageDetector.kt        # UsageStatsManager foreground package detector
│   ├── NotificationShieldService.kt   # NotificationListenerService privacy filter
│   ├── BootReceiver.kt                # BOOT_COMPLETED broadcast receiver
│   ├── camera/
│   │   ├── CameraCaptureState.kt      # Explicit 7-step camera hardware pipeline state
│   │   └── SilentCameraCapture.kt     # Headless Camera2 front-facing photo capture
│   └── overlay/
│       └── LockOverlayScreen.kt       # Compose lock interface & decoy crash dialog
└── ui/
    ├── main/
    │   ├── MainActivity.kt            # Edge-to-edge entry point & 120Hz display mode setter
    │   ├── AppGateState.kt            # Explicit self-lock gate state (Loading, Onboarding, Locked, Authenticated, Error)
    │   ├── MainViewModel.kt           # StateFlow provider & business logic
    │   └── MainScreen.kt              # App management dashboard & 1-tap batch controls
    ├── common/
    │   ├── HapticManager.kt       # 3-tier haptic feedback manager
    │   ├── PatternLockGrid.kt     # Reusable M3 3x3 unlock pattern canvas
    │   └── RecoveryKeyDialog.kt   # Shared mandatory 16-char recovery key confirmation dialog
    ├── lock/
    │   ├── LockActivity.kt            # Dedicated full-screen lock container with zero-tap biometrics
    │   └── LockActivityState.kt       # Explicit activity lifecycle state (Idle, Launching, Visible, Dismissed)
    ├── onboarding/
    │   ├── OnboardingScreen.kt        # Android 17 permission setup wizard
    │   └── OnboardingStep.kt          # Explicit onboarding step state machine
    ├── settings/
    │   └── SettingsScreen.kt          # Security, timing, and stealth toggles
    ├── logs/
    │   └── IntruderLogsScreen.kt      # Intruder selfie audit gallery
    └── theme/
        ├── Color.kt, Shape.kt, Theme.kt, Type.kt # Material 3 1.5.0 Expressive theme, 8-tier shapes & 30 type tokens
        └── PixelGuardIcons.kt                    # 83 bundled Material Symbols Rounded drawables (Outlined/Filled)
```

## Application Layers
1. **Presentation Layer (`ui/`)**:
   - `MainActivity`: Orchestrates Compose navigation, sets `window.attributes.preferredDisplayModeId` for locked 120Hz rendering, and binds root lifecycle.
   - `MainViewModel`: Exposes immutable UI state flows (`filteredApps`, `preferences`, `permissionStatus`).
   - `LockActivity`: Dedicated transparent activity presenting `LockOverlayScreen` and managing `BiometricPrompt` lifecycle.
2. **Domain Layer (`domain/`)**:
   - `SessionManager`: Thread-safe singleton maintaining unlocked package timestamps, night lockdown windows, and per-app grace period logic in memory.
3. **Data Layer (`data/`)**:
   - `AppLockRepositoryImpl`: Queries installed apps via `PackageManager`, pre-rasterizes adaptive icons into 120x120 Bitmaps on `Dispatchers.IO`, and persists lock sets.
   - `PreferencesDataStore`: Encapsulates DataStore key-value reads/writes.
   - `CryptoManager`: Interfaces with cryptographic primitives.
4. **Service Layer (`service/`)**:
   - `AppLockForegroundService` & `AppUsageDetector`: Background detection engine using `UsageStatsManager` (`PACKAGE_USAGE_STATS`) to safely monitor foreground app transitions without triggering banking or Google Pay fraud blocks.
   - `SilentCameraCapture`: Headless Camera2 session connecting to the front sensor.

## Database Architecture
- **Storage Mechanism**: Jetpack DataStore Preferences (`pixel_app_lock_prefs`).
- **Keys**:
  - `locked_packages`: `Set<String>` of protected package identifiers.
  - `pin_hash`: PBKDF2WithHmacSHA256 hash (200,000 iterations) of the master PIN + salt.
  - `pin_salt`: Hex-encoded 16-byte cryptographically secure random salt.
  - `app_grace_periods_json`: JSON string map `{"com.example.app": 30}` for custom per-app timing.
  - Feature flags: Boolean preferences for haptics, animations, biometrics, schedule, decoy, recents masking.

## API Architecture
Pixel Guard does not connect to external REST/GraphQL APIs. It interacts exclusively with Android System Services:
- `UsageStatsManager` (`PACKAGE_USAGE_STATS`)
- `WindowManager` (`TYPE_APPLICATION_OVERLAY`, `FLAG_SECURE`)
- `BiometricManager` & `BiometricPrompt` (Class 3 Biometrics)
- `CameraManager` (Headless Camera2 front sensor capture)
- `NotificationListenerService` (`onNotificationPosted`)
- `Display` (`supportedModes`, `preferredDisplayModeId`)

## External Services
- **None**: Deliberate zero-external-dependency architecture. No third-party tracking, Firebase, or external network calls.

## Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Target as Target App (e.g. WhatsApp)
    participant Engine as AppLockForegroundService
    participant Session as SessionManager
    participant Lock as LockActivity
    participant Bio as BiometricPrompt
    
    User->>Target: Taps App Icon
    Engine->>Engine: 200ms Adaptive Polling (UsageEvents)
    Engine->>Session: isTemporarilyUnlocked(pkg, grace)?
    Session-->>Engine: False (Locked)
    Engine->>Lock: startActivity(LockActivity)
    Lock->>Bio: showBiometricPrompt() (Zero-Tap)
    
    alt User Authenticates with Fingerprint/Face
        User->>Bio: Places Finger / Looks at Camera
        Bio-->>Lock: onAuthenticationSucceeded
        Lock->>Session: markAppUnlocked(pkg)
        Lock->>Lock: finish() (Zero Animation)
        Target-->>User: WhatsApp Accessible
    else User Cancels / Biometrics Fail
        Bio-->>Lock: onAuthenticationError ("Use PIN")
        Lock-->>User: Displays Glassmorphic Keypad
        User->>Lock: Enters 6-digit Master PIN
        Lock->>Session: markAppUnlocked(pkg)
        Lock->>Lock: finish()
        Target-->>User: WhatsApp Accessible
    end
```

## Architectural Patterns
- **Repository Pattern**: Abstracts storage implementation from business logic.
- **Unidirectional Data Flow**: State flows down from DataStore/ViewModel to Composables; events flow up via callbacks.
- **Pre-Rasterization Caching**: Icons are transformed on `Dispatchers.IO` to avoid UI-thread rasterization bottlenecks.

## System Boundaries
- **Interception Boundary**: Operates outside the target app's process space using Android `UsageStatsManager` and `SYSTEM_ALERT_WINDOW` background triggers.
- **Credential Isolation Boundary**: Pixel Guard's Master PIN is isolated from Android's device lockscreen passcode.
- **Media Boundary**: Intruder photos reside in `context.filesDir/intruders`, strictly isolated from Android `MediaStore`.

## Scalability Considerations
- **Memory Footprint**: App icons are stored as downscaled 120x120 Bitmaps (approx. 57 KB each in ARGB_8888). 100 installed apps consume ~5.7 MB RAM.
- **Display Pipeline**: Pre-calculated grace maps and memoized category counts ensure O(1) lookups during 120Hz scroll.

## Security Architecture
- **Hardware Keystore & Key Stretching**: PBKDF2WithHmacSHA256 with 200,000 iterations and 16-byte random salt for PIN protection.
- **Class 3 Biometrics**: `BiometricManager.Authenticators.BIOMETRIC_STRONG` backed by Titan M2 hardware enclave.
- **Recents Masking**: `FLAG_SECURE` prevents OS snapshot caching in the overview recents tray.

## Deployment Architecture
- Packaged as a standalone APK (`app-debug.apk` / `app-release.apk`).
- Deployed directly via USB debugging (`adb install -r -d`) or local Android package installer.

## Architecture Decisions
- See [DECISIONS.md](file:///a:/Development/pixel-guard/docs/DECISIONS.md) for full context on architecture choices.

## Constraints
- Requires user to explicitly enable Usage Access and Display Over Other Apps permissions.
- On Android 17, requires navigating "Allow restricted settings" in App Info for sideloaded APKs.
