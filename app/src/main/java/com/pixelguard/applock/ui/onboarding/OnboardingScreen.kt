package com.pixelguard.applock.ui.onboarding

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.animateFloatAsState
import androidx.annotation.DrawableRes
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import com.pixelguard.applock.ui.theme.PixelGuardIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.pixelguard.applock.R
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.pixelguard.applock.data.local.CryptoManager
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.ui.common.PatternLockGrid
import com.pixelguard.applock.ui.main.MainViewModel
import com.pixelguard.applock.ui.theme.semanticColors

private const val MASTER_PIN_LENGTH = 6

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Recheck permissions whenever user returns from Settings screens
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.checkPermissions(context)
        openNotificationListenerSettings(context)
    }

    var generatedRecoveryCode by remember { mutableStateOf<String?>(null) }

    // Auto-scroll down to ensure Step 2 PIN fields remain fully visible above the keyboard
    LaunchedEffect(isKeyboardOpen) {
        if (isKeyboardOpen) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Scaffold { padding ->
        val scrollIndicatorState = scrollState.scrollIndicatorState
        val isPinConfigured by viewModel.hasPinSet.collectAsState()
        val stepsCompleted = listOf(
            permissionStatus.hasUsagePermission,
            permissionStatus.hasOverlayPermission,
            isPinConfigured == true
        ).count { it }
        val stepProgress by animateFloatAsState(
            targetValue = (stepsCompleted / 3f).coerceAtLeast(0.15f),
            animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
            label = "onboarding_step_progress"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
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
                .padding(horizontal = 20.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            LinearWavyProgressIndicator(
                progress = { stepProgress },
                modifier = Modifier.fillMaxWidth(),
                amplitude = WavyProgressIndicatorDefaults.indicatorAmplitude
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(PixelExpressiveShapes.securityCrestShape())
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = PixelGuardIcons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Welcome to Pixel Guard",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Pixel Guard needs a couple of permissions to detect when your locked apps open and keep your private data safe.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Android 17 Restricted Settings Warning Card (only shown while permissions are not yet granted)
            if (!permissionStatus.isAllGranted) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.largeIncreased,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(PixelExpressiveShapes.securityCrestShape())
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Important: Restricted Settings",
                                style = MaterialTheme.typography.titleSmallEmphasized
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.onboarding_restricted_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { openAppInfo(context) },
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(text = stringResource(R.string.onboarding_btn_open_app_info), style = MaterialTheme.typography.labelMediumEmphasized)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            var isNotificationSkipped by remember { mutableStateOf(false) }

            // 1. App Detection (Usage Access - Safe for Banking & UPI)
            PermissionCard(
                title = stringResource(R.string.onboarding_perm_accessibility_title),
                description = stringResource(R.string.onboarding_perm_accessibility_desc),
                isRequired = true,
                isGranted = permissionStatus.hasUsagePermission,
                iconRes = PixelGuardIcons.Drawables.SecurityFilled,
                onGrant = { openUsageAccessSettings(context) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Display Over Other Apps (Required for instant lock display)
            PermissionCard(
                title = stringResource(R.string.onboarding_perm_overlay_title),
                description = stringResource(R.string.onboarding_perm_overlay_desc),
                isRequired = true,
                isGranted = permissionStatus.hasOverlayPermission,
                iconRes = PixelGuardIcons.Drawables.LayersFilled,
                onGrant = { openOverlaySettings(context) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Notification Privacy Shield (Optional)
            PermissionCard(
                title = stringResource(R.string.onboarding_perm_notification_title),
                description = stringResource(R.string.onboarding_perm_notification_desc),
                isRequired = false,
                isGranted = permissionStatus.hasNotificationPermission,
                isSkipped = isNotificationSkipped,
                iconRes = PixelGuardIcons.Drawables.NotificationsActiveFilled,
                onGrant = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        openNotificationListenerSettings(context)
                    }
                },
                onSkip = { isNotificationSkipped = true }
            )

            val newPinState = rememberTextFieldState()
            val confirmPinState = rememberTextFieldState()
            val newPin = newPinState.text.toString()
            val confirmPin = confirmPinState.text.toString()
            var selectedLockType by remember { mutableStateOf(LockType.PIN) }
            var pinError by remember { mutableStateOf<String?>(null) }
            var firstPattern by remember { mutableStateOf<String?>(null) }
            var confirmedPattern by remember { mutableStateOf<String?>(null) }
            var patternError by remember { mutableStateOf<String?>(null) }
            var isPatternErrorVisible by remember { mutableStateOf(false) }
            var patternResetKey by remember { mutableStateOf(0) }
            val coroutineScope = rememberCoroutineScope()
            val prefs by viewModel.preferences.collectAsState()
            val digitsOnlyMasterPin = remember {
                InputTransformation {
                    if (length > MASTER_PIN_LENGTH || (0 until length).any { !charAt(it).isDigit() }) {
                        revertAllChanges()
                    }
                }
            }
            val lastPins = remember { mutableStateOf("" to "") }
            LaunchedEffect(newPin, confirmPin) {
                val current = newPin to confirmPin
                if (lastPins.value != current) {
                    lastPins.value = current
                    pinError = null
                }
            }

            if (permissionStatus.isAllGranted && isPinConfigured == false) {
                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.largeIncreased,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(PixelExpressiveShapes.securityCrestShape())
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(
                                        if (selectedLockType == LockType.PATTERN) R.string.onboarding_step2_pattern_title
                                        else R.string.onboarding_step2_title
                                    ),
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                )
                                Text(
                                    text = stringResource(
                                        if (selectedLockType == LockType.PATTERN) R.string.onboarding_step2_pattern_desc
                                        else R.string.onboarding_step2_desc
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val methodOptions = listOf(
                            LockType.PIN to stringResource(R.string.onboarding_method_passcode),
                            LockType.PATTERN to stringResource(R.string.onboarding_method_pattern)
                        )
                        ButtonGroup(
                            modifier = Modifier.fillMaxWidth(),
                            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            methodOptions.forEachIndexed { idx, (type, label) ->
                                customItem(
                                    buttonGroupContent = {
                                        val shapes = when (idx) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        }
                                        val interactionSource = remember { MutableInteractionSource() }
                                        FilledTonalToggleButton(
                                            checked = selectedLockType == type,
                                            onCheckedChange = {
                                                if (selectedLockType != type) {
                                                    selectedLockType = type
                                                    pinError = null
                                                    firstPattern = null
                                                    confirmedPattern = null
                                                    patternError = null
                                                    isPatternErrorVisible = false
                                                    patternResetKey++
                                                }
                                            },
                                            shapes = shapes,
                                            interactionSource = interactionSource,
                                            modifier = Modifier
                                                .weight(1f)
                                                .animateWidth(interactionSource)
                                        ) {
                                            Text(text = label, style = MaterialTheme.typography.labelLargeEmphasized)
                                        }
                                    },
                                    menuContent = { state ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text(label) },
                                            shape = if (idx == 0) MenuDefaults.leadingItemShape else MenuDefaults.trailingItemShape,
                                            onClick = {
                                                state.dismiss()
                                                selectedLockType = type
                                            }
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val focusManager = LocalFocusManager.current
                        if (selectedLockType == LockType.PIN) {
                            val pinWeakMessage = stringResource(R.string.onboarding_pin_weak)
                            val pinMismatchMessage = stringResource(R.string.onboarding_pin_mismatch)

                            fun submitPin() {
                                focusManager.clearFocus()
                                if (newPin.length != MASTER_PIN_LENGTH) {
                                    pinError = pinWeakMessage
                                } else if (CryptoManager.isWeakPin(newPin)) {
                                    pinError = pinWeakMessage
                                } else if (newPin != confirmPin) {
                                    pinError = pinMismatchMessage
                                } else {
                                    viewModel.setMasterPin(
                                        pin = newPin,
                                        onError = { err -> pinError = err },
                                        onComplete = { recoveryCode ->
                                            generatedRecoveryCode = recoveryCode
                                        }
                                    )
                                }
                            }

                            OutlinedSecureTextField(
                                state = newPinState,
                                label = { Text(stringResource(R.string.onboarding_enter_pin_label)) },
                                inputTransformation = digitsOnlyMasterPin,
                                textObfuscationMode = TextObfuscationMode.Hidden,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                    imeAction = ImeAction.Next
                                ),
                                onKeyboardAction = { focusManager.moveFocus(FocusDirection.Down) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedSecureTextField(
                                state = confirmPinState,
                                label = { Text(stringResource(R.string.onboarding_confirm_pin_label)) },
                                inputTransformation = digitsOnlyMasterPin,
                                textObfuscationMode = TextObfuscationMode.Hidden,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                    imeAction = ImeAction.Done
                                ),
                                onKeyboardAction = { submitPin() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            )

                            pinError?.let { err ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = { submitPin() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shapes = ButtonDefaults.shapes(),
                                enabled = newPin.length == MASTER_PIN_LENGTH && confirmPin.length == MASTER_PIN_LENGTH
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_btn_save_pin),
                                    style = MaterialTheme.typography.titleSmallEmphasized
                                )
                            }
                        } else {
                            focusManager.clearFocus()
                            val patternTooShortMsg = stringResource(R.string.onboarding_pattern_too_short)
                            val patternMismatchMsg = stringResource(R.string.onboarding_pattern_mismatch)
                            val patternDrawMsg = stringResource(R.string.onboarding_pattern_draw)
                            val patternConfirmMsg = stringResource(R.string.onboarding_pattern_confirm)
                            val patternMatchedMsg = stringResource(R.string.onboarding_pattern_matched)

                            val statusText = when {
                                patternError != null -> patternError!!
                                confirmedPattern != null -> patternMatchedMsg
                                firstPattern != null -> patternConfirmMsg
                                else -> patternDrawMsg
                            }
                            val statusColor = when {
                                patternError != null -> MaterialTheme.colorScheme.error
                                confirmedPattern != null -> MaterialTheme.semanticColors.success
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                    color = statusColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                PatternLockGrid(
                                    maxSize = 236.dp,
                                    enabled = confirmedPattern == null,
                                    isHapticsEnabled = prefs.isHapticsEnabled,
                                    isAnimationsEnabled = prefs.isAnimationsEnabled,
                                    isError = isPatternErrorVisible,
                                    isSuccess = confirmedPattern != null,
                                    resetKey = patternResetKey,
                                    onPatternStarted = {
                                        patternError = null
                                        isPatternErrorVisible = false
                                    },
                                    onPatternTooShort = {
                                        patternError = patternTooShortMsg
                                        isPatternErrorVisible = false
                                    },
                                    onPatternCompleted = { drawn ->
                                        if (firstPattern == null) {
                                            firstPattern = drawn
                                            patternError = null
                                            patternResetKey++
                                        } else if (drawn == firstPattern) {
                                            confirmedPattern = drawn
                                            patternError = null
                                            isPatternErrorVisible = false
                                        } else {
                                            patternError = patternMismatchMsg
                                            isPatternErrorVisible = true
                                            coroutineScope.launch {
                                                kotlinx.coroutines.delay(400L)
                                                isPatternErrorVisible = false
                                                patternResetKey++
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
                                            patternError = null
                                            isPatternErrorVisible = false
                                            patternResetKey++
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text(stringResource(R.string.onboarding_btn_redraw_pattern))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    val finalPattern = confirmedPattern ?: return@Button
                                    viewModel.setMasterCredential(
                                        lockType = LockType.PATTERN,
                                        secret = finalPattern,
                                        onError = { err -> patternError = err },
                                        onComplete = { recoveryCode ->
                                            generatedRecoveryCode = recoveryCode
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shapes = ButtonDefaults.shapes(),
                                enabled = confirmedPattern != null
                            ) {
                                Text(
                                    text = stringResource(R.string.onboarding_btn_save_pattern),
                                    style = MaterialTheme.typography.titleSmallEmphasized
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(28.dp))

                val currentStep = OnboardingStep.resolve(permissionStatus, isPinConfigured, generatedRecoveryCode)
                val buttonText = when (currentStep) {
                    is OnboardingStep.ReadyToStart -> "Get Started"
                    is OnboardingStep.GrantUsageAccess -> "Turn On App Detection"
                    is OnboardingStep.GrantOverlay -> "Enable Display Over Other Apps"
                    is OnboardingStep.SetupMasterPin,
                    is OnboardingStep.ConfirmRecoveryCode -> "Get Started"
                }

                Button(
                    onClick = {
                        when (currentStep) {
                            is OnboardingStep.ReadyToStart -> onComplete()
                            is OnboardingStep.GrantUsageAccess -> openUsageAccessSettings(context)
                            is OnboardingStep.GrantOverlay -> openOverlaySettings(context)
                            is OnboardingStep.SetupMasterPin,
                            is OnboardingStep.ConfirmRecoveryCode -> onComplete()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shapes = ButtonDefaults.shapes(),
                    enabled = true
                ) {
                    Text(
                        text = buttonText,
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    generatedRecoveryCode?.let { recoveryCode ->
        com.pixelguard.applock.ui.common.RecoveryKeyConfirmationDialog(
            recoveryCode = recoveryCode,
            onConfirmed = {
                generatedRecoveryCode = null
                onComplete()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PermissionCard(
    title: String,
    description: String,
    isRequired: Boolean,
    isGranted: Boolean,
    @DrawableRes iconRes: Int,
    onGrant: () -> Unit,
    isSkipped: Boolean = false,
    onSkip: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(PixelExpressiveShapes.securityCrestShape())
                        .background(
                            if (isGranted)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (isGranted)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isGranted) {
                        Surface(
                            color = if (isRequired)
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                            else
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = if (isRequired) stringResource(R.string.common_required) else stringResource(R.string.common_optional),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = if (isRequired)
                                    MaterialTheme.colorScheme.onErrorContainer
                                else
                                    MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (isGranted) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = PixelGuardIcons.Filled.CheckCircle,
                                contentDescription = stringResource(R.string.common_active),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.common_active),
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isGranted) 4.dp else 8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp,
                maxLines = if (isGranted) 1 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp)
            )

            if (!isGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isRequired && onSkip != null && !isSkipped) {
                        TextButton(
                            onClick = onSkip,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_btn_skip_notification),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (isSkipped) {
                        OutlinedButton(
                            onClick = onGrant,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelMediumEmphasized
                            )
                        }
                    } else {
                        Button(
                            onClick = onGrant,
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelMediumEmphasized
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }
}

private fun openUsageAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }
}

private fun openNotificationListenerSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (_: Exception) {}
    }
}

private fun openAppInfo(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (_: Exception) {}
    }
}
