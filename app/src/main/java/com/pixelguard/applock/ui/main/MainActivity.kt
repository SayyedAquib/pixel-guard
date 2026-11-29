package com.pixelguard.applock.ui.main

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pixelguard.applock.AppLockApplication
import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.pixelguard.applock.R
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.domain.model.RateLimitState
import com.pixelguard.applock.domain.usecase.SessionManager
import com.pixelguard.applock.service.overlay.LockOverlayScreen
import com.pixelguard.applock.ui.logs.IntruderLogsScreen
import com.pixelguard.applock.ui.navigation.Destinations
import com.pixelguard.applock.ui.onboarding.OnboardingScreen
import com.pixelguard.applock.ui.settings.SettingsScreen
import com.pixelguard.applock.ui.theme.PixelAppLockTheme
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var activeBiometricPrompt: BiometricPrompt? = null
    private var suppressResumeBiometricOnce: Boolean = false

    private fun isStrongBiometricEnrolled(): Boolean {
        return try {
            BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // H-5: Tapjacking & Overlay suppression
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                window.setHideOverlayWindows(true)
            } catch (e: Exception) {
                if (com.pixelguard.applock.BuildConfig.DEBUG) {
                    android.util.Log.w("MainActivity", "Unable to setHideOverlayWindows: ${e.message}")
                }
            }
        }
        window.decorView.filterTouchesWhenObscured = true

        setContent {
            val prefs by viewModel.preferences.collectAsState()
            val context = LocalContext.current
            val systemAnimationsEnabled = remember(context) {
                try {
                    android.provider.Settings.Global.getFloat(
                        context.contentResolver,
                        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                        1.0f
                    ) != 0f
                } catch (_: Exception) {
                    true
                }
            }
            var isHardwareBiometricEnrolled by remember { mutableStateOf(isStrongBiometricEnrolled()) }
            PixelAppLockTheme(
                animationsEnabled = prefs.isAnimationsEnabled && systemAnimationsEnabled
            ) {
                AppLockRoot(
                    viewModel = viewModel,
                    isBiometricHardwareAvailable = isHardwareBiometricEnrolled,
                    onRefreshBiometricHardware = {
                        isHardwareBiometricEnrolled = isStrongBiometricEnrolled()
                    },
                    consumeSuppressResumeBiometric = {
                        val suppressed = suppressResumeBiometricOnce
                        suppressResumeBiometricOnce = false
                        suppressed
                    },
                    onResetResumeBiometricSuppression = {
                        suppressResumeBiometricOnce = false
                    },
                    onPromptBiometric = { lockType, isResetFlow, onSuccess, onError ->
                        showBiometricPrompt(
                            lockType = lockType,
                            isResetFlow = isResetFlow,
                            onSuccess = onSuccess,
                            onError = onError
                        )
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkPermissions(this)
        viewModel.loadApps()
    }

    private fun showBiometricPrompt(
        lockType: LockType,
        isResetFlow: Boolean = false,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit
    ) {
        if (!isStrongBiometricEnrolled()) {
            onError(null)
            return
        }

        try {
            activeBiometricPrompt?.cancelAuthentication()
        } catch (_: Exception) {}

        val executor = ContextCompat.getMainExecutor(this)
        var biometricPrompt: BiometricPrompt? = null
        biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    activeBiometricPrompt = null
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    activeBiometricPrompt = null
                    suppressResumeBiometricOnce = true
                    val isUserCancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onError(if (isUserCancelled) null else errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    val attempts = viewModel.recordSelfBiometricFailure()
                    val threshold = viewModel.preferences.value.failedAttemptsThreshold
                    if (SessionManager.isLockedOut(packageName) || attempts >= threshold) {
                        try {
                            biometricPrompt?.cancelAuthentication()
                        } catch (_: Exception) {}
                        activeBiometricPrompt = null
                        val remaining = SessionManager.getRemainingLockoutSeconds(packageName)
                        val msg = if (remaining > 0) {
                            "Too many failed attempts. Locked out for ${remaining}s"
                        } else {
                            "Biometric verification failed"
                        }
                        onError(msg)
                    }
                }
            }
        )
        activeBiometricPrompt = biometricPrompt

        val title = if (isResetFlow) {
            getString(R.string.lock_biometric_title_reset)
        } else {
            getString(R.string.lock_biometric_title_self)
        }
        val subtitle = if (isResetFlow) {
            getString(R.string.lock_biometric_subtitle_reset)
        } else {
            getString(R.string.lock_biometric_subtitle_settings)
        }
        val negativeText = when {
            isResetFlow -> getString(android.R.string.cancel)
            lockType == LockType.PATTERN -> getString(R.string.lock_biometric_use_pattern)
            else -> getString(R.string.lock_biometric_use_pin)
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (_: Exception) {
            activeBiometricPrompt = null
            onError(null)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLockRoot(
    viewModel: MainViewModel,
    isBiometricHardwareAvailable: Boolean = true,
    onRefreshBiometricHardware: () -> Unit = {},
    consumeSuppressResumeBiometric: () -> Boolean = { false },
    onResetResumeBiometricSuppression: () -> Unit = {},
    onPromptBiometric: (
        lockType: LockType,
        isResetFlow: Boolean,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit
    ) -> Unit
) {
    val navController = rememberNavController()
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val isPinConfigured by viewModel.hasPinSet.collectAsState()
    val dataStoreError by viewModel.dataStoreError.collectAsState()
    val gateState by viewModel.gateState.collectAsState()
    val pendingCredentialReset by viewModel.pendingCredentialReset.collectAsState()
    val lockoutVersion by SessionManager.lockoutVersion.collectAsState()
    val selfLockThresholdMs = 30_000L
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val prefs by viewModel.preferences.collectAsState()
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val useDarkSystemBars = gateState is AppGateState.Locked || isSystemDark
    LaunchedEffect(useDarkSystemBars, context) {
        (context as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (useDarkSystemBars) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            },
            navigationBarStyle = if (useDarkSystemBars) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }
        )
    }
    val isLockedOut = remember(lockoutVersion, context.packageName) {
        SessionManager.isLockedOut(context.packageName)
    }
    val allowBio = remember(prefs, isBiometricHardwareAvailable, isLockedOut) {
        SessionManager.canUseBiometricReset(
            isBiometricsEnabled = prefs.isBiometricsEnabled,
            isHardwareEnrolled = isBiometricHardwareAvailable,
            isScheduleEnabled = prefs.isScheduleEnabled,
            scheduleStartHour = prefs.scheduleStartHour,
            scheduleEndHour = prefs.scheduleEndHour,
            isNightLockdownPinOnly = prefs.isNightLockdownPinOnly,
            isLockedOut = isLockedOut
        )
    }

    DisposableEffect(lifecycleOwner, isPinConfigured, dataStoreError, allowBio) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                val activity = context as? Activity
                if (activity?.isChangingConfigurations != true) {
                    onResetResumeBiometricSuppression()
                    viewModel.lastBackgroundStopTimestamp = android.os.SystemClock.elapsedRealtime()
                }
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                onRefreshBiometricHardware()
                val skipAutoBiometric = consumeSuppressResumeBiometric()
                if (dataStoreError == null && isPinConfigured == true) {
                    val lastStop = viewModel.lastBackgroundStopTimestamp
                    val elapsed = if (lastStop > 0L) {
                        android.os.SystemClock.elapsedRealtime() - lastStop
                    } else {
                        0L
                    }
                    if (lastStop > 0L && elapsed > selfLockThresholdMs) {
                        viewModel.updateGateState(
                            AppGateState.Locked(
                                allowBio,
                                SessionManager.getRemainingLockoutSeconds(context.packageName)
                            )
                        )
                    }
                    if (!skipAutoBiometric && viewModel.gateState.value is AppGateState.Locked && allowBio && !SessionManager.isLockedOut(context.packageName)) {
                        onPromptBiometric(
                            prefs.lockType,
                            false,
                            {
                                if (!SessionManager.isLockedOut(context.packageName)) {
                                    viewModel.resetSelfFailedAttempts()
                                    viewModel.updateGateState(AppGateState.Authenticated)
                                }
                            },
                            { /* user cancelled or locked out, stays on PIN/pattern screen */ }
                        )
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(isPinConfigured, dataStoreError, allowBio) {
        if (dataStoreError != null) {
            viewModel.updateGateState(AppGateState.Error(dataStoreError!!))
            return@LaunchedEffect
        }
        when (isPinConfigured) {
            null -> viewModel.updateGateState(AppGateState.Loading)
            false -> viewModel.updateGateState(AppGateState.FirstTimeOnboarding)
            true -> {
                if (gateState !is AppGateState.Authenticated) {
                    viewModel.updateGateState(
                        AppGateState.Locked(
                            allowBio,
                            SessionManager.getRemainingLockoutSeconds(context.packageName)
                        )
                    )
                }
            }
        }
    }

    val startDestination = if (permissionStatus.isAllGranted && isPinConfigured == true) Destinations.MAIN else Destinations.ONBOARDING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val hapticManager = remember(context) { com.pixelguard.applock.ui.common.HapticManager(context) }

        LaunchedEffect(prefs.isRecentsMaskingEnabled) {
            val activity = (context as? Activity)
            if (prefs.isRecentsMaskingEnabled) {
                activity?.window?.setFlags(
                    android.view.WindowManager.LayoutParams.FLAG_SECURE,
                    android.view.WindowManager.LayoutParams.FLAG_SECURE
                )
            } else {
                activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }

        if (gateState is AppGateState.Loading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator(
                    polygons = PixelExpressiveShapes.LoadingPolygons,
                    modifier = Modifier.size(56.dp)
                )
            }
        } else if (gateState is AppGateState.Error) {
            val errorMessage = (gateState as AppGateState.Error).message
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.gate_error_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { viewModel.retryDataStoreLoad() }) {
                    Text(text = stringResource(R.string.gate_error_retry))
                }
            }
        } else if (gateState is AppGateState.Locked) {
            val scope = rememberCoroutineScope()
            var verificationState by remember { mutableStateOf(com.pixelguard.applock.service.overlay.LockVerificationState.Idle) }
            LockOverlayScreen(
                targetPackage = context.packageName,
                targetAppName = stringResource(R.string.app_name),
                targetIcon = null,
                targetIconBitmap = null,
                verificationState = verificationState,
                isDecoyEnabled = false,
                isBiometricEnabled = allowBio,
                isHapticsEnabled = prefs.isHapticsEnabled,
                isAnimationsEnabled = prefs.isAnimationsEnabled,
                isScramblePinEnabled = prefs.isScramblePinEnabled,
                lockType = prefs.lockType,
                isHidePatternPathEnabled = prefs.isHidePatternPathEnabled,
                lockoutSecondsProvider = { SessionManager.getRemainingLockoutSeconds(context.packageName) },
                lockoutTotalSecondsProvider = {
                    (SessionManager.getRateLimitState(context.packageName) as? RateLimitState.LockedOut)?.totalPenaltySeconds ?: 0
                },
                attemptsUntilLockoutProvider = { SessionManager.getAttemptsUntilLockout(context.packageName) },
                onUnlockSuccess = {
                    if (allowBio && !SessionManager.isLockedOut(context.packageName)) {
                        onPromptBiometric(
                            prefs.lockType,
                            false,
                            {
                                if (!SessionManager.isLockedOut(context.packageName)) {
                                    hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                                    viewModel.resetSelfFailedAttempts()
                                    viewModel.updateGateState(AppGateState.Authenticated)
                                }
                            },
                            { /* user cancelled or locked out, stays on PIN/pattern screen */ }
                        )
                    }
                },
                onForgotCredential = if (allowBio) {
                    {
                        if (allowBio && !SessionManager.isLockedOut(context.packageName)) {
                            onPromptBiometric(
                                prefs.lockType,
                                true,
                                {
                                    if (viewModel.completeSelfBiometricReset()) {
                                        hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                                    }
                                },
                                { errorMsg ->
                                    if (!errorMsg.isNullOrBlank()) {
                                        Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                } else {
                    null
                },
                onPinSubmitted = { pin ->
                    verificationState = com.pixelguard.applock.service.overlay.LockVerificationState.Verifying
                    scope.launch {
                        val isCorrect = viewModel.verifySelfPin(pin)
                        if (isCorrect) {
                            verificationState = com.pixelguard.applock.service.overlay.LockVerificationState.Success
                            hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                            viewModel.updateGateState(AppGateState.Authenticated)
                        } else {
                            verificationState = com.pixelguard.applock.service.overlay.LockVerificationState.Failed
                            hapticManager.authFailed(prefs.isHapticsEnabled)
                        }
                    }
                },
                onExitToHome = {
                    (context as? Activity)?.finish()
                }
            )
        } else if (gateState is AppGateState.Authenticated || gateState is AppGateState.FirstTimeOnboarding) {
            LaunchedEffect(gateState, pendingCredentialReset, isPinConfigured) {
                if (gateState is AppGateState.Authenticated &&
                    pendingCredentialReset != null &&
                    isPinConfigured == true
                ) {
                    navController.navigate(Destinations.SETTINGS) {
                        launchSingleTop = true
                    }
                }
            }
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
            composable(Destinations.ONBOARDING) {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {
                        navController.navigate(Destinations.MAIN) {
                            popUpTo(Destinations.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Destinations.MAIN) {
                MainScreen(
                    viewModel = viewModel,
                    onNavigateToSettings = { navController.navigate(Destinations.SETTINGS) },
                    onNavigateToIntruders = { navController.navigate(Destinations.INTRUDERS) },
                    onNavigateToPermissions = { navController.navigate(Destinations.ONBOARDING) }
                )
            }

            composable(Destinations.SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToIntruders = { navController.navigate(Destinations.INTRUDERS) },
                    isBiometricHardwareAvailable = isBiometricHardwareAvailable,
                    onPromptBiometricForReset = { onSuccess, onError ->
                        if (allowBio && !SessionManager.isLockedOut(context.packageName)) {
                            onPromptBiometric(
                                prefs.lockType,
                                true,
                                {
                                    if (!SessionManager.isLockedOut(context.packageName)) {
                                        hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                                        viewModel.resetSelfFailedAttempts()
                                        onSuccess()
                                    } else {
                                        onError("Locked out. Wait for cooldown to finish.")
                                    }
                                },
                                { errorMsg ->
                                    if (!errorMsg.isNullOrBlank()) {
                                        onError(errorMsg)
                                    }
                                }
                            )
                        } else {
                            onError("Biometric verification is currently unavailable")
                        }
                    }
                )
            }

            composable(Destinations.INTRUDERS) {
                IntruderLogsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
}
