package com.pixelguard.applock.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.ui.res.stringResource
import com.pixelguard.applock.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.annotation.DrawableRes
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import com.pixelguard.applock.ui.theme.PixelGuardIcons
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.ui.common.PatternLockGrid
import com.pixelguard.applock.ui.main.MainViewModel
import com.pixelguard.applock.ui.theme.semanticColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToIntruders: () -> Unit = {},
    isBiometricHardwareAvailable: Boolean = true,
    onPromptBiometricForReset: ((onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit)? = null
) {
    val prefs by viewModel.preferences.collectAsState()
    val pendingCredentialReset by viewModel.pendingCredentialReset.collectAsState()
    val lockoutVersion by com.pixelguard.applock.domain.usecase.SessionManager.lockoutVersion.collectAsState()
    val context = LocalContext.current
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.updatePreference { it.copy(isIntruderSelfieEnabled = isGranted) }
    }
    var showUnlockMethodSheet by remember { mutableStateOf(false) }
    var changeCredentialTargetType by remember { mutableStateOf<LockType?>(null) }
    var isResetPreVerified by remember { mutableStateOf(false) }
    val canUseBiometricsNow = remember(prefs, lockoutVersion, isBiometricHardwareAvailable, context.packageName) {
        com.pixelguard.applock.domain.usecase.SessionManager.canUseBiometricReset(
            isBiometricsEnabled = prefs.isBiometricsEnabled,
            isHardwareEnrolled = isBiometricHardwareAvailable,
            isScheduleEnabled = prefs.isScheduleEnabled,
            scheduleStartHour = prefs.scheduleStartHour,
            scheduleEndHour = prefs.scheduleEndHour,
            isNightLockdownPinOnly = prefs.isNightLockdownPinOnly,
            isLockedOut = com.pixelguard.applock.domain.usecase.SessionManager.isLockedOut(context.packageName)
        )
    }

    LaunchedEffect(pendingCredentialReset) {
        val resetType = pendingCredentialReset ?: return@LaunchedEffect
        showUnlockMethodSheet = false
        isResetPreVerified = true
        changeCredentialTargetType = resetType
        viewModel.consumePendingCredentialReset()
    }
    var showGracePeriodSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showQuickTilePauseSheet by remember { mutableStateOf(false) }
    var showDiagnosticExportDialog by remember { mutableStateOf(false) }
    val diagnosticRecoveryState = rememberTextFieldState()
    var diagnosticExportError by remember { mutableStateOf<String?>(null) }
    var isExportingDiagnostic by remember { mutableStateOf(false) }

    val activeShields = remember(prefs) {
        listOf(
            prefs.isBiometricsEnabled,
            prefs.isRecentsMaskingEnabled,
            prefs.isNotificationShieldEnabled,
            prefs.isIntruderSelfieEnabled,
            prefs.isSettingsProtected,
            prefs.isPlayStoreProtected,
            prefs.isScheduleEnabled || prefs.isScramblePinEnabled || prefs.isHidePatternPathEnabled
        ).count { it }
    }
    val hasSecurityVulnerability = remember(prefs) {
        !prefs.isSettingsProtected || !prefs.isRecentsMaskingEnabled
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMediumEmphasized
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(painter = PixelGuardIcons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        val scrollState = rememberScrollState()
        val scrollIndicatorState = scrollState.scrollIndicatorState
        val coroutineScope = rememberCoroutineScope()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .let { base ->
                    if (scrollIndicatorState != null) {
                        base.nonInteractiveScrollbar(
                            state = scrollIndicatorState,
                            orientation = Orientation.Vertical
                        )
                    } else {
                        base
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Dynamic Hero Security Status Banner (Interactive shortcut on vulnerability)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (hasSecurityVulnerability) {
                            Modifier.clickable {
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(450)
                                }
                            }
                        } else Modifier
                    ),
                shape = MaterialTheme.shapes.largeIncreased,
                border = BorderStroke(
                    1.dp,
                    if (hasSecurityVulnerability) MaterialTheme.semanticColors.amber.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasSecurityVulnerability)
                        MaterialTheme.semanticColors.amberContainer.copy(alpha = 0.28f)
                    else
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(PixelExpressiveShapes.securityCrestShape())
                            .background(
                                if (hasSecurityVulnerability) MaterialTheme.semanticColors.amber else MaterialTheme.colorScheme.primary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = if (hasSecurityVulnerability) PixelGuardIcons.Filled.Warning else PixelGuardIcons.Filled.Shield,
                            contentDescription = null,
                            tint = if (hasSecurityVulnerability) MaterialTheme.semanticColors.onAmber else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (hasSecurityVulnerability) "Extra Protection Recommended" else "Your Apps are Protected",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = if (hasSecurityVulnerability)
                                "Turn on Phone Settings Protection and App Switcher Blurring to stay fully secure"
                            else
                                "$activeShields of 7 security features turned on • Fingerprint & Face Unlock active",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (hasSecurityVulnerability) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    viewModel.armRecommendedShields()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.semanticColors.amber,
                                    contentColor = MaterialTheme.semanticColors.onAmber
                                ),
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Turn On Recommended Protections",
                                    style = MaterialTheme.typography.labelMediumEmphasized
                                )
                            }
                        }
                    }
                }
            }

            // 2. Card 1: Sign-In & Passcode / Pattern
            SettingsCard {
                SettingsCategoryHeader(
                    title = stringResource(
                        if (prefs.lockType == LockType.PATTERN) R.string.settings_section_auth_pattern
                        else R.string.settings_section_auth
                    ),
                    iconRes = PixelGuardIcons.Drawables.Fingerprint
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_biometrics_title),
                    subtitle = stringResource(R.string.settings_biometrics_desc),
                    iconRes = PixelGuardIcons.Drawables.Fingerprint,
                    checked = prefs.isBiometricsEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isBiometricsEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsActionRow(
                    title = stringResource(R.string.settings_unlock_method_title),
                    subtitle = stringResource(
                        if (prefs.lockType == LockType.PATTERN) R.string.settings_unlock_method_pattern
                        else R.string.settings_unlock_method_pin
                    ),
                    iconRes = PixelGuardIcons.Drawables.EncryptedFilled,
                    onClick = { showUnlockMethodSheet = true }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsActionRow(
                    title = stringResource(
                        if (prefs.lockType == LockType.PATTERN) R.string.settings_change_pattern_title
                        else R.string.settings_change_pin_title
                    ),
                    subtitle = stringResource(
                        if (prefs.lockType == LockType.PATTERN) R.string.settings_change_pattern_desc
                        else R.string.settings_change_pin_desc
                    ),
                    iconRes = PixelGuardIcons.Drawables.KeyFilled,
                    onClick = {
                        isResetPreVerified = false
                        changeCredentialTargetType = prefs.lockType
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                if (prefs.lockType == LockType.PATTERN) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_hide_pattern_path_title),
                        subtitle = stringResource(R.string.settings_hide_pattern_path_desc),
                        iconRes = PixelGuardIcons.Drawables.VisibilityOffFilled,
                        checked = prefs.isHidePatternPathEnabled,
                        onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isHidePatternPathEnabled = enabled) } }
                    )
                } else {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_scramble_pin_title),
                        subtitle = stringResource(R.string.settings_scramble_pin_desc),
                        iconRes = PixelGuardIcons.Drawables.ShieldFilled,
                        checked = prefs.isScramblePinEnabled,
                        onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isScramblePinEnabled = enabled) } }
                    )
                }
            }

            // 3. Card 2: Privacy & Safety
            SettingsCard {
                SettingsCategoryHeader(
                    title = stringResource(R.string.settings_section_privacy),
                    iconRes = PixelGuardIcons.Drawables.ShieldFilled
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_recents_masking_title),
                    subtitle = stringResource(R.string.settings_recents_masking_desc),
                    iconRes = PixelGuardIcons.Drawables.VisibilityOffFilled,
                    checked = prefs.isRecentsMaskingEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isRecentsMaskingEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = "Hide Notification Previews",
                    subtitle = "Hides private message previews from locked apps in your notification bar",
                    iconRes = PixelGuardIcons.Drawables.NotificationsFilled,
                    checked = prefs.isNotificationShieldEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isNotificationShieldEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_intruder_selfie_title),
                    subtitle = stringResource(R.string.settings_intruder_selfie_desc),
                    iconRes = PixelGuardIcons.Drawables.PhotoCameraFilled,
                    checked = prefs.isIntruderSelfieEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                viewModel.updatePreference { it.copy(isIntruderSelfieEnabled = true) }
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        } else {
                            viewModel.updatePreference { it.copy(isIntruderSelfieEnabled = false) }
                        }
                    }
                )

                if (prefs.isIntruderSelfieEnabled) {
                    val intruders by viewModel.intruderRecords.collectAsState()
                    SettingsActionRow(
                        title = "View Intruder Photos",
                        subtitle = if (intruders.isEmpty()) "No unauthorized attempts recorded" else "${intruders.size} unauthorized attempt(s) recorded",
                        iconRes = PixelGuardIcons.Drawables.PhotoCameraFilled,
                        badgeText = if (intruders.isNotEmpty()) "${intruders.size}" else null,
                        onClick = onNavigateToIntruders
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_protect_settings_title),
                    subtitle = stringResource(R.string.settings_protect_settings_desc),
                    iconRes = PixelGuardIcons.Drawables.SecurityFilled,
                    checked = prefs.isSettingsProtected,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isSettingsProtected = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_protect_playstore_title),
                    subtitle = stringResource(R.string.settings_protect_playstore_desc),
                    iconRes = PixelGuardIcons.Drawables.ShieldFilled,
                    checked = prefs.isPlayStoreProtected,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isPlayStoreProtected = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_decoy_crash_title),
                    subtitle = stringResource(R.string.settings_decoy_crash_desc),
                    iconRes = PixelGuardIcons.Drawables.VisibilityOffFilled,
                    checked = prefs.isDecoyCrashEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isDecoyCrashEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsActionRow(
                    title = stringResource(R.string.settings_diagnostic_export_title),
                    subtitle = stringResource(R.string.settings_diagnostic_export_desc),
                    iconRes = PixelGuardIcons.Drawables.DescriptionFilled,
                    onClick = { showDiagnosticExportDialog = true }
                )
            }

            // 4. Card 3: Look & Feel
            SettingsCard {
                SettingsCategoryHeader(
                    title = stringResource(R.string.settings_section_display),
                    iconRes = PixelGuardIcons.Drawables.PaletteFilled
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_dynamic_theme_title),
                    subtitle = stringResource(R.string.settings_dynamic_theme_desc),
                    iconRes = PixelGuardIcons.Drawables.PaletteFilled,
                    checked = prefs.isDynamicAppThemingEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isDynamicAppThemingEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_haptics_title),
                    subtitle = stringResource(R.string.settings_haptics_desc),
                    iconRes = PixelGuardIcons.Drawables.Vibration,
                    checked = prefs.isHapticsEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isHapticsEnabled = enabled) } }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_animations_title),
                    subtitle = stringResource(R.string.settings_animations_desc),
                    iconRes = PixelGuardIcons.Drawables.MotionPhotosOn,
                    checked = prefs.isAnimationsEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isAnimationsEnabled = enabled) } }
                )
            }

            // 5. Card 4: Schedules & Timers
            SettingsCard {
                SettingsCategoryHeader(
                    title = stringResource(R.string.settings_section_automation),
                    iconRes = PixelGuardIcons.Drawables.TimerFilled
                )

                val graceLabel = when (prefs.gracePeriodSeconds) {
                    com.pixelguard.applock.domain.usecase.SessionManager.GRACE_UNTIL_SCREEN_OFF -> "When screen turns off"
                    0 -> "Immediately (15s buffer when switching apps)"
                    30 -> "After 30 seconds"
                    60 -> "After 1 minute"
                    300 -> "After 5 minutes"
                    900 -> "After 15 minutes"
                    else -> "After ${prefs.gracePeriodSeconds} seconds"
                }

                SettingsActionRow(
                    title = "When to Lock Apps",
                    subtitle = graceLabel,
                    iconRes = PixelGuardIcons.Drawables.TimerFilled,
                    onClick = { showGracePeriodSheet = true }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = stringResource(R.string.settings_night_lockdown_title),
                    subtitle = stringResource(R.string.settings_night_lockdown_desc),
                    iconRes = PixelGuardIcons.Drawables.BedtimeFilled,
                    checked = prefs.isScheduleEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isScheduleEnabled = enabled) } }
                )

                if (prefs.isScheduleEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showScheduleSheet = true }
                            .padding(start = 52.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active hours: ${formatHour(prefs.scheduleStartHour)} – ${formatHour(prefs.scheduleEndHour)} (Tap to change)",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 52.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (prefs.lockType == LockType.PATTERN) R.string.settings_night_pattern_only_title
                                    else R.string.settings_night_pin_only_title
                                ),
                                style = MaterialTheme.typography.bodyMediumEmphasized
                            )
                            Text(
                                text = stringResource(
                                    if (prefs.lockType == LockType.PATTERN) R.string.settings_night_pattern_only_desc
                                    else R.string.settings_night_pin_only_desc
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.isNightLockdownPinOnly,
                            onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isNightLockdownPinOnly = enabled) } },
                            thumbContent = if (prefs.isNightLockdownPinOnly) {
                                {
                                    Icon(
                                        painter = PixelGuardIcons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(SwitchDefaults.IconSize)
                                    )
                                }
                            } else null
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = "Pause Protection Button",
                    subtitle = "Add a quick button in your swipe-down settings to pause app lock temporarily",
                    iconRes = PixelGuardIcons.Drawables.DashboardFilled,
                    checked = prefs.isQuickTileEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isQuickTileEnabled = enabled) } }
                )

                if (prefs.isQuickTileEnabled) {
                    val durationLabel = when (prefs.quickTilePauseMinutes) {
                        -1 -> "Until I turn it back on"
                        5 -> "5 minutes"
                        15 -> "15 minutes (Default)"
                        30 -> "30 minutes"
                        60 -> "1 hour"
                        else -> "${prefs.quickTilePauseMinutes} minutes"
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { showQuickTilePauseSheet = true }
                            .padding(start = 52.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pause Duration: $durationLabel (Tap to change)",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                SettingsSwitchRow(
                    title = "Custom App Lock Timers",
                    subtitle = "Show individual lock timer badges for each app on the main screen",
                    iconRes = PixelGuardIcons.Drawables.HourglassTopFilled,
                    checked = prefs.isPerAppGraceEnabled,
                    onCheckedChange = { enabled -> viewModel.updatePreference { it.copy(isPerAppGraceEnabled = enabled) } }
                )

                if (prefs.isPerAppGraceEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updatePreference { it.copy(appGracePeriodsJson = "{}") }
                            }
                            .padding(start = 52.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_reset_grace_title),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 6. Card 5: Help & Privacy (Collapsible FAQ)
            SecurityPrivacyFaqCard()
        }
    }

    // Material 3 Modal Bottom Sheet: Unlock Method Selector & Credential Change/Switch
    if (showUnlockMethodSheet || changeCredentialTargetType != null) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = {
                showUnlockMethodSheet = false
                changeCredentialTargetType = null
                isResetPreVerified = false
            },
            sheetState = sheetState,
            shape = MaterialTheme.shapes.extraLarge,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val activeTargetType = changeCredentialTargetType
            if (activeTargetType != null) {
                ChangeCredentialSheetContent(
                    currentLockType = prefs.lockType,
                    targetLockType = activeTargetType,
                    isHapticsEnabled = prefs.isHapticsEnabled,
                    isAnimationsEnabled = prefs.isAnimationsEnabled,
                    allowBiometricVerification = canUseBiometricsNow && onPromptBiometricForReset != null,
                    allowSwitchLockType = isResetPreVerified,
                    onVerifyWithBiometric = onPromptBiometricForReset,
                    onDismiss = {
                        showUnlockMethodSheet = false
                        changeCredentialTargetType = null
                        isResetPreVerified = false
                    },
                    onSaveCredentialWithType = { chosenType, newSecret ->
                        viewModel.setMasterCredential(
                            lockType = chosenType,
                            secret = newSecret,
                            onError = { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            },
                            onComplete = {
                                val updatedMsg = if (chosenType == LockType.PATTERN) {
                                    "Pattern saved"
                                } else {
                                    "Passcode saved"
                                }
                                showUnlockMethodSheet = false
                                changeCredentialTargetType = null
                                isResetPreVerified = false
                                Toast.makeText(context, updatedMsg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onVerifyCurrentCredential = if (isResetPreVerified) {
                        null
                    } else {
                        { secret -> viewModel.verifyMasterPinForChange(secret) }
                    }
                )
            } else {
                UnlockMethodSheetContent(
                    currentLockType = prefs.lockType,
                    onSelectMethod = { chosenType ->
                        if (chosenType != prefs.lockType) {
                            showUnlockMethodSheet = false
                            isResetPreVerified = false
                            changeCredentialTargetType = chosenType
                        } else {
                            showUnlockMethodSheet = false
                        }
                    }
                )
            }
        }
    }

    // Material 3 Modal Bottom Sheet: Default Lock Frequency
    if (showGracePeriodSheet) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { showGracePeriodSheet = false },
            sheetState = sheetState,
            shape = MaterialTheme.shapes.extraLarge,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            GlobalGracePeriodSheetContent(
                currentGracePeriodSeconds = prefs.gracePeriodSeconds,
                onSelectGracePeriod = { seconds ->
                    viewModel.updatePreference { it.copy(gracePeriodSeconds = seconds) }
                    showGracePeriodSheet = false
                }
            )
        }
    }

    // Material 3 Modal Bottom Sheet: Night Lockdown Schedule
    if (showScheduleSheet) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { showScheduleSheet = false },
            sheetState = sheetState,
            shape = MaterialTheme.shapes.extraLarge,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ScheduleSheetContent(
                initialStartHour = prefs.scheduleStartHour,
                initialEndHour = prefs.scheduleEndHour,
                onDismiss = { showScheduleSheet = false },
                onSaveSchedule = { start, end ->
                    viewModel.updatePreference {
                        it.copy(
                            scheduleStartHour = start,
                            scheduleEndHour = end
                        )
                    }
                    showScheduleSheet = false
                }
            )
        }
    }

    // Material 3 Modal Bottom Sheet: Quick Settings Tile Pause Duration
    if (showQuickTilePauseSheet) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        )
        ModalBottomSheet(
            onDismissRequest = { showQuickTilePauseSheet = false },
            sheetState = sheetState,
            shape = MaterialTheme.shapes.extraLarge,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuickTilePauseSheetContent(
                currentPauseMinutes = prefs.quickTilePauseMinutes,
                onSelectDuration = { mins ->
                    viewModel.updatePreference { it.copy(quickTilePauseMinutes = mins) }
                    showQuickTilePauseSheet = false
                }
            )
        }
    }

    if (showDiagnosticExportDialog) {
        val diagnosticRecoveryInput = diagnosticRecoveryState.text.toString()
        val lastDiagKey = remember { mutableStateOf("") }
        androidx.compose.runtime.LaunchedEffect(diagnosticRecoveryInput) {
            if (lastDiagKey.value != diagnosticRecoveryInput) {
                lastDiagKey.value = diagnosticRecoveryInput
                diagnosticExportError = null
            }
        }
        AlertDialog(
            onDismissRequest = {
                showDiagnosticExportDialog = false
                diagnosticRecoveryState.clearText()
                diagnosticExportError = null
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_diagnostic_export_title),
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            },
            text = {
                Column {
                    Text(
                        text = "Create an export passphrase (at least 6 characters) to encrypt the diagnostic audit archive with AES-256-GCM.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedSecureTextField(
                        state = diagnosticRecoveryState,
                        label = { Text("Export Passphrase") },
                        placeholder = { Text("At least 6 characters") },
                        textObfuscationMode = TextObfuscationMode.Hidden,
                        shape = MaterialTheme.shapes.medium,
                        isError = diagnosticExportError != null,
                        supportingText = {
                            if (diagnosticExportError != null) {
                                Text(
                                    text = diagnosticExportError ?: "",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedPassphrase = diagnosticRecoveryInput.trim()
                        if (trimmedPassphrase.length < com.pixelguard.applock.data.local.DiagnosticExporter.MIN_EXPORT_PASSPHRASE_LENGTH) {
                            diagnosticExportError = "Enter an export passphrase of at least 6 characters"
                            return@Button
                        }
                        isExportingDiagnostic = true
                        viewModel.exportDiagnostics(
                            passphrase = trimmedPassphrase,
                            onError = { errMsg ->
                                isExportingDiagnostic = false
                                diagnosticExportError = errMsg
                            }
                        ) { exportFile ->
                            isExportingDiagnostic = false
                            showDiagnosticExportDialog = false
                            diagnosticRecoveryState.clearText()
                            try {
                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    exportFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Diagnostic Audit Archive"))
                            } catch (_: Exception) {}
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !isExportingDiagnostic && diagnosticRecoveryInput.isNotBlank()
                ) {
                    Text("Export & Share")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiagnosticExportDialog = false
                        diagnosticRecoveryState.clearText()
                        diagnosticExportError = null
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UnlockMethodSheetContent(
    currentLockType: LockType,
    onSelectMethod: (LockType) -> Unit
) {
    val options = listOf(
        LockType.PIN to Pair(
            stringResource(R.string.settings_unlock_method_pin),
            "Enter a 6-digit backup passcode when biometrics are unavailable"
        ),
        LockType.PATTERN to Pair(
            stringResource(R.string.settings_unlock_method_pattern),
            "Draw a 3×3 unlock pattern connecting at least 4 dots"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Encrypted,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.settings_unlock_method_title),
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Text(
                    text = "Switching requires verifying your current lock",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            options.forEachIndexed { idx, (type, details) ->
                val (title, description) = details
                val selected = currentLockType == type
                SegmentedListItem(
                    selected = selected,
                    onClick = { onSelectMethod(type) },
                    shapes = ListItemDefaults.shapes(),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    leadingContent = {
                        RadioButton(selected = selected, onClick = null)
                    },
                    supportingContent = {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleSmallEmphasized)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChangePinSheetContent(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
    onVerifyCurrentPin: (suspend (String) -> Boolean)? = null,
    isWeakPin: (String) -> Boolean = { com.pixelguard.applock.data.local.CryptoManager.isWeakPin(it) }
) {
    ChangeCredentialSheetContent(
        currentLockType = LockType.PIN,
        targetLockType = LockType.PIN,
        isHapticsEnabled = true,
        isAnimationsEnabled = true,
        onDismiss = onDismiss,
        onSaveCredential = onSavePin,
        onVerifyCurrentCredential = onVerifyCurrentPin,
        isWeakPin = isWeakPin
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChangeCredentialSheetContent(
    currentLockType: LockType,
    targetLockType: LockType,
    isHapticsEnabled: Boolean = true,
    isAnimationsEnabled: Boolean = true,
    allowBiometricVerification: Boolean = false,
    allowSwitchLockType: Boolean = false,
    onVerifyWithBiometric: ((onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSaveCredential: (String) -> Unit = {},
    onSaveCredentialWithType: (LockType, String) -> Unit = { _, secret -> onSaveCredential(secret) },
    onVerifyCurrentCredential: (suspend (String) -> Boolean)? = null,
    isWeakPin: (String) -> Boolean = { com.pixelguard.applock.data.local.CryptoManager.isWeakPin(it) }
) {
    var activeTargetType by remember(targetLockType) { mutableStateOf(targetLockType) }
    val currentPinState = rememberTextFieldState()
    val newPinState = rememberTextFieldState()
    val confirmPinState = rememberTextFieldState()
    val currentPin = currentPinState.text.toString()
    val newPin = newPinState.text.toString()
    val confirmPin = confirmPinState.text.toString()
    var isCurrentVerified by remember { mutableStateOf(onVerifyCurrentCredential == null) }
    var isVerifyingCurrent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var verifyPatternResetKey by remember { mutableStateOf(0) }
    var isVerifyPatternError by remember { mutableStateOf(false) }

    var firstPattern by remember { mutableStateOf<String?>(null) }
    var confirmedPattern by remember { mutableStateOf<String?>(null) }
    var newPatternResetKey by remember { mutableStateOf(0) }
    var isNewPatternError by remember { mutableStateOf(false) }

    val digitsOnlySixPin = remember {
        InputTransformation {
            if (length > 6 || (0 until length).any { !charAt(it).isDigit() }) {
                revertAllChanges()
            }
        }
    }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val pinStepProgress by animateFloatAsState(
        targetValue = if (!isCurrentVerified) 0.5f else 1.0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "change_pin_step"
    )

    fun submitCurrentPin() {
        if (currentPin.length != 6) {
            error = "Current passcode must be 6 digits"
            return
        }
        focusManager.clearFocus()
        scope.launch {
            val isValid = onVerifyCurrentCredential?.invoke(currentPin) ?: true
            if (isValid) {
                isCurrentVerified = true
                error = null
            } else {
                val remainingLockout = com.pixelguard.applock.domain.usecase.SessionManager.getRemainingLockoutSeconds(context.packageName)
                error = if (remainingLockout > 0) {
                    "Too many failed attempts. Locked out for ${remainingLockout}s"
                } else {
                    "Current passcode is incorrect"
                }
            }
        }
    }

    fun submitNewPin() {
        focusManager.clearFocus()
        if (newPin.length != 6) {
            error = "Passcode must be exactly 6 digits"
        } else if (isWeakPin(newPin)) {
            error = "PIN is too weak or sequential (e.g. 123456, 000000). Choose a stronger PIN."
        } else if (newPin != confirmPin) {
            error = "Passcodes do not match"
        } else {
            onSaveCredentialWithType(activeTargetType, newPin)
        }
    }

    val sheetTitle = when {
        currentLockType != activeTargetType -> {
            if (activeTargetType == LockType.PATTERN) "Switch to Pattern" else "Switch to Passcode"
        }
        activeTargetType == LockType.PATTERN -> stringResource(R.string.settings_change_pattern_title)
        else -> stringResource(R.string.settings_change_pin_title)
    }

    val sheetSubtitle = if (!isCurrentVerified) {
        if (currentLockType == LockType.PATTERN) "Draw your current pattern to continue"
        else "Enter current passcode to continue"
    } else {
        if (activeTargetType == LockType.PATTERN) "Draw and confirm a new 3×3 pattern"
        else "Enter a new 6-digit passcode"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LinearWavyProgressIndicator(
            progress = { pinStepProgress },
            modifier = Modifier.fillMaxWidth(),
            amplitude = WavyProgressIndicatorDefaults.indicatorAmplitude
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = sheetTitle, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    text = sheetSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!isCurrentVerified) {
            if (currentLockType == LockType.PIN) {
                OutlinedSecureTextField(
                    state = currentPinState,
                    label = { Text("Current 6-Digit Passcode") },
                    inputTransformation = digitsOnlySixPin,
                    textObfuscationMode = TextObfuscationMode.Hidden,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        if (currentPin.length == 6) submitCurrentPin()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PatternLockGrid(
                        maxSize = 236.dp,
                        enabled = !isVerifyingCurrent && !isVerifyPatternError,
                        isHapticsEnabled = isHapticsEnabled,
                        isAnimationsEnabled = isAnimationsEnabled,
                        isError = isVerifyPatternError,
                        resetKey = verifyPatternResetKey,
                        gridTestTag = "settings_verify_pattern_grid",
                        onPatternStarted = {
                            error = null
                            isVerifyPatternError = false
                        },
                        onPatternTooShort = {
                            error = "Connect at least 4 dots"
                            isVerifyPatternError = false
                        },
                        onPatternCompleted = { drawn ->
                            isVerifyingCurrent = true
                            scope.launch {
                                val isValid = onVerifyCurrentCredential?.invoke(drawn) ?: true
                                isVerifyingCurrent = false
                                if (isValid) {
                                    isCurrentVerified = true
                                    error = null
                                } else {
                                    val remainingLockout = com.pixelguard.applock.domain.usecase.SessionManager.getRemainingLockoutSeconds(
                                        context.packageName
                                    )
                                    error = if (remainingLockout > 0) {
                                        "Too many failed attempts. Locked out for ${remainingLockout}s"
                                    } else {
                                        "Current pattern is incorrect"
                                    }
                                    isVerifyPatternError = true
                                    kotlinx.coroutines.delay(400L)
                                    isVerifyPatternError = false
                                    verifyPatternResetKey++
                                }
                            }
                        }
                    )
                }
            }
            if (allowBiometricVerification && onVerifyWithBiometric != null) {
                FilledTonalButton(
                    onClick = {
                        error = null
                        onVerifyWithBiometric(
                            {
                                isCurrentVerified = true
                                error = null
                            },
                            { errMsg ->
                                error = errMsg
                            }
                        )
                    },
                    enabled = !isVerifyingCurrent,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = PixelGuardIcons.Outlined.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_verify_biometric_cta))
                }
            }
        } else {
            if (activeTargetType == LockType.PIN) {
                OutlinedSecureTextField(
                    state = newPinState,
                    label = { Text("New 6-Digit Passcode") },
                    inputTransformation = digitsOnlySixPin,
                    textObfuscationMode = TextObfuscationMode.Hidden,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Next
                    ),
                    onKeyboardAction = { focusManager.moveFocus(FocusDirection.Down) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedSecureTextField(
                    state = confirmPinState,
                    label = { Text("Confirm Passcode") },
                    inputTransformation = digitsOnlySixPin,
                    textObfuscationMode = TextObfuscationMode.Hidden,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = {
                        if (newPin.length == 6 && confirmPin.length == 6) submitNewPin()
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val patternDrawMsg = stringResource(R.string.onboarding_pattern_draw)
                val patternConfirmMsg = stringResource(R.string.onboarding_pattern_confirm)
                val patternMatchedMsg = stringResource(R.string.onboarding_pattern_matched)
                val patternMismatchMsg = stringResource(R.string.onboarding_pattern_mismatch)
                val patternTooShortMsg = stringResource(R.string.onboarding_pattern_too_short)

                val prompt = when {
                    confirmedPattern != null -> patternMatchedMsg
                    firstPattern != null -> patternConfirmMsg
                    else -> patternDrawMsg
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        color = if (confirmedPattern != null) {
                            MaterialTheme.semanticColors.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PatternLockGrid(
                        maxSize = 236.dp,
                        enabled = confirmedPattern == null && !isNewPatternError,
                        isHapticsEnabled = isHapticsEnabled,
                        isAnimationsEnabled = isAnimationsEnabled,
                        isError = isNewPatternError,
                        isSuccess = confirmedPattern != null,
                        resetKey = newPatternResetKey,
                        gridTestTag = "settings_new_pattern_grid",
                        onPatternStarted = {
                            error = null
                            isNewPatternError = false
                        },
                        onPatternTooShort = {
                            error = patternTooShortMsg
                            isNewPatternError = false
                        },
                        onPatternCompleted = { drawn ->
                            if (firstPattern == null) {
                                firstPattern = drawn
                                error = null
                                newPatternResetKey++
                            } else if (drawn == firstPattern) {
                                confirmedPattern = drawn
                                error = null
                                isNewPatternError = false
                            } else {
                                error = patternMismatchMsg
                                isNewPatternError = true
                                scope.launch {
                                    kotlinx.coroutines.delay(400L)
                                    isNewPatternError = false
                                    newPatternResetKey++
                                }
                            }
                        }
                    )
                    if (firstPattern != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                firstPattern = null
                                confirmedPattern = null
                                error = null
                                isNewPatternError = false
                                newPatternResetKey++
                            },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(stringResource(R.string.onboarding_btn_redraw_pattern))
                        }
                    }
                }
            }
            if (allowSwitchLockType) {
                TextButton(
                    onClick = {
                        activeTargetType = if (activeTargetType == LockType.PIN) {
                            LockType.PATTERN
                        } else {
                            LockType.PIN
                        }
                        newPinState.clearText()
                        confirmPinState.clearText()
                        firstPattern = null
                        confirmedPattern = null
                        error = null
                        isNewPatternError = false
                        newPatternResetKey++
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = stringResource(
                            if (activeTargetType == LockType.PATTERN) {
                                R.string.settings_switch_to_passcode_instead
                            } else {
                                R.string.settings_switch_to_pattern_instead
                            }
                        )
                    )
                }
            }
        }

        error?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
            if (!isCurrentVerified && currentLockType == LockType.PIN) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { submitCurrentPin() },
                    shapes = ButtonDefaults.shapes(),
                    enabled = currentPin.length == 6
                ) {
                    Text("Verify & Continue")
                }
            } else if (isCurrentVerified && activeTargetType == LockType.PIN) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { submitNewPin() },
                    shapes = ButtonDefaults.shapes(),
                    enabled = newPin.length == 6 && confirmPin.length == 6
                ) {
                    Text("Save Passcode")
                }
            } else if (isCurrentVerified && activeTargetType == LockType.PATTERN) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val finalPattern = confirmedPattern ?: return@Button
                        onSaveCredentialWithType(activeTargetType, finalPattern)
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = confirmedPattern != null
                ) {
                    Text("Save Pattern")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GlobalGracePeriodSheetContent(
    currentGracePeriodSeconds: Int,
    onSelectGracePeriod: (Int) -> Unit
) {
    val options = listOf(
        0 to Pair("Immediately", "Locks after you leave, with a 15-second buffer to copy codes or switch apps"),
        com.pixelguard.applock.domain.usecase.SessionManager.GRACE_UNTIL_SCREEN_OFF to Pair("When screen turns off", "Stays unlocked while using your phone; locks the moment the screen turns off"),
        30 to Pair("After 30 seconds", "Locks 30 seconds after leaving the app"),
        60 to Pair("After 1 minute", "Locks 1 minute after leaving the app"),
        300 to Pair("After 5 minutes", "Locks 5 minutes after leaving the app"),
        900 to Pair("After 15 minutes", "Locks 15 minutes after leaving the app")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = "When to Lock Apps", style = MaterialTheme.typography.titleMediumEmphasized)
                Text(text = "Choose how quickly apps lock after you leave them", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            options.forEachIndexed { idx, (seconds, details) ->
                val (title, description) = details
                val selected = currentGracePeriodSeconds == seconds
                SegmentedListItem(
                    selected = selected,
                    onClick = { onSelectGracePeriod(seconds) },
                    shapes = ListItemDefaults.segmentedShapes(idx, options.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    leadingContent = {
                        RadioButton(selected = selected, onClick = null)
                    },
                    supportingContent = {
                        Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleSmallEmphasized)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScheduleSheetContent(
    initialStartHour: Int,
    initialEndHour: Int,
    onDismiss: () -> Unit,
    onSaveSchedule: (startHour: Int, endHour: Int) -> Unit
) {
    var startHour by remember { mutableStateOf(initialStartHour) }
    var endHour by remember { mutableStateOf(initialEndHour) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val startHourOptions = listOf(21 to "9:00 PM", 22 to "10:00 PM", 23 to "11:00 PM", 0 to "12:00 AM")
    val endHourOptions = listOf(5 to "5:00 AM", 6 to "6:00 AM", 7 to "7:00 AM", 8 to "8:00 AM")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = "Night Schedule", style = MaterialTheme.typography.titleMediumEmphasized)
                Text(text = "Locks apps immediately with no delay while you sleep", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 24-Hour Circular Day/Night Arc Visualizer
        val durationHours = remember(startHour, endHour) {
            if (endHour >= startHour) endHour - startHour
            else (24 - startHour) + endHour
        }
        val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        val nightTint = MaterialTheme.colorScheme.tertiary
        val sweepAngleTarget = (durationHours / 24f) * 360f
        val animatedSweep by animateFloatAsState(
            targetValue = sweepAngleTarget,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "schedule_sweep"
        )
        val startAngle = -90f + (startHour / 24f) * 360f

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.largeIncreased,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(72.dp)) {
                        val stroke = 7.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = nightTint,
                            startAngle = startAngle,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        painter = PixelGuardIcons.Filled.Bedtime,
                        contentDescription = null,
                        tint = nightTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$durationHours Hours Active",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatHour(startHour)} → ${formatHour(endHour)}",
                        style = MaterialTheme.typography.bodySmallEmphasized,
                        color = nightTint
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Locks apps immediately every night",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Starts At:", style = MaterialTheme.typography.labelLargeEmphasized)
            TextButton(
                onClick = { pickingStartTime = true },
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(painter = PixelGuardIcons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Custom (${formatHour(startHour)})", style = MaterialTheme.typography.labelMedium)
            }
        }
        HourPresetButtonGroup(
            options = startHourOptions,
            selectedHour = startHour,
            onSelectHour = { startHour = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Ends At:", style = MaterialTheme.typography.labelLargeEmphasized)
            TextButton(
                onClick = { pickingEndTime = true },
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Icon(painter = PixelGuardIcons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Custom (${formatHour(endHour)})", style = MaterialTheme.typography.labelMedium)
            }
        }
        HourPresetButtonGroup(
            options = endHourOptions,
            selectedHour = endHour,
            onSelectHour = { endHour = it }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onSaveSchedule(startHour, endHour) },
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save Schedule")
            }
        }
    }

    if (pickingStartTime) {
        val state = rememberTimePickerState(initialHour = startHour, initialMinute = 0, is24Hour = false)
        TimePickerDialog(
            onDismissRequest = { pickingStartTime = false },
            title = { Text("Select start hour") },
            confirmButton = {
                TextButton(
                    onClick = {
                        startHour = state.hour
                        pickingStartTime = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pickingStartTime = false },
                    shapes = ButtonDefaults.shapes()
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = state)
        }
    }

    if (pickingEndTime) {
        val state = rememberTimePickerState(initialHour = endHour, initialMinute = 0, is24Hour = false)
        TimePickerDialog(
            onDismissRequest = { pickingEndTime = false },
            title = { Text("Select end hour") },
            confirmButton = {
                TextButton(
                    onClick = {
                        endHour = state.hour
                        pickingEndTime = false
                    },
                    shapes = ButtonDefaults.shapes()
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = { pickingEndTime = false },
                    shapes = ButtonDefaults.shapes()
                ) { Text("Cancel") }
            }
        ) {
            TimePicker(state = state)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HourPresetButtonGroup(
    options: List<Pair<Int, String>>,
    selectedHour: Int,
    onSelectHour: (Int) -> Unit
) {
    ButtonGroup(
        modifier = Modifier.fillMaxWidth(),
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { idx, (h, label) ->
            customItem(
                buttonGroupContent = {
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = selectedHour == h,
                        onCheckedChange = { onSelectHour(h) },
                        shapes = shapes,
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                menuContent = { state ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(label) },
                        shape = when (idx) {
                            0 -> MenuDefaults.leadingItemShape
                            options.lastIndex -> MenuDefaults.trailingItemShape
                            else -> MenuDefaults.middleItemShape
                        },
                        onClick = {
                            state.dismiss()
                            onSelectHour(h)
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickTilePauseSheetContent(
    currentPauseMinutes: Int,
    onSelectDuration: (Int) -> Unit
) {
    val pauseOptions = listOf(
        5 to Pair("5 minutes", "Quick temporary break"),
        15 to Pair("15 minutes (Default)", "Standard break"),
        30 to Pair("30 minutes", "Long break"),
        60 to Pair("1 hour", "Extended break"),
        -1 to Pair("Until I turn it back on", "Protection stays paused until you tap the button again")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Dashboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = "Pause Protection Timer",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Text(
                    text = "Choose how long apps stay unlocked when paused",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            pauseOptions.forEachIndexed { idx, (mins, details) ->
                val (title, description) = details
                val selected = currentPauseMinutes == mins
                SegmentedListItem(
                    selected = selected,
                    onClick = { onSelectDuration(mins) },
                    shapes = ListItemDefaults.segmentedShapes(idx, pauseOptions.size),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    leadingContent = {
                        RadioButton(selected = selected, onClick = null)
                    },
                    supportingContent = {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLargeEmphasized
                    )
                }
            }
        }
    }
}

private fun formatHour(hour: Int): String {
    val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
    val amPm = if (hour < 12) "AM" else "PM"
    return "$h:00 $amPm"
}

@Composable
fun SecurityPrivacyFaqCard() {
    // Accordion state: index of currently expanded item, -1 means all collapsed
    var expandedIndex by remember { mutableStateOf(-1) }

    data class FaqItem(val question: String, val answer: String)

    val faqItems = remember {
        listOf(
            FaqItem(
                question = "Why does Android show a \"Review app with full device access\" alert?",
                answer = "Android regularly shows this reminder for any app that detects app launches, including password managers and app lockers. Pixel Guard is completely safe, and you can safely swipe this reminder away."
            ),
            FaqItem(
                question = "Does Pixel Guard read my screen or private messages?",
                answer = "No, never. Pixel Guard only detects when a protected app opens so it can show your lock screen. It cannot see what is on your screen, read your messages, or see passwords you type."
            ),
            FaqItem(
                question = "Why does Pixel Guard need the App Detection permission?",
                answer = "This allows Pixel Guard to lock your apps the very instant they open, without battery drain or delays."
            ),
            FaqItem(
                question = "Does any of my data leave my phone?",
                answer = "No. Pixel Guard has no internet connection, no ads, and no tracking. Your passcode, locked apps, intruder photos, and settings never leave your phone."
            )
        )
    }

    SettingsCard {
        SettingsCategoryHeader(
            title = "Help & Privacy",
            iconRes = PixelGuardIcons.Drawables.InfoFilled,
            badgeText = "FAQ"
        )

        Text(
            text = "Common questions about permissions and how your privacy is protected",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        faqItems.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
            }
            FaqAccordionItem(
                question = item.question,
                answer = item.answer,
                isExpanded = expandedIndex == index,
                onToggle = {
                    expandedIndex = if (expandedIndex == index) -1 else index
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FaqAccordionItem(
    question: String,
    answer: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "faq_chevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = question,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = PixelGuardIcons.Outlined.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
            ),
            exit = shrinkVertically(
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
            )
        ) {
            Text(
                text = answer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, end = 30.dp),
                lineHeight = 18.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsCategoryHeader(
    title: String,
    @DrawableRes iconRes: Int,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(PixelExpressiveShapes.securityCrestShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(PixelExpressiveShapes.securityCrestShape())
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = if (checked) {
                {
                    Icon(
                        painter = PixelGuardIcons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            } else null
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsActionRow(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(PixelExpressiveShapes.securityCrestShape())
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
