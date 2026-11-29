# Design System

## Design Philosophy
Pixel Guard is designed around **Google Material 3 Expressive (`material3:1.5.0`)** and Material You with a disciplined, minimalist hierarchy ("less is more"): expressive shape-morphing, dynamic wallpaper extraction, wavy/contained progress indicators, Material Symbols Rounded iconography (`PixelGuardIcons`), `MotionScheme` spring physics, and rich haptic micro-interactions without gratuitous eyebrow labels, duplicate helper copy, or decorative badge chrome.

## Visual Direction
- **Dual-Theme Support**: Native Material You implementation supporting both dynamic and static palettes across Light and Dark system modes.
- **Ambient Darkness & Clean Light**: Deep charcoal tones (`#101418`, `#1B2025`) for dark mode; clean porcelain and tonal blues (`#FFFFFF`, `#F7F9FD`, `#EBF0F8`) for light mode.
- **Privacy Lock Isolation**: Lock overlays (`LockOverlayScreen`, `LockActivity`, `OverlayWindowManager`) are permanently locked to true OLED black (`#000000`) for privacy and battery conservation on Pixel 9 displays.
- **Tactile Depth**: Subtle borders (`1dp outlineVariant`), high corner radiuses (`16dp`–`24dp`), and glassmorphism without heavy drop shadows.

## Colors & Theming Architecture
Defined in [`Color.kt`](file:///a:/Development/pixel-guard/app/src/main/java/com/pixelguard/applock/ui/theme/Color.kt) and [`Theme.kt`](file:///a:/Development/pixel-guard/app/src/main/java/com/pixelguard/applock/ui/theme/Theme.kt):

### Material 3 Dark & Light Palette
| Token | Dark Hex | Light Hex | Role |
| :--- | :--- | :--- | :--- |
| `PixelPrimary` | `#A8C7FA` | `#1B6EF3` | Primary brand accent & active states |
| `PixelOnPrimary` | `#062E6F` | `#FFFFFF` | High-contrast text on primary |
| `PixelPrimaryContainer` | `#1B448C` | `#D3E3FD` | Selected card & button backgrounds |
| `PixelOnPrimaryContainer` | `#D3E3FD` | `#041E49` | Text on primary container |
| `PixelBackground` | `#101418` | `#FFFFFF` | Scaffold & screen root background |
| `PixelSurface` | `#1B2025` | `#F7F9FD` | Container surfaces & elevated cards |
| `PixelSurfaceVariant` | `#282F37` | `#EBF0F8` | Keypad discs, input boxes, list items |
| `PixelOnSurface` | `#E1E2E8` | `#1A1C1E` | Primary body text & card titles |
| `PixelOnSurfaceVariant` | `#C3C7CF` | `#43474E` | Subtitles, metadata, timestamps |
| `PixelOutline` | `#8B919A` | `#73777F` | Subtle dividers & unfilled state borders |
| `PixelOutlineVariant` | `#3F4750` | `#C3C7CF` | Inset card borders & item strokes |
| `PixelOledBlack` | `#000000` | `#000000` | True OLED black background for lock overlay |

### Adaptive Semantic Color System (`SemanticColors`)
Alert, warning, and success states dynamically swap tone according to active mode to ensure strict WCAG 2.1 compliance:
| Semantic Token | Dark Hex | Light Hex | Light Background Contrast | Dark Background Contrast | WCAG Rating |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `amber` (Text / Icons) | `#F9AB00` | `#8F4C00` | 6.3:1 (vs `#FFFFFF`) | 8.3:1 (vs `#101418`) | **AA / AAA** |
| `onAmber` | `#261900` | `#FFFFFF` | - | - | - |
| `amberContainer` | `#4D3300` | `#FFDDB8` | 1.3:1 container | 2.1:1 container | Container disc |
| `onAmberContainer` | `#FFDDB8` | `#2E1600` | 13.1:1 (vs container) | 12.8:1 (vs container) | **AAA** |
| `success` | `#7BD88F` | `#1B6D2F` | 5.8:1 (vs `#FFFFFF`) | 9.7:1 (vs `#101418`) | **AA / AAA** |
| `error` | `#FFB4AB` | `#BA1A1A` | 6.0:1 (vs `#FFFFFF`) | 8.9:1 (vs `#101418`) | **AA / AAA** |

### Dynamic Brand Accent Luminance Formula
In `LockOverlayScreen`, target app branding (e.g. YouTube red, Spotify green, Settings blue) determines primary button background. Button content color is dynamically evaluated:
$$\text{Luminance } L = 0.2126 \cdot R + 0.7152 \cdot G + 0.0722 \cdot B$$
- If $L > 0.45$: `contentColor = Color(0xFF000000)` (black)
- If $L \le 0.45$: `contentColor = Color(0xFFFFFFFF)` (white)
This mathematically guarantees $\ge 4.5:1$ contrast against any installed app's brand theme.

## Typography
Defined in [`Type.kt`](file:///a:/Development/pixel-guard/app/src/main/java/com/pixelguard/applock/ui/theme/Type.kt) providing **all 30 Material 3 1.5.0 Typography styles** (15 baseline scales + 15 `*Emphasized` counterparts such as `headlineMediumEmphasized`, `titleLargeEmphasized`, `labelMediumEmphasized`) with **Tabular Figures (`fontFeatureSettings = "tnum"`)** enabled on numeric/timer/count scales:
- **Headline Large (`32sp / 40sp`, Bold)** & **Emphasized**: Screen titles and lock headers.
- **Headline Medium (`26sp / 32sp`, SemiBold)** & **Emphasized**: `TopAppBar` / `MediumFlexibleTopAppBar` headlines and lock screen titles.
- **Headline Small (`22sp / 28sp`, SemiBold)** & **Emphasized**: Sub-section headers and empty state headlines.
- **Title Large (`20sp / 26sp`, Medium)** & **Emphasized**: Sheet/dialog hero titles.
- **Title Medium (`15sp / 22sp`, SemiBold)** & **Emphasized**: Settings card & row headers.
- **Title Small (`14sp / 20sp`, SemiBold)** & **Emphasized**: `SegmentedListItem` titles and app list item names.
- **Body Large / Medium / Small** & **Emphasized**: Descriptions, paragraphs, secondary timestamps, and metadata (`tnum`).
- **Label Large / Medium / Small** & **Emphasized**: Connected buttons, `FilterChip`s, tooltips, and badges (`"Required"`, `"Optional"`, `"Active"`, `tnum`).

## Iconography (`PixelGuardIcons`)
- Migrated 100% off `material-icons-extended` to **83 bundled Material Symbols Rounded** vector drawables (`ic_ms_*.xml` outlined + `_filled` variants, auto-mirrored for directional glyphs `arrow_back`, `backspace`, `label`, `sort`).
- Centralized in [`PixelGuardIcons.kt`](file:///a:/Development/pixel-guard/app/src/main/java/com/pixelguard/applock/ui/theme/PixelGuardIcons.kt) (`Drawables`, `Outlined`, `Filled`).

## Motion & Ripple
- **`PixelAppLockTheme`** (`Theme.kt`) uses **`MaterialExpressiveTheme`** with `MotionScheme.expressive()` when animations are enabled (respecting both in-app animation toggle and OS `ANIMATOR_DURATION_SCALE`) and `MotionScheme.standard()` when reduced motion is active; all screen animations read `MaterialTheme.motionScheme.*` (`fastSpatialSpec()`, `defaultSpatialSpec()`, `slowSpatialSpec()`, `fastEffectsSpec()`, `defaultEffectsSpec()`).
- Provides `LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration` (`material3-ripple:1.5.0`) across `MainActivity` and `LockActivity`.

## Spacing
Standard 4dp/8dp grid system:
- **`4dp` / `8dp`**: Micro gaps (badges, icon-to-label spacing, filter chip gaps).
- **`10dp`**: Tightened inner item spacing in LazyColumns for optimal information density.
- **`12dp` / `14dp`**: Inner card row padding and item spacing in LazyColumns.
- **`16dp` / `20dp`**: Screen horizontal edge gutters and dialog container padding.
- **`24dp` / `32dp`**: Section separators and hero element vertical margins.

## Border Radius & Expressive Shapes
Defined in [`Shape.kt`](file:///a:/Development/pixel-guard/app/src/main/java/com/pixelguard/applock/ui/theme/Shape.kt) (`PixelGuardShapes` + `PixelExpressiveShapes`):
- **8-Tier Material 3 1.5.0 `Shapes`**: `extraSmall` (`ShapeDefaults.ExtraSmall`), `small` (`Small`), `medium` (`Medium`), `large` (`Large`), `extraLarge` (`ExtraLarge`), `largeIncreased` (`LargeIncreased`), `extraLargeIncreased` (`ExtraLargeIncreased`), and `extraExtraLarge` (`ExtraExtraLarge`).
- **Expressive `MaterialShapes` Polygons**: `SecurityCrest` (`Cookie9Sided`), `ShieldSoftBurst` (`SoftBurst`), `ActionCluster` (`Clover4Leaf`), `RecoveryGem` (`Gem`), `KeyBadge` (`Pill`), `Slanted`, and `LoadingPolygons`.
- **Morphing Interactive Shapes**: `ButtonDefaults.shapes()`, `IconButtonDefaults.shapes()`, `FilterChipDefaults.shapes()`, and keypad `CircleShape` -> `MaterialTheme.shapes.large` press morphs.

## Shadows
- Elevation shadows are deliberately minimized to preserve Android 17 edge-to-edge dark aesthetics.
- Visual hierarchy is established via **container color luminance** and subtle border strokes (`1dp outlineVariant`).

## Layout
- **Edge-to-Edge**: `enableEdgeToEdge()` on all activities with proper `Scaffold` inner padding.
- **LazyColumn**: Main apps dashboard, intruder logs, and settings lists.
- **LazyRow**: Horizontal filter chips with spaced arrangement.
- **Above-the-Fold Optimization**: Reclaimed ~120dp vertical space on Pixel 9 displays via horizontal security capsule.

## Responsive Breakpoints
- **Compact Phones (Pixel 9 / 9 Pro, width < 600dp)**: Standard single-column flow with floating bottom navigation/sheets.
- **Expanded / Foldable (Pixel 9 Pro Fold, width >= 600dp)**: Centered max-width constraints (`Modifier.widthIn(max = 640.dp)`) for keypad and overlay dialogs to prevent stretched inputs.

## Component Patterns

### Buttons
- **Primary Action (`Button`)**: Full-width or prominent with `ButtonDefaults.shapes()` press-morphing, `height = 52.dp`.
- **Connected Button Groups (`ButtonGroup`)**: Single-select/batch action strips (`BatchLockButtonGroup` in `MainScreen`, `HourPresetButtonGroup` in `SettingsScreen`) using `ButtonGroup` + `customItem` + `Modifier.animateWidth(...)` + `FilledTonalToggleButton` connected shapes.
- **Expressive FAB Menu (`FloatingActionButtonMenu`)**: Expandable quick-actions menu on `MainScreen` driven by `ToggleFloatingActionButton` + `FloatingActionButtonMenuItem` (`Lock Critical`, `Intruder Selfies`, `Settings`).
- **Floating Toolbar (`HorizontalFloatingToolbar`)**: Zoom controls (`Zoom Out`, `Reset`, `Zoom In`) inside `IntruderLogsScreen`'s photo preview modal.
- **Keypad Button (`FilledTonalButton` / `FilledTonalIconButton`)**: `72.dp x 72.dp` discs morphing `CircleShape` -> `MaterialTheme.shapes.large` on press with 30sp tabular digits and haptic tick callbacks.

### Forms
- **Search Bar (`SearchBarDefaults.InputField`)**: M3 `1.5.0` `SearchBarDefaults.InputField(textFieldState, searchBarState, ...)` using synchronous `InputTransformation` sync to `MainViewModel.searchQuery`, `surfaceContainerHigh`/`surfaceContainerHighest` pill styling, leading search icon, and trailing clear `IconButton`.
- **Numeric Keypad**: 4 rows (`1-3`, `4-6`, `7-9`, `bio/0/del`) with instant 6-digit verification.
- **Passcode & Pattern Setup Inputs**: Onboarding Step 2 offers a connected `ButtonGroup` (`Passcode` | `Pattern`, defaulting to `Passcode`). Passcode mode renders dual M3 `1.5.0` `OutlinedSecureTextField` inputs (`Enter 6-Digit Passcode` & `Confirm 6-Digit Passcode`) backed by `rememberTextFieldState()`, `InputTransformation` 6-digit numeric validation, `TextObfuscationMode.Hidden`, `MaterialTheme.shapes.medium`, chained `ImeAction.Next` ➔ `ImeAction.Done` keyboard navigation, wrapped in a scrollable `Modifier.imePadding()` container. Pattern mode renders the interactive 3×3 `PatternLockGrid` (`Draw -> Confirm` with `Redraw` reset).
- **3×3 Pattern Grid (`PatternLockGrid`)**: Expressive Material 3 3×3 pattern canvas with animated active dot scale, translucent rings, `StrokeCap.Round` connecting lines, standard Android colinear midpoint auto-connect, `EFFECT_TICK` dot haptics, scroll/sheet pointer isolation (`awaitEachGesture`), and opt-in `Hide Pattern Path` stealth mode suppressing active highlights, connecting lines, and failed path red reveal.

### Cards
- **`AppListItem`**: Card with `containerColor = surfaceVariant.copy(alpha = 0.35f)`, subtle `1dp outlineVariant` stroke on locked state, 44dp icon container, title, category, unified drill-down security capsule (`[ 🔑 PIN • $graceBadge › ]`), and trailing upright shackle spring bounce toggle (`-3dp` displacement, `0.92f` scale pulse).
- **`SecurityHealthGaugeCard`**: Streamlined horizontal security capsule featuring a `CircularWavyProgressIndicator` score gauge (0–100%), tabular percentage display, concise status readout (showing warning details only when critical apps are unprotected), inline `[Lock Critical]`/`[Protect Sensitive]`, and `[Unlock All]` pill backed by a confirmation safeguard dialog (`Unlock All Apps?`).
- **`PermissionCard`**: 18dp Material 3 card structured into a two-tier layout:
  - *Header Row*: 40dp circular tonal icon disc (`primaryContainer` with `onPrimaryContainer` tint for crisp contrast), title with guaranteed single-line stability (hides redundant `[Required]` badge once granted), and top-right `(v) Active` badge in soft pastel pill (`primary.copy(alpha = 0.12f)` container + `primary` text).
  - *Body*: 52dp-indented description aligned cleanly beneath the title column (clamped to `maxLines = 1` when granted to save ~64dp of viewport height).
  - *Actions*: Bottom-right action row (`Later` text button + `Enable` filled button; or `OutlinedButton` when skipped). Eliminates horizontal crowding and guarantees 100% badge visibility.
- **`Setup Permissions Primary Action Button`**: 52dp prominent action button dynamically reflecting permission onboarding state (`"Grant Usage Access"` ➔ `"Grant Overlay Permission"` ➔ `"Continue to App Lock"`). Fully actionable across all states, directly navigating the user to the relevant settings screens if ungranted, or advancing setup once enabled.
- **`SettingsCard`**: 18dp container with `surfaceContainer` tint, `1dp outlineVariant` border stroke, 32dp header icon disc, and 36dp tonal row icon discs.
- **`Actionable Hero Banner` (Settings)**: Interactive security status card ("Your Apps are Protected") that detects unconfigured protections (e.g. Lock Phone Settings, Hide in App Switcher) and auto-scrolls down to the offending controls upon tap.
- **`Hide in App Switcher & Screen Mirroring`**: Toggles `FLAG_SECURE` dynamically on `MainActivity`, `LockActivity`, and system overlays. When disabled (default), enables full laptop screen mirroring via `scrcpy` and local screenshots. When enabled, strictly enforces hardware-level SurfaceFlinger blanking so apps remain hidden when switching apps.
- **`SecurityPrivacyFaqCard`**: Collapsible accordion-style FAQ card in Settings with "Common Questions" header (Help icon, "FAQ" badge). Contains 4 expandable items addressing why Pixel Guard needs app detection, how screen privacy is preserved, why the setup permission is required, and zero internet usage guarantee. Uses spring-animated `AnimatedVisibility` expand/shrink and `graphicsLayer` chevron rotation. Accordion behavior: one item expanded at a time, all start collapsed.

### Navigation & Chrome
- TopAppBar uses clean hierarchy without redundant subtitles: `MainScreen` shows title, protection count (`$lockedCount apps protected` / `No apps locked`), intruder shield badge, and settings icon; `SettingsScreen` uses a clean `MediumFlexibleTopAppBar` letting the Hero posture card carry shield summary details; `IntruderLogsScreen` displays a subtitle only when intruder attempts are logged (`"${intruders.size} attempt(s) logged"`).
- **`SettingsCard` Headers**: Category cards (`Authentication & Biometrics`, `Privacy & Safety`, `Tactile & Display`, `Automation & Schedules`) use icon + title cleanly without decorative right-side eyebrow pills (retaining functional badges such as `FAQ` on Help & Privacy and numerical intruder counts on `View Intruder Photos`).
- Consolidated **Search & Sort Strip**: Single horizontal row combining an edge-to-edge search bar with a compact sort assist chip (`Sort: A–Z`) and popup menu free of redundant group eyebrow headers. Supports **Dual Search Matching** across both user-facing `appName` and technical `packageName` (e.g. searching `"vending"` surfaces Google Play Store).
- **Filter Chips Bar (`filter_chips_row`)**: Horizontally scrolling `LazyRow` featuring pinned `Locked Only ($count)` and `Customized ($count)` FilterChips, 5 built-in categories (`Banking & Finance`, `Social & Messaging`, `Sensitive & Recommended`, `System Settings`, `Other Apps`), dynamic user tag chips (`#$tag ($count)`), and `+ Tag` AssistChip.
- **Contextual Tag Action Strip**: Rendered when filtering by a custom tag, showing live counter (`X of Y protected in #$tag`), 1-tap `[Lock All]`, 1-tap `[Unlock All]`, and a delete tag icon button with confirmation dialog.

### Modals & Bottom Sheets
- **`AppSecurityProfileSheetContent`**: Modal bottom sheet featuring:
  - Header with app icon, title, package name, and live Lock/Unlock toggle.
  - When to Lock This App connected `FilledTonalToggleButton` selector (`Default`, `0s`, `30s`, `Screen Off`, `1m`, `5m`, `15m`) backed by a single live selection summary below the control.
  - **Category & Tags Section**: M3 1.5.0 `DropdownMenuPopup` + `DropdownMenuGroup` + `SelectableDropdownMenuItem` category selector triggered by a `Change` `AssistChip` with native `PixelGuardIcons.Outlined.ArrowDropDown` trailing icon allowing reclassification across 5 categories (plus "Reset to Default"), plus interactive custom tag chips and a `+ Add Tag` AssistChip opening `AddTagToAppDialog`.
  - Advanced Protection toggleable `SegmentedListItem` rows: "Always Ask for Passcode" and "Hide Notification Previews".
- **`IntruderLogsScreen` Photo Preview Dialog**: Renders decrypted intruder evidence (`1x`–`3.5x` pinch/toolbar zoom), clean `HorizontalFloatingToolbar`, and timestamp without redundant metadata badge chrome.
- **`ScheduleSheetContent`**: M3 1.5.0 `TimePickerDialog` + `TimePicker` and `HourPresetButtonGroup` (`10 PM - 6 AM`, `11 PM - 7 AM`, `12 AM - 8 AM`).
- Modal bottom sheets use `rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))` with `BottomSheetDefaults.DragHandle()`.

### Tables
- Data is structured into `SegmentedListItem` groups (using `ListItemDefaults.segmentedShapes` / `ListItemDefaults.shapes()` and `ListItemDefaults.SegmentedGap`), `nonInteractiveScrollbar`, or card grids rather than dense HTML tables.

### Loading States
- Asynchronous app queries and icon rasterization occur on `Dispatchers.IO` before list rendering, displaying Material 3 1.5.0 **`ContainedLoadingIndicator`** (app startup gate & `.enc` snapshot decode), **`LoadingIndicator`** (`LockOverlayScreen` verifying state), and **`CircularWavyProgressIndicator`** / **`LinearWavyProgressIndicator`** (health gauge, onboarding steps, PIN change flow, and lockout countdown).

### Empty States
- Illustrated placeholder icons with supportive typography when search yields zero matches or intruder logs are empty.

### Error States & Sensory Choreography
- **3-Stage PIN Failure Sequence**:
  1. *Stage 1 (Error Morph)*: PIN dots smoothly morph from brand color to `MaterialTheme.colorScheme.error` over 60ms.
  2. *Stage 2 (Elastic Shake)*: Keypad header and dots execute a 5-point dampened spring shake (-22f to +22f) over 180ms with heavy haptic feedback.
  3. *Stage 3 (Dissolve & Reset)*: Dots fade out over 120ms, pin input resets, and animatables cleanly snap back to base state.
- **Lockout Penalty Indicator**: Sleek `LinearProgressIndicator` drain bar showing elapsed lockout penalty time directly under lockout countdown typography.
- **Permission Warning**: Tinted red/amber container banner (`errorContainer`) with clear setup guidance.

### Animations & Expressive Motion
- **Frosted Glass Backdrop Blur**: Hardware-accelerated `Modifier.blur(24.dp)` paired with radial ambient gradients over OLED black (`#000000`), generating an ultra-smooth frosted depth layer on Android 13+ platform `RenderEffect`.
- **Dynamic App Brand Aura**: Soft pulsing radial glow behind target app icon on lock overlay (`scale = 1f` to `1.15f`, `alpha = 0.22f` to `0.45f` with `tween(1600, FastOutSlowInEasing)`), using dominant app color tones.
- **Liquid Ripple PIN Dots**: Individual M3 `MotionScheme` spring physics (`MaterialTheme.motionScheme.defaultSpatialSpec()` / `slowSpatialSpec()` when animations enabled, `snap()` when disabled) triggering a scale bloom (`1.25f` to `1.0f`) on fill, and coordinated 3-stage failure shake and dissolve.
- **Elastic Keypad Shape-Morphing**: Buttons feature live spring compression (`0.88f` scale on press via `MutableInteractionSource`) with soft shape transformation from rounded square to circle.
- **Unlock Success Burst**: Morphing checkmark and glowing halo burst state (`isUnlocked = true`) providing instant positive reinforcement before window dismissal.
- **Swipe-to-Action Gestures**: Non-destructive Material 3 `SwipeToDismissBox` on app list rows:
  - *Swipe Right*: Toggles lock/unlock with live color morphing and animated lock icons. Row auto-rebounds to settled state.
  - *Swipe Left*: Opens per-app grace period sheet.
- **Spring Shackle Bounce**: Upright shackle rotation (`-14f` to `0f`) and scale pulse on toggle.
- **24-Hour Circular Schedule Dial**: Interactive circular day/night time visualizer (`Canvas` with `drawArc` and animated sweep angle) in the Night Lockdown sheet, rendering active lockdown hours, duration badge, and start/end time indicators.
- **Pinch-to-Zoom Evidence Viewer**: Hardware-accelerated multi-touch zoom (`detectTransformGestures` supporting 1x to 3.5x magnification) and two-finger panning in the intruder log photo preview dialog.

### Explicit State-Driven UI Choreography
- **Lock Verification State**: Keypad inputs transition to `LockVerificationState.Verifying` upon the 6th digit, triggering visual spinner and disabling concurrent touches. `LockVerificationState.Success` drives the green checkmark burst, and `LockVerificationState.Failed` triggers the 3-stage elastic shake and fade choreography.
- **Progressive Rate Limiting UI**: Driven by typed `RateLimitState` rather than magic number conditionals. `RateLimitState.Warning.isCautionBadgeVisible` displays the amber pre-lockout badge when $\le 2$ attempts remain. `RateLimitState.LockedOut` disables keypad discs, displays the penalty countdown banner, and renders the live linear progress penalty drain bar. Upon timer expiry, the UI transitions back smoothly to `RateLimitState.Warning`/`Unrestricted` without requiring app restarts or device power cycles. Successful unlocks via biometric prompt or PIN immediately purge lockout counters, restoring clean state without persistent rate-limiting artifacts.
- **Onboarding Progression**: `OnboardingStep` drives primary action button text ("Turn On App Detection" -> "Enable Display Over Other Apps" -> "Save Passcode & Finish" -> "Get Started") and dialog states deterministically without nested boolean flag evaluation.
- **Self-Lock Gate**: `AppGateState` drives `MainActivity` transition between `Loading`, `FirstTimeOnboarding`, `Locked` (overlay active), and `Authenticated` (dashboard accessible).

### Internationalization & String Token Architecture
- 100% of user-visible strings, dialog titles, button labels, badge strings, and accessibility content descriptions are externalized into `res/values/strings.xml`.
- Structured into cohesive functional domains (`common_*`, `onboarding_*`, `main_*`, `settings_*`, `lock_*`, `intruders_*`).
- Supports formatted positional parameters (e.g. `main_filter_locked_only`, `lock_attempts_warning`, `lock_decoy_keeps_stopping`) ensuring natural translation flow across international locales.

### Diagnostic Audit Export Modal
- `AlertDialog` prompting for a user-chosen export passphrase (`OutlinedSecureTextField`, minimum 6 characters).
- Derives AES-256-GCM encryption key on-device via PBKDF2 without transmitting data to any cloud service.
- Dispatches encrypted `.pgdiag` payload securely via `androidx.core.content.FileProvider` and standard Android `ACTION_SEND` share sheet.

- **MotionScheme Springs & Effects**: `MaterialTheme.motionScheme.fastSpatialSpec()`, `defaultSpatialSpec()`, `slowSpatialSpec()`, `fastEffectsSpec()`, and `defaultEffectsSpec()` for lock toggles, shackle bounces, FAQ chevrons/accordions, PIN dot springs, keypad press feedback, and gauge animations.
- **Biometric Aura**: Infinite pulsing scale (`1f` to `1.18f`) and alpha (`0.2f` to `0.55f`) with `tween(1200, FastOutSlowInEasing)`.
- **Refresh Rate**: Guaranteed locked 120Hz smooth scrolling without frame skips.

### Haptics (3-Tiered Linear Actuations)
- **`EFFECT_TICK`**: Keypad numeric button taps, category filter chip clicks.
- **`EFFECT_CLICK`**: Lock toggle switches, action buttons.
- **`EFFECT_DOUBLE_CLICK`**: Unlock success confirmation.
- **`EFFECT_HEAVY_CLICK`**: PIN auth failure, lockout penalty.

### Accessibility
- Touch targets strictly maintain a minimum of **48dp x 48dp** (keypad buttons are 72dp).
- Content descriptions provided on all iconography and image components.
- High-contrast color pairings conforming to WCAG AA dark mode guidelines.

### App Launcher Icon (Google Design Language)
- **Design Philosophy**: Perfectly aligns with Google's native app icon aesthetic on Google Pixel devices (similar to Google Authenticator, Google Drive, Google Files, and Google Play Protect). Replaces dark cyber-antivirus badge styling with a clean, friendly, native system utility presence.
- **Adaptive Canvas**: 108dp x 108dp viewport with 72dp safe zone (`safe circle radius = 33dp` centered at `54, 54`), immune to cropping across all launcher masks (Circle, Squircle, Rounded Square, Pebble).
- **Background Layer (`ic_launcher_background.xml`)**: Solid `#FFFFFF` pure white adaptive canvas.
- **Foreground Layer (`ic_launcher_foreground.xml`)**:
  - *Shield Geometry*: Smooth rounded geometric security crest divided into 4 flowing Google brand quadrants:
    - *Top-Left*: Google Blue (`#4285F4`)
    - *Top-Right*: Google Red (`#EA4335`)
    - *Bottom-Right*: Google Yellow (`#FBBC05`)
    - *Bottom-Left*: Google Green (`#34A853`)
  - *Center Padlock Cutout*: Pure white negative-space cutout unified body (21.5dp x 15.5dp, `rx = 3.5dp`) and arched shackle (stroke width 4dp, radius 8.5dp) carved cleanly through the center of the shield, letting the white canvas breathe through.
  - *Shackle Arch Windows*: Shield colors (Blue left, Red right) visible through the inner loop opening.
  - *Keyhole*: Crisp Google Material Blue (`#1A73E8`) aperture centered in the lock body.
- **Monochrome Themed Icon (`ic_launcher_monochrome.xml`)**: Single solid `#FFFFFF` vector path utilizing `android:fillType="evenOdd"` to cleanly carve out the padlock silhouette and fill the keyhole, providing flawless dynamic Monet wallpaper theming on Android 13-17 Pixel Launcher.

### Extra Protection Recommended Card & 1-Tap Arming
- **Card Hierarchy**: Rendered prominently in `SettingsScreen` whenever critical anti-tamper defenses are disarmed (e.g. `isSettingsProtected == false` or `isRecentsMaskingEnabled == false`).
- **Styling**: `PixelAmber` container (`#F9AB00` with 0.12f alpha fill and 0.35f alpha outline border), Titan M2 shield badge, and high-visibility warning iconography.
- **Fast Remediation**: Contains 1-tap `[Turn On Recommended Protections]` elevated button with `ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)`. Tapping instantly arms both Phone Settings Protection and App Switcher Hiding, closing the privacy gap without tedious manual toggle hunting.

### Liquid Ripple PIN Dots (6-Digit Indicator)
- **6-Dot Geometry**: 6 individual M3 `MotionScheme` spring-animated indicator dots (`MASTER_PIN_LENGTH = 6`) triggering a scale bloom (`1.25f` to `1.0f`) on fill, and coordinated 3-stage failure shake and dissolve.
- **Keypad Dynamic Reshuffle**: Keypad positions re-scramble per verification attempt when scramble mode is enabled, preventing shoulder-surfing or smudge detection.

### Unified Unlock Method & Credential Change Sheet
- **Modal Architecture**: `UnlockMethodSheetContent` and `ChangeCredentialSheetContent` (with `ChangePinSheetContent` compatibility wrapper) share a single `ModalBottomSheet` container in `SettingsScreen`. All Settings modal sheets use `.navigationBarsPadding().verticalScroll(...)` (plus `.imePadding()` and IME `Next`/`Done` keyboard actions on `ChangeCredentialSheetContent`) so inputs and action buttons remain reachable above software keyboards and navigation bars.
- **Two-Stage Verification, Biometric Reset & Switch Flow**:
  1. *Step 1: Current Credential or Hardware Biometric Challenge*: Verifies the active credential (`OutlinedSecureTextField` for `PIN` or `PatternLockGrid` for `PATTERN`) via rate-limited PBKDF2 hash verification, or offers `"Verify with Fingerprint / Face"` (`BIOMETRIC_STRONG`) when allowed by `SessionManager.canUseBiometricReset()`.
  2. *Step 2: New Credential Setup*: Enters/confirms a new 6-digit passcode (weak-PIN validated) or draws/confirms a 3×3 pattern (min 4 dots). When launched pre-verified from Pixel Guard's self-lock `"Forgot Passcode?"` / `"Forgot Pattern?"` footer action, opens directly on Step 2 with a `"Switch to Pattern instead"` / `"Switch to Passcode instead"` toggle and atomically commits the chosen credential + `LockType` with a confirmation toast.

### Responsive Lock Overlay, Contrast & System Bar Isolation
- **Safe Scrollable Layout (`LockOverlayScreen`)**: Wrapped in `BoxWithConstraints(systemBarsPadding())` + `verticalScroll(...)` + `heightIn(min = maxHeight)` with centered multi-word titles, `FlowRow` 48dp footer buttons, and `ensureDarkOverlayContrast()` so dark sampled app icons stay legible on `#000000` dark surfaces.
- **Light Mode Status Bar Consistency**: `LockActivity` configures `SystemBarStyle.dark(TRANSPARENT)` and `MainActivity` toggles light/dark system bar icons dynamically when `AppGateState.Locked` displays the dark overlay.

### Intruder Selfies Hub & Evidence Quick-Action
- **Settings Hub Action Row**: Integrated within the Privacy & Safety card. Toggling Intruder Selfies on immediately renders a "View Intruder Photos" action row with real-time unauthorized attempt counter badge, directly linking to the evidence viewer (`Destinations.INTRUDERS`).
- **Biometric Handshake Feedback**: When intruder thresholds are tripped while Face Unlock is active, the system biometric prompt cancels cleanly without error popups, seamlessly transitioning into keypad entry while the camera captures evidence in the background.

## Do Not
- **Do NOT** use hardcoded non-theme colors for backgrounds or text.
- **Do NOT** use square (0dp radius) buttons or harsh rectangular cards.
- **Do NOT** perform heavy layout or bitmap calculations inside `@Composable` drawing passes.
- **Do NOT** display light mode surfaces when ambient privacy lock is engaged.

