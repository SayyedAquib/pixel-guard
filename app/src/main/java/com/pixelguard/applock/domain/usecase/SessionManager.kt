package com.pixelguard.applock.domain.usecase

import com.pixelguard.applock.domain.model.AppSessionState
import com.pixelguard.applock.domain.model.RateLimitState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

object SessionManager {

    // Maps packageName -> unlock timestamp (in milliseconds)
    private val unlockedSessions = ConcurrentHashMap<String, Long>()

    // Maps packageName -> exit timestamp (in milliseconds) when the user switched away
    private val exitTimestamps = ConcurrentHashMap<String, Long>()

    // Reactive counter bumped whenever rate-limit or lockout state changes
    private val _lockoutVersion = MutableStateFlow(0L)
    val lockoutVersion: StateFlow<Long> = _lockoutVersion.asStateFlow()

    private fun notifyLockoutStateChanged() {
        _lockoutVersion.value = _lockoutVersion.value + 1L
    }

    // Special lock frequency value: stays unlocked while the screen remains ON
    const val GRACE_UNTIL_SCREEN_OFF = -2

    // Quick-switch multitasking buffer for "Immediately" mode (e.g. copying OTPs, links, 2FA codes)
    const val QUICK_SWITCH_BUFFER_SECONDS = 15

    // Per-package failed attempt counters (persist across LockActivity recreations)
    private val failedAttempts = ConcurrentHashMap<String, Int>()

    // Per-package lockout timestamp (in milliseconds) for brute-force rate limiting
    private val lockoutTimestamps = ConcurrentHashMap<String, Long>()

    // Monotonic Clock Provider (SEC-002):
    // android.os.SystemClock.elapsedRealtime() is strictly monotonic and immune to user clock adjustments.
    // Falls back to System.currentTimeMillis() if unmocked (0L) on pure JVM unit tests.
    private var timeProvider: () -> Long = {
        try {
            val monotonic = android.os.SystemClock.elapsedRealtime()
            if (monotonic > 0L) monotonic else System.currentTimeMillis()
        } catch (_: Throwable) {
            System.currentTimeMillis()
        }
    }

    fun now(): Long = timeProvider()

    internal fun setTimeProviderForTest(provider: () -> Long) {
        timeProvider = provider
    }

    internal fun resetTimeProviderForTest() {
        timeProvider = {
            try {
                val monotonic = android.os.SystemClock.elapsedRealtime()
                if (monotonic > 0L) monotonic else System.currentTimeMillis()
            } catch (_: Throwable) {
                System.currentTimeMillis()
            }
        }
    }

    // Current package currently being viewed/unlocked
    @Volatile
    var currentForegroundPackage: String? = null

    // Pause protection state (e.g. from Quick Settings Tile)
    @Volatile
    private var pauseUntilTimestamp: Long = 0L

    fun pauseProtection(durationMinutes: Int) {
        pauseUntilTimestamp = if (durationMinutes < 0) {
            Long.MAX_VALUE
        } else {
            now() + (durationMinutes * 60 * 1000L)
        }
    }

    internal fun pauseProtectionUntilForTest(timestampMs: Long) {
        pauseUntilTimestamp = timestampMs
    }

    fun resumeProtection() {
        pauseUntilTimestamp = 0L
    }

    fun isPaused(): Boolean {
        return now() < pauseUntilTimestamp
    }

    fun getRemainingPauseMinutes(): Int {
        if (pauseUntilTimestamp == Long.MAX_VALUE) return -1
        val diff = pauseUntilTimestamp - now()
        return if (diff > 0) ((diff / 60000) + 1).toInt() else 0
    }

    fun isNightLockdownActive(
        scheduleEnabled: Boolean,
        startHour: Int,
        endHour: Int,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        if (!scheduleEnabled) return false
        return if (startHour > endHour) {
            currentHour >= startHour || currentHour < endHour
        } else {
            currentHour in startHour until endHour
        }
    }

    /**
     * Determines whether strong biometric credential verification or reset is permitted under
     * the current hardware enrollment, Night Lockdown PIN-only policy, and lockout state.
     */
    fun canUseBiometricReset(
        isBiometricsEnabled: Boolean,
        isHardwareEnrolled: Boolean,
        isScheduleEnabled: Boolean,
        scheduleStartHour: Int,
        scheduleEndHour: Int,
        isNightLockdownPinOnly: Boolean,
        isLockedOut: Boolean,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        if (!isBiometricsEnabled || !isHardwareEnrolled || isLockedOut) return false
        val isNightPinOnly = isNightLockdownPinOnly && isNightLockdownActive(
            scheduleEnabled = isScheduleEnabled,
            startHour = scheduleStartHour,
            endHour = scheduleEndHour,
            currentHour = currentHour
        )
        return !isNightPinOnly
    }

    fun getEffectiveGracePeriod(
        packageName: String,
        defaultGraceSeconds: Int,
        isNightLockdown: Boolean,
        isPerAppGraceEnabled: Boolean,
        appGracePeriodsJson: String
    ): Int {
        if (isNightLockdown) return 0 // Maximum lockdown at night

        if (!isPerAppGraceEnabled) return defaultGraceSeconds

        return try {
            val json = JSONObject(appGracePeriodsJson)
            if (json.has(packageName)) json.getInt(packageName) else defaultGraceSeconds
        } catch (_: Exception) {
            defaultGraceSeconds
        }
    }

    /**
     * Evaluates the explicit [AppSessionState] for the specified package.
     */
    fun getSessionState(packageName: String, effectiveGraceSeconds: Int): AppSessionState {
        if (isPaused()) {
            return AppSessionState.Paused(getRemainingPauseMinutes())
        }

        val unlockTime = unlockedSessions[packageName] ?: return AppSessionState.Locked

        // 1. If currently in foreground, the app is actively in use — NEVER relock while using!
        if (currentForegroundPackage == packageName) {
            return AppSessionState.ActiveForeground(packageName)
        }

        val nowTime = now()
        val exitTime = exitTimestamps[packageName]

        // 2. Initial launch transition buffer (3s) ONLY before the user has navigated away (exitTime == null)
        val elapsedSinceUnlock = nowTime - unlockTime
        if (exitTime == null && elapsedSinceUnlock in 0 until 3000L) {
            return AppSessionState.TransitionBuffer(packageName, elapsedSinceUnlock)
        }

        // 3. Until Screen Off mode (-2): Stays unlocked as long as screen is on (onScreenOff wipes everything)
        if (effectiveGraceSeconds == GRACE_UNTIL_SCREEN_OFF) {
            return AppSessionState.GracePeriod(
                packageName = packageName,
                elapsedSeconds = if (exitTime != null) (nowTime - exitTime) / 1000 else 0,
                totalGraceSeconds = GRACE_UNTIL_SCREEN_OFF,
                remainingSeconds = Long.MAX_VALUE
            )
        }

        // 4. "Immediately" mode (0s or negative other than -2):
        // Allow a 15-second Quick-Switch buffer for copying OTPs/links without re-locking
        val effectiveSeconds = if (effectiveGraceSeconds <= 0) QUICK_SWITCH_BUFFER_SECONDS else effectiveGraceSeconds

        // 5. Grace period counts down from when the user exited the app
        val baseExitTime = exitTime ?: unlockTime
        val elapsedSinceExit = (nowTime - baseExitTime) / 1000
        return if (elapsedSinceExit < effectiveSeconds) {
            AppSessionState.GracePeriod(
                packageName = packageName,
                elapsedSeconds = elapsedSinceExit,
                totalGraceSeconds = effectiveSeconds,
                remainingSeconds = effectiveSeconds - elapsedSinceExit
            )
        } else {
            AppSessionState.Expired(
                packageName = packageName,
                elapsedSinceExitSeconds = elapsedSinceExit,
                allowedSeconds = effectiveSeconds
            )
        }
    }

    fun isTemporarilyUnlocked(packageName: String, effectiveGraceSeconds: Int): Boolean {
        val state = getSessionState(packageName, effectiveGraceSeconds)
        if (state is AppSessionState.Expired) {
            unlockedSessions.remove(packageName)
        }
        return state.isUnlocked
    }

    fun isRecentlyUnlocked(packageName: String, thresholdMs: Long = 3000L): Boolean {
        val unlockTime = unlockedSessions[packageName] ?: return false
        val diff = now() - unlockTime
        return diff in 0 until thresholdMs
    }

    fun markAppUnlocked(packageName: String) {
        val nowTime = now()
        unlockedSessions[packageName] = nowTime
        exitTimestamps.remove(packageName)
        currentForegroundPackage = packageName
        resetPackageAttempts(packageName)
    }

    fun markAppResumed(packageName: String) {
        currentForegroundPackage = packageName
        exitTimestamps.remove(packageName)
    }

    internal fun markAppUnlockedForTest(
        packageName: String,
        timestampMs: Long,
        inForeground: Boolean = true
    ) {
        unlockedSessions[packageName] = timestampMs
        if (inForeground) {
            currentForegroundPackage = packageName
            exitTimestamps.remove(packageName)
        } else {
            currentForegroundPackage = null
            exitTimestamps[packageName] = timestampMs
        }
    }

    internal fun markAppExitedForTest(packageName: String, exitTimestampMs: Long) {
        currentForegroundPackage = null
        exitTimestamps[packageName] = exitTimestampMs
    }

    private val TRANSIENT_LAUNCHER_PACKAGES = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher3",
        "com.google.android.setupwizard",
        "com.android.systemui",
        "com.google.android.systemui"
    )

    fun isTransientLauncher(packageName: String): Boolean {
        return TRANSIENT_LAUNCHER_PACKAGES.contains(packageName) ||
                packageName.endsWith(".launcher") ||
                packageName.endsWith(".launcher3")
    }

    fun onAppSwitched(newPackageName: String, effectiveGraceSeconds: Int = 0) {
        if (currentForegroundPackage != newPackageName) {
            recordForegroundExitIfChanged(newPackageName)
            currentForegroundPackage = newPackageName
        }
    }

    /**
     * Records an exit timestamp for the previous foreground package when switching to [nextPackageName],
     * clearing [currentForegroundPackage] so it never remains stale when entering a locked app.
     */
    fun recordForegroundExitIfChanged(nextPackageName: String) {
        val prevPkg = currentForegroundPackage
        if (prevPkg != null && prevPkg != nextPackageName) {
            if (unlockedSessions.containsKey(prevPkg)) {
                val nowTime = now()
                val inTransition = isRecentlyUnlocked(prevPkg, 3000L) && isTransientLauncher(nextPackageName)
                if (!inTransition) {
                    exitTimestamps[prevPkg] = nowTime
                }
            }
            currentForegroundPackage = null
        }
    }

    /**
     * Absolute Screen-Off Relock: The moment the power button is pressed or screen turns off,
     * immediately wipe ALL unlocked sessions across all apps, completely ignoring any remaining grace periods.
     */
    fun onScreenOff() {
        clearAllSessions()
    }

    fun clearAllSessions() {
        unlockedSessions.clear()
        exitTimestamps.clear()
        currentForegroundPackage = null
    }

    fun lockPackage(packageName: String) {
        unlockedSessions.remove(packageName)
        exitTimestamps.remove(packageName)
        if (currentForegroundPackage == packageName) {
            currentForegroundPackage = null
        }
    }

    // --- Failed Attempts & Rate Limiting API (SEC-103 Global Rate Limit & PG-SEC-02 Reboot Epoch Sync) ---

    const val GLOBAL_PACKAGE = "__GLOBAL__"

    var onLockoutChanged: ((attempts: Int, durationRemainingMs: Long, wallClockExpiryMs: Long) -> Unit)? = null

    /**
     * PG-SEC-02: Sync persisted lockout across device reboots safely using wall-clock expiration
     * and duration sanity checks, eliminating monotonic epoch mismatch DoS.
     */
    fun syncPersistedLockout(
        attempts: Int,
        wallClockExpiryMs: Long,
        durationRemainingMs: Long = 0L,
        currentWallTime: Long = System.currentTimeMillis()
    ) {
        if (attempts > 0) {
            failedAttempts[GLOBAL_PACKAGE] = attempts
        }
        if (wallClockExpiryMs > currentWallTime) {
            val remainingMs = wallClockExpiryMs - currentWallTime
            // Sanity check: progressive lockout max is 5 minutes (300,000 ms).
            // Guard against impossible future clock jumps or corrupted timestamps.
            val effectiveDuration = if (remainingMs in 1..300_000L) {
                if (durationRemainingMs in 1..remainingMs) durationRemainingMs else remainingMs
            } else {
                // Out of range future clock jump: Fail closed with maximum 5-minute penalty (M-11)
                300_000L
            }
            lockoutTimestamps[GLOBAL_PACKAGE] = now() + effectiveDuration
            notifyLockoutStateChanged()
        } else {
            // Lockout has expired naturally or was never active (wallClockExpiryMs <= currentWallTime)
            lockoutTimestamps.remove(GLOBAL_PACKAGE)
            if (durationRemainingMs > 0L || wallClockExpiryMs > 0L) {
                onLockoutChanged?.invoke(attempts, 0L, 0L)
            }
            notifyLockoutStateChanged()
        }
    }

    fun syncPersistedLockout(attempts: Int, untilMs: Long) {
        syncPersistedLockout(attempts, untilMs, 0L, System.currentTimeMillis())
    }

    fun incrementFailedAttempts(packageName: String): Int {
        val pkgCount = (failedAttempts[packageName] ?: 0) + 1
        failedAttempts[packageName] = pkgCount

        val globalCount = (failedAttempts[GLOBAL_PACKAGE] ?: 0) + 1
        failedAttempts[GLOBAL_PACKAGE] = globalCount
        val nowTime = now()

        val penalty = when {
            globalCount >= 10 -> 300_000L // 5 minutes progressive lockout
            globalCount >= 8 -> 60_000L   // 1 minute
            globalCount >= 5 -> 30_000L   // 30 seconds
            else -> 0L
        }

        if (penalty > 0L) {
            val lockoutUntil = nowTime + penalty
            lockoutTimestamps[GLOBAL_PACKAGE] = lockoutUntil
            lockoutTimestamps[packageName] = lockoutUntil
            val wallClockExpiry = System.currentTimeMillis() + penalty
            onLockoutChanged?.invoke(globalCount, penalty, wallClockExpiry)
        } else {
            onLockoutChanged?.invoke(globalCount, 0L, 0L)
        }
        notifyLockoutStateChanged()
        return globalCount
    }

    fun getFailedAttempts(packageName: String): Int {
        return failedAttempts[packageName] ?: 0
    }

    fun getGlobalFailedAttempts(): Int {
        return failedAttempts[GLOBAL_PACKAGE] ?: 0
    }

    /**
     * Evaluates the explicit [RateLimitState] for the specified package or global scope.
     */
    fun getRateLimitState(packageName: String): RateLimitState {
        val globalUntil = lockoutTimestamps[GLOBAL_PACKAGE] ?: 0L
        val pkgUntil = lockoutTimestamps[packageName] ?: 0L
        val effectiveUntil = maxOf(globalUntil, pkgUntil)
        val nowTime = now()
        val remainingMs = if (effectiveUntil > nowTime) effectiveUntil - nowTime else 0L
        val remainingSeconds = if (remainingMs > 0) ((remainingMs + 999) / 1000).toInt() else 0

        val globalAttempts = failedAttempts[GLOBAL_PACKAGE] ?: 0
        val pkgAttempts = failedAttempts[packageName] ?: 0
        val effectiveAttempts = maxOf(globalAttempts, pkgAttempts)

        if (remainingSeconds > 0) {
            return when {
                effectiveAttempts >= 10 -> RateLimitState.LockedOut.ExtendedLockout(effectiveAttempts, remainingSeconds)
                effectiveAttempts >= 8 -> RateLimitState.LockedOut.MediumLockout(effectiveAttempts, remainingSeconds)
                else -> RateLimitState.LockedOut.SoftLockout(effectiveAttempts, remainingSeconds)
            }
        } else if (effectiveUntil > 0L) {
            // Lockout countdown has elapsed in memory: clean up and notify persistence
            lockoutTimestamps.remove(GLOBAL_PACKAGE)
            lockoutTimestamps.remove(packageName)
            onLockoutChanged?.invoke(effectiveAttempts, 0L, 0L)
            notifyLockoutStateChanged()
        }

        return if (effectiveAttempts > 0) {
            val attemptsUntil = if (effectiveAttempts < 5) 5 - effectiveAttempts else 0
            RateLimitState.Warning(effectiveAttempts, attemptsUntil)
        } else {
            RateLimitState.Unrestricted
        }
    }

    fun getRemainingLockoutSeconds(packageName: String): Int = getRateLimitState(packageName).remainingLockoutSeconds

    fun isLockedOut(packageName: String): Boolean = getRateLimitState(packageName).isLockedOut

    fun getAttemptsUntilLockout(packageName: String): Int = getRateLimitState(packageName).attemptsUntilLockout

    /**
     * Resets failed attempts for [packageName] without wiping an active global lockout or
     * unrelated packages' failed attempts.
     */
    fun resetPackageAttempts(packageName: String) {
        val removedPkgAttempts = failedAttempts.remove(packageName) ?: 0
        lockoutTimestamps.remove(packageName)

        val globalUntil = lockoutTimestamps[GLOBAL_PACKAGE] ?: 0L
        val isGlobalLockedOut = globalUntil > now()
        if (!isGlobalLockedOut && removedPkgAttempts > 0) {
            val currentGlobal = failedAttempts[GLOBAL_PACKAGE] ?: 0
            val updatedGlobal = (currentGlobal - removedPkgAttempts).coerceAtLeast(0)
            if (updatedGlobal == 0) {
                failedAttempts.remove(GLOBAL_PACKAGE)
                onLockoutChanged?.invoke(0, 0L, 0L)
            } else {
                failedAttempts[GLOBAL_PACKAGE] = updatedGlobal
                onLockoutChanged?.invoke(updatedGlobal, 0L, 0L)
            }
        }
        notifyLockoutStateChanged()
    }

    /**
     * Clears global rate-limiting counters and lockouts (used on recovery reset or full re-auth).
     */
    fun resetGlobalAttempts() {
        failedAttempts.remove(GLOBAL_PACKAGE)
        lockoutTimestamps.remove(GLOBAL_PACKAGE)
        onLockoutChanged?.invoke(0, 0L, 0L)
        notifyLockoutStateChanged()
    }

    fun resetFailedAttempts(packageName: String) {
        failedAttempts.remove(packageName)
        lockoutTimestamps.remove(packageName)
        resetGlobalAttempts()
    }

    internal fun resetAllLockoutsForTest() {
        failedAttempts.clear()
        lockoutTimestamps.clear()
        resetTimeProviderForTest()
        onLockoutChanged?.invoke(0, 0L, 0L)
        notifyLockoutStateChanged()
    }

    internal fun setLockoutForTest(packageName: String, durationMs: Long) {
        val lockoutUntil = now() + durationMs
        lockoutTimestamps[packageName] = lockoutUntil
        lockoutTimestamps[GLOBAL_PACKAGE] = lockoutUntil
        notifyLockoutStateChanged()
    }
}
