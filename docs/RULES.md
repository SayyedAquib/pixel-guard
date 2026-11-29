# Project Rules

## General Rules
- Always preserve existing comments and documentation unrelated to code modifications.
- Keep all code changes strictly within the user workspace (`a:/Development/pixel-guard/`).
- Never perform main-thread blocking operations (disk IO, bitmap decoding, package queries).

## Code Organization
- Place code strictly in its designated architectural layer (`data/`, `domain/`, `service/`, `ui/`).
- Do not mix Compose UI code with background Service logic.
- Keep helper utilities and managers scoped and testable.

## Naming Conventions
- **Composables**: UpperCamelCase nouns or adjective-nouns (e.g. `MainScreen`, `PermissionCard`, `SecurityHealthGaugeCard`).
- **Data Classes & Models**: UpperCamelCase (e.g. `AppItem`, `LockPreferences`, `IntruderRecord`).
- **Functions & Methods**: lowerCamelCase verbs (e.g. `verifyPin()`, `enableHighRefreshRate()`, `toggleAppLock()`).
- **Constants**: SCREAMING_SNAKE_CASE in companion objects (e.g. `EXTRA_TARGET_PACKAGE`, `KEY_PIN_HASH`).

## Type Safety
- Annotate all data classes consumed by Compose `LazyColumn` items with `@Immutable`.
- Prefer strict Kotlin types and enums (`AppCategory`, `LockType`) over raw strings or integer flags.
- Avoid nullable platform types; provide safe defaults or fallbacks when querying Android system APIs.

## Error Handling
- Never crash the host application if an optional subsystem fails (e.g., front camera hardware failure or missing biometric sensor).
- Wrap all biometric, camera, and window manager invocations in guarded `try / catch` blocks with informative Android Logcat logging.
- Fall back gracefully to the custom Master PIN keypad whenever biometrics are unavailable.

## API Rules
- Use `androidx.biometric:biometric` targeting `BiometricManager.Authenticators.BIOMETRIC_STRONG`.
- Always verify `canAuthenticate()` before invoking `BiometricPrompt.authenticate()`.
- Use `setNegativeButtonText("Use PIN")` to avoid exposing the device screen passcode.

## Database Rules
- Store all user preferences in Jetpack DataStore; never use legacy `SharedPreferences`.
- Never store plaintext PINs or unencrypted hashes. Always generate a cryptographically random 16-byte salt, compute the stretched PBKDF2WithHmacSHA256 (200,000 iterations) hash, zero memory buffers with `fill(0)`, and envelope-encrypt both salt and hash via Titan M2 Keystore AES-256-GCM before writing to DataStore.
- Never hardcode default fallback PIN strings; enforce explicit configuration via onboarding.
- Persist global lockouts using wall-clock target timestamps and remaining duration, enforcing a 300-second sanity bound against clock-skew upon device reboot.

## Security Rules
- Apply `FLAG_SECURE` to windows whenever `isRecentsMaskingEnabled` is active.
- Save intruder photos strictly in internal sandboxed storage (`context.filesDir/intruders`) encrypted with Titan M2 Keystore keys. Never write intruder photos to `Environment.getExternalStorageDirectory()` or Android `MediaStore`.
- Do not expose any network permissions (`android.permission.INTERNET`) in `AndroidManifest.xml`.
- Declare and request `SYSTEM_ALERT_WINDOW` alongside `PACKAGE_USAGE_STATS` to enable background launching of `LockActivity` on Android 10+ (API 29+) without requiring `AccessibilityService` (ADR 056).
- All credential changes (e.g. Master PIN updates in Settings) and self biometric verification failures must be rate-limited through `SessionManager` and trigger intruder photo capture on repeated failures.
- Biometric credential reset ("Forgot Passcode / Pattern?") must enforce `SessionManager.canUseBiometricReset()` (`BIOMETRIC_STRONG` enrolled, biometrics enabled, Night PIN-only inactive, not locked out).
- Front camera capture must include a 4000ms watchdog timer to prevent Camera2 service lockups.
- **Dynamic Camera2 Stream Resolution**: Front camera still capture must dynamically select a supported JPEG resolution from `StreamConfigurationMap.getOutputSizes(ImageFormat.JPEG)` (preferring 640..1280 width) rather than hardcoding static dimensions (e.g. 640x480).
- **Biometric & Camera Hardware Isolation**: `BiometricPrompt` and headless `SilentCameraCapture` must never concurrently access the front camera sensor. When intruder threshold is tripped, the active biometric prompt must be explicitly cancelled and given a release delay (200ms) before opening the front camera.
- **Process-Level Intruder Persistence Scope**: Intruder photo records must be persisted to `AppLockRepository` using `AppLockApplication.applicationScope` rather than activity `lifecycleScope` to prevent data loss upon activity dismissal or finishing.
- **6-Digit Passcode & Pattern Validation**: Master PINs must be strictly 6 digits (`MASTER_PIN_LENGTH = 6`), rejecting repeating digits, sequential numbers, and blocklisted trivial combinations via `CryptoManager.isWeakPin()`. Unlock patterns (`LockType.PATTERN`) must connect 4–9 distinct nodes in a 3×3 grid (`PatternUtils.isValidPattern()`).
- **Passphrase-Encrypted Diagnostic Exports**: Diagnostic audit exports (`.pgdiag`) must be encrypted via PBKDF2 + AES-256-GCM using a user-chosen export passphrase of at least 6 characters (`DiagnosticExporter.MIN_EXPORT_PASSPHRASE_LENGTH`).
- **Fail-Closed Interception**: `AppLockForegroundService` must load `SecuritySnapshotManager` synchronously on creation, require both `isLockedPackagesReady` and `isPreferencesReady`, record foreground exits via `SessionManager.recordForegroundExitIfChanged()` before lock evaluation, and block non-system packages if caches are unready. Collectors must be enclosed in `SupervisorJob()` and protected with `.catch {}`.
- **Resilient DataStore & Atomic Updates**: Guard all DataStore enum parses (`LockType`, `AppSortOrder`) with fallback defaults, attach `.catch` handlers in ViewModels routing to `AppGateState.Error` (never failing open to onboarding), and perform preference updates atomically via `PreferencesDataStore.updatePreferences(transform)` inside `dataStore.edit { ... }`.
- **Non-Destructive Notification Delivery**: Never cancel an original notification if `NotificationManagerCompat.areNotificationsEnabled()` is false or the masked channel is blocked. Track self-cancellations in `NotificationShieldService` and use the `pg_masked_` tag prefix so `onNotificationRemoved` never deletes Pixel Guard's own placeholder.
- **Contextual Permission Requests**: Request `POST_NOTIFICATIONS` during onboarding; request `CAMERA` strictly on-demand when Intruder Selfie is toggled on in Settings. Default `isIntruderSelfieEnabled` to `false`.
- **Locale-Independent Formatting**: Always use `Locale.ROOT` for hex encoding, decoding, and string case transformations to eliminate character conversion bugs.
- **Release Build Log Sanitization**: All log statements must be guarded with `if (BuildConfig.DEBUG)` to prevent sensitive telemetry or exception leakage in production.

## Dependency Rules
- Declare all dependencies in `gradle/libs.versions.toml`.
- Do not add third-party networking, analytics, ad networks, or heavy UI frameworks without explicit approval.

## UI Rules
- Build all UI using **Jetpack Compose (`1.13.0`) with Material 3 `1.5.0` Expressive** tokens (`MaterialExpressiveTheme`, 8-tier `Shapes`, 30 `Typography` styles including `*Emphasized`, `MotionScheme`, `InsetFocusRingThemeConfiguration`).
- Use bundled **Material Symbols Rounded** drawables via `PixelGuardIcons` (`ic_ms_*.xml`); never add `material-icons-extended`. Declare `@DrawableRes` entries as `val` (never `const val`) for AGP 9 `nonFinalResIds` compatibility.
- Use Material 3 `1.5.0` and Compose `1.13` non-deprecated APIs cleanly across all screens: `MaterialTheme.shapes.*`, `MaterialTheme.motionScheme.*`, `ButtonDefaults.shapes()`, `InputChipDefaults.shapes()`, `MenuDefaults.*ItemShape`, `OutlinedSecureTextField` / `SearchBarDefaults.InputField` / `TextFieldState`, `SwipeToDismissBox(onDismiss = ...)`, `LocalClipboard`, and `androidx.lifecycle.compose.LocalLifecycleOwner` (ADR 067).
- Follow minimalist interface subtraction ("less is more"): omit gratuitous eyebrow labels, redundant `TopAppBar` empty or duplicate subtitles, duplicate inline helper prose, and decorative metadata pills (ADR 068).
- Use configuration-aware Compose localization/resource APIs inside Composables (`LocalLocale.current.platformLocale` and `stringResource()`); never invoke `Locale.getDefault()` or `LocalContext.current.getString()` directly inside Composable scopes.
- Maintain touch targets of at least **48dp x 48dp** for all interactive components.
- Support 120Hz LTPO display timing (<8.33ms per frame) during list rendering and scrolling.

## State Management
- Expose state from ViewModels using `StateFlow<T>` via `.asStateFlow()`.
- Never mutate state directly from composables; emit intents/callbacks to the ViewModel.
- Coordinate in-memory session unlock state strictly through `SessionManager`.
- Always make state transitions explicit via typed `sealed interface` hierarchies (`AppSessionState`, `RateLimitState`, `LockActivityState`, `ForegroundMonitoringState`, `AppGateState`, `NotificationShieldState`, `OnboardingStep`, `CameraCaptureState`); never encode state spaces into combinations of multiple nullable flags, timestamps, or disjoint variables.
- Lockout timestamps and durations persisted to DataStore must be cleaned up (`saveGlobalLockout(attempts, 0L, 0L)`) immediately upon natural expiry, both in in-memory countdown checks and during application cold-start reconciliation. Stale persisted lockouts must never trigger phantom lockouts on subsequent device unlocks.
- All successful authentications (both PIN and hardware biometrics in `LockActivity`, `MainActivity`, and `SessionManager.markAppUnlocked`) must invoke `SessionManager.resetPackageAttempts()` (never clearing an active global lockout), and biometric success callbacks must re-check `!SessionManager.isLockedOut(...)` before unlocking.
- Declare `android.permission.HIDE_OVERLAY_WINDOWS` in `AndroidManifest.xml` whenever `window.setHideOverlayWindows(true)` is active.
- UI lock components (`LockOverlayScreen`) must strictly isolate click-disabling gates (`isKeypadDisabled`) from rate-limiting lockout presentation (`currentLockout > 0`). Never reuse input disabling flags to render error or lockout countdown banners.

## Testing Rules
- Test cryptographic hashing, salt generation, and verification logic with unit tests.
- Verify grace period expiration and night lockdown calculations with deterministic timestamp tests.
- Always perform smoke verification on target hardware (connected Pixel 9) via ADB.

## Documentation Rules
- **Mandatory Documentation Updates**: Always immediately update relevant documentation files (`docs/DESIGN.md`, `docs/DECISIONS.md`, `docs/MEMORY.md`, `docs/TESTING.md`, etc.) in the SAME step whenever any code, UI, architectural, or configuration changes are made.
- **Architectural Decision Records (ADRs)**: Every non-trivial architectural, design, or testing decision must be promptly appended to `docs/DECISIONS.md`.
- **Session Memory Tracking**: Always update `docs/MEMORY.md` with active status, recently completed tasks, and current session handoff notes.

## Git & Workspace Rules
- Do not commit generated build outputs (`build/`, `.gradle/`, `*.apk`, `local.properties`).
- Maintain `.antigravityignore` at root to prevent build artifacts, bytecode (`*.dex`, `*.class`), caches, and temporary debug captures from consuming AI context and degrading semantic search.
- **Immediate Ephemeral Cleanup**: Always delete temporary files and folders (adb screencaps `*.png`, UI hierarchy dumps `ui.xml`, scratch logs, or test dumps) immediately once their work is completed. Never leave ephemeral artifacts in the repository.
- Keep commit messages concise, descriptive, and prefixed with the affected component (e.g., `feat(ui):`, `fix(perf):`).

## Performance Rules
- **Icon Pre-Rasterization**: App icons must be pre-converted into 120x120 Bitmaps on `Dispatchers.IO` in background coroutines.
- **O(1) In-Memory Lookups**: Parse JSON strings outside Lazy lists using `remember`; do not parse JSON inside row composables.
- **Lazy Recycling**: Provide `key` and `contentType` parameters in all `LazyColumn` implementations.
- **Memoization**: Memoize complex counts or filtered sub-lists with `remember(allApps)` to avoid repeated list iterations during scroll.
- **Screen-Off Deep Sleep**: Foreground monitoring loops must cancel coroutines immediately on `ACTION_SCREEN_OFF` and resume on `ACTION_SCREEN_ON` to allow CPU deep sleep.
- **Launcher Resolution Caching**: High-frequency polling loops must cache resolved default launcher package names with a TTL (60s) to eliminate unnecessary IPC binder overhead.

## Deployment & Build Rules
- **Always Install Production (Release) Build**: Always compile and install the release build (`assembleRelease` -> `app-release.apk`) to target devices. Never deploy debug builds unless explicitly instructed by the user.

## Forbidden Practices
- **DO NOT** deploy debug builds (`app-debug.apk`) to physical devices; always build and deploy production release builds (`app-release.apk`).
- **DO NOT** leave temporary debug files, screencaps, or UI dumps in the workspace after work is completed.
- **DO NOT** use `DEVICE_CREDENTIAL` in `BiometricPrompt.PromptInfo`.
- **DO NOT** execute `app.icon.toBitmap()` synchronously inside `@Composable` functions.
- **DO NOT** re-introduce `AccessibilityService` or `BIND_ACCESSIBILITY_SERVICE`—this triggers Google Pay, PhonePe, and UPI fraud blocks (use `UsageStatsManager` & `AppLockForegroundService` per ADR 056).
- **DO NOT** use ephemeral in-memory fallback AES keys in production when `AndroidKeyStore` is unavailable (throw `SecurityException`).
- **DO NOT** create long-lived application or service `CoroutineScope` instances without `SupervisorJob()`.
- **DO NOT** omit `onNotificationRemoved` cancellation in `NotificationListenerService` (prevents orphaned/zombie notifications).
- **DO NOT** request or add `android.permission.INTERNET` to the project manifest.
- **DO NOT** hardcode non-theme colors for layout backgrounds or typography.
- **DO NOT** re-introduce hardcoded `RoundedCornerShape(...)` literals, manual `FontWeight` overrides in UI screens, `spring(...)` literals, legacy `PasswordVisualTransformation`/`OutlinedTextField(value = ...)` inputs, or gratuitous eyebrow pills/redundant copy (ADRs 067–068).
- **DO NOT** hardcode default or fallback PIN strings (e.g. "1234") — enforce user onboarding setup.
- **DO NOT** emit raw package names or sensitive telemetry in `Log.i/d` without `BuildConfig.DEBUG` guards.
- **DO NOT** suggest, propose, or build calculator launcher icon disguises, fake calculator cloaks, or hidden passcode calculations. This constraint is permanent across all versions.

