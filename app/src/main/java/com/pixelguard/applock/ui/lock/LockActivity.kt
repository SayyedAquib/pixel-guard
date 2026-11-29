package com.pixelguard.applock.ui.lock

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.pixelguard.applock.AppLockApplication
import com.pixelguard.applock.BuildConfig
import com.pixelguard.applock.R
import com.pixelguard.applock.data.local.SecuritySnapshotManager
import com.pixelguard.applock.data.model.IntruderRecord
import com.pixelguard.applock.data.model.LockPreferences
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.data.model.isPinOnly
import com.pixelguard.applock.domain.model.RateLimitState
import com.pixelguard.applock.domain.usecase.SessionManager
import com.pixelguard.applock.service.camera.SilentCameraCapture
import com.pixelguard.applock.service.overlay.LockOverlayScreen
import com.pixelguard.applock.service.overlay.LockVerificationState
import com.pixelguard.applock.ui.theme.PixelAppLockTheme
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class LockActivity : FragmentActivity() {

    private var targetPackage: String = ""
    private var appName: String = ""
    private var hasCapturedSelfieThisSession: Boolean = false
    private var hasUnlockedThisSession: Boolean = false
    private var isBiometricPromptActive: Boolean = false
    private var activeBiometricPrompt: BiometricPrompt? = null

    private fun canUseBiometrics(prefs: LockPreferences): Boolean {
        val isNight = SessionManager.isNightLockdownActive(
            prefs.isScheduleEnabled,
            prefs.scheduleStartHour,
            prefs.scheduleEndHour
        )
        return prefs.isBiometricsEnabled &&
            !(isNight && prefs.isNightLockdownPinOnly) &&
            !prefs.isPinOnly(targetPackage) &&
            !SessionManager.isLockedOut(targetPackage)
    }

    @SuppressLint("MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyZeroTransition()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goToHomeAndFinish()
            }
        })

        val isPauseAuthRequest = intent.action == ACTION_PAUSE_REQUEST
        if (isPauseAuthRequest) {
            targetPackage = "com.pixelguard.applock"
            appName = "Pixel Guard"
        } else {
            targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE) ?: ""
            if (targetPackage.isEmpty()) {
                finish()
                return
            }
        }

        // PG-SEC-04 Defense: Prevent split-screen / multi-window bypass
        if (isInMultiWindowMode) {
            goToHomeAndFinish()
            return
        }

        val packageManager = packageManager
        if (!isPauseAuthRequest) {
            appName = try {
                val appInfo = packageManager.getApplicationInfo(targetPackage, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                targetPackage
            }
        }

        val appIcon = try {
            packageManager.getApplicationIcon(targetPackage)
        } catch (_: Exception) {
            null
        }

        val appIconBitmap = try {
            appIcon?.toBitmap(120, 120)
        } catch (_: Exception) {
            null
        }

        val repository = AppLockApplication.instance.repository
        val hapticManager = com.pixelguard.applock.ui.common.HapticManager(this)

        // Always enforce FLAG_SECURE on authentication overlay to protect PIN entry from recording/spyware
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )

        // Anti-Tapjacking / UI Redressing Defense (OWASP M8):
        // Hide all non-system overlay windows while LockActivity is visible
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            try {
                window.setHideOverlayWindows(true)
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) android.util.Log.w("LockActivity", "Unable to setHideOverlayWindows: ${e.message}")
            }
        }

        setContent {
            val initialPrefs = remember {
                val snap = SecuritySnapshotManager.loadSnapshot(this@LockActivity)
                LockPreferences(
                    lockType = snap?.lockType ?: LockType.PIN,
                    isHidePatternPathEnabled = snap?.isHidePatternPathEnabled ?: false
                )
            }
            val prefs by repository.preferences.collectAsState(initial = initialPrefs)
            val lockoutVersion by SessionManager.lockoutVersion.collectAsState()
            var verificationState by remember { mutableStateOf(LockVerificationState.Idle) }
            val allowBiometrics = remember(prefs, targetPackage, lockoutVersion) {
                canUseBiometrics(prefs)
            }
            val systemAnimationsEnabled = try {
                android.provider.Settings.Global.getFloat(
                    contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
                ) != 0f
            } catch (_: Exception) {
                true
            }
            val effectiveAnimations = prefs.isAnimationsEnabled && systemAnimationsEnabled

            PixelAppLockTheme(
                darkTheme = true,
                animationsEnabled = effectiveAnimations
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.98f))
                ) {
                    LockOverlayScreen(
                        targetPackage = targetPackage,
                        targetAppName = if (isPauseAuthRequest) getString(R.string.lock_pause_protection_title) else appName,
                        targetIcon = appIcon,
                        targetIconBitmap = appIconBitmap,
                        verificationState = verificationState,
                        isDecoyEnabled = prefs.isDecoyCrashEnabled && !isPauseAuthRequest,
                        isBiometricEnabled = allowBiometrics,
                        isHapticsEnabled = prefs.isHapticsEnabled,
                        isAnimationsEnabled = effectiveAnimations,
                        isDynamicThemingEnabled = prefs.isDynamicAppThemingEnabled,
                        isScramblePinEnabled = prefs.isScramblePinEnabled,
                        lockType = prefs.lockType,
                        isHidePatternPathEnabled = prefs.isHidePatternPathEnabled,
                        lockoutSecondsProvider = { SessionManager.getRemainingLockoutSeconds(targetPackage) },
                        lockoutTotalSecondsProvider = {
                            (SessionManager.getRateLimitState(targetPackage) as? RateLimitState.LockedOut)?.totalPenaltySeconds ?: 0
                        },
                        attemptsUntilLockoutProvider = { SessionManager.getAttemptsUntilLockout(targetPackage) },
                        onUnlockSuccess = {
                            if (canUseBiometrics(prefs)) {
                                showBiometricPrompt(prefs.lockType)
                            }
                        },
                        onPinSubmitted = { pin ->
                            verificationState = LockVerificationState.Verifying
                            lifecycleScope.launch {
                                val currentPrefs = repository.preferences.first()
                                when (repository.verifyPinResult(pin, targetPackage)) {
                                    is com.pixelguard.applock.data.repository.VerifyPinResult.Success -> {
                                        verificationState = LockVerificationState.Success
                                        hapticManager.unlockSuccess(currentPrefs.isHapticsEnabled)
                                        hasCapturedSelfieThisSession = false
                                        unlockAndFinish()
                                    }
                                    is com.pixelguard.applock.data.repository.VerifyPinResult.WrongPin -> {
                                        verificationState = LockVerificationState.Failed
                                        hapticManager.authFailed(currentPrefs.isHapticsEnabled)
                                        val attempts = SessionManager.getFailedAttempts(targetPackage)
                                        if (currentPrefs.isIntruderSelfieEnabled && attempts >= currentPrefs.failedAttemptsThreshold && !hasCapturedSelfieThisSession) {
                                            hasCapturedSelfieThisSession = true
                                            captureIntruder()
                                        }
                                    }
                                    is com.pixelguard.applock.data.repository.VerifyPinResult.LockedOut -> {
                                        verificationState = LockVerificationState.Failed
                                        hapticManager.authFailed(currentPrefs.isHapticsEnabled)
                                        val attempts = SessionManager.getFailedAttempts(targetPackage)
                                        if (currentPrefs.isIntruderSelfieEnabled && attempts >= currentPrefs.failedAttemptsThreshold && !hasCapturedSelfieThisSession) {
                                            hasCapturedSelfieThisSession = true
                                            captureIntruder()
                                        }
                                    }
                                    is com.pixelguard.applock.data.repository.VerifyPinResult.Unrecoverable -> {
                                        verificationState = LockVerificationState.Failed
                                        hapticManager.authFailed(currentPrefs.isHapticsEnabled)
                                    }
                                }
                            }
                        },
                        onExitToHome = {
                            goToHomeAndFinish()
                        }
                    )
                }
            }
        }

        // Automatically trigger Pixel 9 BiometricPrompt on launch unless disabled, locked out, or Night PIN-Only active
        lifecycleScope.launch {
            val prefs = repository.preferences.first()
            if (canUseBiometrics(prefs)) {
                showBiometricPrompt(prefs.lockType)
            }
        }
    }

    private fun showBiometricPrompt(lockType: LockType = LockType.PIN) {
        if (SessionManager.isLockedOut(targetPackage)) {
            return
        }
        val biometricManager = BiometricManager.from(this)
        val canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // Biometrics not available or not enrolled, graceful fallback to PIN keypad
            return
        }

        val hapticManager = com.pixelguard.applock.ui.common.HapticManager(this)
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isBiometricPromptActive = false
                    activeBiometricPrompt = null
                    if (SessionManager.isLockedOut(targetPackage)) {
                        return
                    }
                    SessionManager.resetPackageAttempts(targetPackage)
                    lifecycleScope.launch {
                        val prefs = AppLockApplication.instance.repository.preferences.first()
                        hapticManager.unlockSuccess(prefs.isHapticsEnabled)
                    }
                    unlockAndFinish()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    isBiometricPromptActive = false
                    activeBiometricPrompt = null
                    // When user cancels or chooses "Use PIN", gracefully fall back to PIN keypad
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    val attempts = SessionManager.incrementFailedAttempts(targetPackage)
                    lifecycleScope.launch {
                        val prefs = AppLockApplication.instance.repository.preferences.first()
                        hapticManager.authFailed(prefs.isHapticsEnabled)
                        if (prefs.isIntruderSelfieEnabled && attempts >= prefs.failedAttemptsThreshold && !hasCapturedSelfieThisSession) {
                            hasCapturedSelfieThisSession = true
                            try {
                                activeBiometricPrompt?.cancelAuthentication()
                            } catch (_: Exception) {}
                            activeBiometricPrompt = null
                            isBiometricPromptActive = false
                            transitionToVisible(targetPackage, isBiometric = false, hasCapturedSelfie = true)
                            // Allow Face Unlock HAL 200ms to cleanly release Camera 1 before silent capture
                            kotlinx.coroutines.delay(200L)
                            captureIntruder()
                        }
                    }
                }
            }
        )
        activeBiometricPrompt = biometricPrompt

        val negativeText = if (lockType == LockType.PATTERN) {
            getString(R.string.lock_biometric_use_pattern)
        } else {
            getString(R.string.lock_biometric_use_pin)
        }
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.lock_biometric_title_app, appName))
            .setSubtitle(getString(R.string.lock_subtitle_biometric))
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        try {
            isBiometricPromptActive = true
            transitionToVisible(targetPackage, isBiometric = true, hasCapturedSelfie = hasCapturedSelfieThisSession)
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            isBiometricPromptActive = false
            transitionToVisible(targetPackage, isBiometric = false, hasCapturedSelfie = hasCapturedSelfieThisSession)
            if (BuildConfig.DEBUG) android.util.Log.e("LockActivity", "Biometric authentication error: ${e.message}")
        }
    }

    private fun applyZeroTransition() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun unlockAndFinish() {
        hasUnlockedThisSession = true
        SessionManager.resetPackageAttempts(targetPackage)
        if (intent.action == ACTION_PAUSE_REQUEST) {
            val minutes = intent.getIntExtra(EXTRA_PAUSE_MINUTES, 15)
            SessionManager.pauseProtection(minutes)
            finish()
            applyZeroTransition()
            return
        }
        SessionManager.markAppUnlocked(targetPackage)
        finish()
        applyZeroTransition()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_PAUSE_REQUEST) {
            targetPackage = "com.pixelguard.applock"
            activeTargetPackage = targetPackage
            hasUnlockedThisSession = false
            setIntent(intent)
            recreate()
            return
        }
        val newPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        if (newPackage != null && newPackage != targetPackage) {
            targetPackage = newPackage
            activeTargetPackage = newPackage
            hasUnlockedThisSession = false
            setIntent(intent)
            recreate()
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode) {
            goToHomeAndFinish()
        }
    }

    override fun onResume() {
        super.onResume()
        transitionToVisible(targetPackage, isBiometricPromptActive, hasCapturedSelfieThisSession)
        // H-4 Resume Guard: Revalidate that target app was actually unlocked.
        // If an interrupting activity (phone call, system dialog) finishes and LockActivity resumes,
        // ensure target app remains locked unless an explicit successful unlock occurred.
        if (!isFinishing && targetPackage.isNotEmpty() && intent.action != ACTION_PAUSE_REQUEST) {
            if (!hasUnlockedThisSession) {
                SessionManager.lockPackage(targetPackage)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isBiometricPromptActive && !isChangingConfigurations) {
            transitionToIdle()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            activeBiometricPrompt?.cancelAuthentication()
        } catch (_: Exception) {}
        activeBiometricPrompt = null
        isBiometricPromptActive = false
        hasCapturedSelfieThisSession = false
        if (state.currentTargetPackage == targetPackage) {
            transitionToIdle()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (hasUnlockedThisSession) {
            finish()
            applyZeroTransition()
            return
        }
        // If user leaves lock screen before authenticating (e.g. swipes to Home/Recents),
        // immediately wipe temporary session and redirect to Home.
        if (targetPackage.isNotEmpty() && intent.action != ACTION_PAUSE_REQUEST) {
            SessionManager.lockPackage(targetPackage)
        }
        // PG-SEC-05 Defense: Redirect to Home instead of popping the activity stack onto the locked app
        goToHomeAndFinish()
    }

    private fun goToHomeAndFinish() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
        applyZeroTransition()
    }

    private fun captureIntruder() {
        val appContext = applicationContext
        val currentTargetPkg = targetPackage
        val currentAppName = appName
        val cameraCapture = SilentCameraCapture(appContext)
        cameraCapture.captureIntruderPhoto { photoFile ->
            AppLockApplication.instance.applicationScope.launch {
                val record = IntruderRecord(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    targetPackageName = currentTargetPkg,
                    targetAppName = currentAppName,
                    photoPath = photoFile.absolutePath
                )
                AppLockApplication.instance.repository.addIntruderRecord(record)
            }
        }
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val ACTION_PAUSE_REQUEST = "com.pixelguard.applock.ACTION_PAUSE_REQUEST"
        const val EXTRA_PAUSE_MINUTES = "extra_pause_minutes"

        @Volatile
        var state: LockActivityState = LockActivityState.Idle
            internal set

        var isShowing: Boolean
            get() = state.isShowing
            internal set(value) {
                if (value) {
                    val pkg = activeTargetPackage ?: ""
                    state = LockActivityState.Visible(pkg)
                } else if (state is LockActivityState.Visible) {
                    state = LockActivityState.Idle
                }
            }

        var isLaunching: Boolean
            get() = state.isLaunching
            internal set(value) {
                if (value) {
                    val pkg = activeTargetPackage ?: ""
                    state = LockActivityState.Launching(pkg)
                } else if (state is LockActivityState.Launching) {
                    state = LockActivityState.Idle
                }
            }

        var activeTargetPackage: String?
            get() = state.currentTargetPackage
            internal set(value) {
                if (value == null) {
                    state = LockActivityState.Idle
                } else {
                    state = when (val current = state) {
                        is LockActivityState.Launching -> LockActivityState.Launching(value)
                        is LockActivityState.Visible -> current.copy(targetPackage = value)
                        else -> LockActivityState.Launching(value)
                    }
                }
            }

        fun transitionToLaunching(targetPackage: String) {
            state = LockActivityState.Launching(targetPackage)
        }

        fun transitionToVisible(targetPackage: String, isBiometric: Boolean = false, hasCapturedSelfie: Boolean = false) {
            state = LockActivityState.Visible(targetPackage, isBiometric, hasCapturedSelfie)
        }

        fun transitionToIdle() {
            state = LockActivityState.Idle
        }
    }
}
