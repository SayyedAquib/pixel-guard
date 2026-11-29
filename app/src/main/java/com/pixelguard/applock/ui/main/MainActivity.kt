package com.pixelguard.applock.ui.main

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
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
            PixelAppLockTheme(
                animationsEnabled = prefs.isAnimationsEnabled && systemAnimationsEnabled
            ) {
                AppLockRoot(
                    viewModel = viewModel,
                    onPromptBiometric = { lockType, onSuccess, onFailure ->
                        showBiometricPrompt(lockType, onSuccess, onFailure)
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

    private fun showBiometricPrompt(lockType: LockType, onSuccess: () -> Unit, onFailure: () -> Unit) {
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onFailure()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onFailure()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onFailure()
                }
            }
        )

        val negativeText = if (lockType == LockType.PATTERN) {
            getString(R.string.lock_biometric_use_pattern)
        } else {
            getString(R.string.lock_biometric_use_pin)
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lock_biometric_title_self))
            .setSubtitle(getString(R.string.lock_biometric_subtitle_settings))
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (_: Exception) {
            onFailure()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLockRoot(
    viewModel: MainViewModel,
    onPromptBiometric: (lockType: LockType, onSuccess: () -> Unit, onFailure: () -> Unit) -> Unit
) {
    val navController = rememberNavController()
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val isPinConfigured by viewModel.hasPinSet.collectAsState()
    val dataStoreError by viewModel.dataStoreError.collectAsState()
    val gateState by viewModel.gateState.collectAsState()
    val lockoutVersion by SessionManager.lockoutVersion.collectAsState()
    val selfLockThresholdMs = 30_000L
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val prefs by viewModel.preferences.collectAsState()
    val context = LocalContext.current
    val isNight = SessionManager.isNightLockdownActive(
        prefs.isScheduleEnabled,
        prefs.scheduleStartHour,
        prefs.scheduleEndHour
    )
    val isNightPinOnly = isNight && prefs.isNightLockdownPinOnly
    val isLockedOut = remember(lockoutVersion, context.packageName) {
        SessionManager.isLockedOut(context.packageName)
    }
    val allowBio = prefs.isBiometricsEnabled && !isNightPinOnly && !isLockedOut

    DisposableEffect(lifecycleOwner, isPinConfigured, dataStoreError, allowBio) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                val activity = context as? Activity
                if (activity?.isChangingConfigurations != true) {
                    viewModel.lastBackgroundStopTimestamp = android.os.SystemClock.elapsedRealtime()
                }
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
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
                    if (viewModel.gateState.value is AppGateState.Locked && allowBio && !SessionManager.isLockedOut(context.packageName)) {
                        onPromptBiometric(
                            prefs.lockType,
                            {
                                if (!SessionManager.isLockedOut(context.packageName)) {
                                    viewModel.resetSelfFailedAttempts()
                                    viewModel.updateGateState(AppGateState.Authenticated)
                                }
                            },
                            { /* user cancelled, stays on PIN/pattern screen */ }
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
                            {
                                if (!SessionManager.isLockedOut(context.packageName)) {
                                    hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                                    viewModel.resetSelfFailedAttempts()
                                    viewModel.updateGateState(AppGateState.Authenticated)
                                }
                            },
                            { /* user cancelled, stays on PIN/pattern screen */ }
                        )
                    }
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
                    onNavigateToIntruders = { navController.navigate(Destinations.INTRUDERS) }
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
