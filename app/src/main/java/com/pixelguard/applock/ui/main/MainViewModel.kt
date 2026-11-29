package com.pixelguard.applock.ui.main

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import java.util.Locale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pixelguard.applock.AppLockApplication
import com.pixelguard.applock.data.model.AppCategory
import com.pixelguard.applock.data.model.AppItem
import com.pixelguard.applock.data.model.AppSortOrder
import com.pixelguard.applock.data.model.IntruderRecord
import com.pixelguard.applock.data.model.LockPreferences
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.data.model.getAppTags
import com.pixelguard.applock.data.model.getOverriddenCategory
import com.pixelguard.applock.data.model.isCustomized
import com.pixelguard.applock.data.repository.AppLockRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
    val hasOverlayPermission: Boolean = false,
    val hasUsagePermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasNotificationListenerPermission: Boolean = false,
    val hasPostNotificationsPermission: Boolean = true
) {
    val isAllGranted: Boolean
        get() = hasUsagePermission && hasOverlayPermission
}

class MainViewModel @JvmOverloads constructor(
    private val repository: AppLockRepository = AppLockApplication.instance.repository,
    private val permissionChecker: com.pixelguard.applock.data.permission.PermissionChecker =
        try {
            com.pixelguard.applock.data.permission.SystemPermissionChecker(AppLockApplication.instance)
        } catch (_: Throwable) {
            com.pixelguard.applock.data.permission.NoOpPermissionChecker
        }
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<AppItem>>(emptyList())
    private val _dataStoreError = MutableStateFlow<String?>(null)
    val dataStoreError: StateFlow<String?> = _dataStoreError.asStateFlow()

    private val _dataStoreRetryTrigger = MutableStateFlow(0)

    private val _gateState = MutableStateFlow<AppGateState>(AppGateState.Loading)
    val gateState: StateFlow<AppGateState> = _gateState.asStateFlow()

    private val _pendingCredentialReset = MutableStateFlow<LockType?>(null)
    val pendingCredentialReset: StateFlow<LockType?> = _pendingCredentialReset.asStateFlow()

    var lastBackgroundStopTimestamp: Long = 0L

    fun updateGateState(state: AppGateState) {
        _gateState.value = state
    }

    private fun resolveSelfPackageName(): String =
        try {
            AppLockApplication.instance.packageName
        } catch (_: Throwable) {
            "com.pixelguard.applock"
        }

    /**
     * Completes a self-gate biometric reset when unlocked via BIOMETRIC_STRONG, clearing
     * failed attempts, opening the authenticated shell, and queuing the Settings reset sheet.
     */
    fun completeSelfBiometricReset(): Boolean {
        val selfPkg = resolveSelfPackageName()
        if (com.pixelguard.applock.domain.usecase.SessionManager.isLockedOut(selfPkg)) {
            return false
        }
        com.pixelguard.applock.domain.usecase.SessionManager.resetPackageAttempts(selfPkg)
        _pendingCredentialReset.value = preferences.value.lockType
        _gateState.value = AppGateState.Authenticated
        return true
    }

    /** Clears the one-shot reset-sheet trigger after Settings handles or dismisses it. */
    fun consumePendingCredentialReset() {
        _pendingCredentialReset.value = null
    }

    fun retryDataStoreLoad() {
        _dataStoreError.value = null
        _gateState.value = AppGateState.Loading
        _dataStoreRetryTrigger.value += 1
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val preferences: StateFlow<LockPreferences> = _dataStoreRetryTrigger
        .flatMapLatest {
            repository.preferences.catch { e ->
                _dataStoreError.value = e.message ?: "Unable to read encrypted preferences."
                emit(LockPreferences())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LockPreferences())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allApps: StateFlow<List<AppItem>> = combine(
        _installedApps,
        _dataStoreRetryTrigger.flatMapLatest {
            repository.lockedPackages.catch { e ->
                _dataStoreError.value = e.message ?: "Unable to read locked apps list."
                emit(emptySet())
            }
        },
        preferences
    ) { apps, locked, prefs ->
        apps.map { app ->
            val overriddenCategory = prefs.getOverriddenCategory(app.packageName)
            val tags = prefs.getAppTags(app.packageName)
            app.copy(
                isLocked = locked.contains(app.packageName),
                category = overriddenCategory ?: app.category,
                customTags = tags
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val installedApps: StateFlow<List<AppItem>> = allApps

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<AppCategory?>(null)
    val selectedCategory: StateFlow<AppCategory?> = _selectedCategory.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _isOnlyLockedFilterActive = MutableStateFlow(false)
    val isOnlyLockedFilterActive: StateFlow<Boolean> = _isOnlyLockedFilterActive.asStateFlow()

    private val _isOnlyCustomizedFilterActive = MutableStateFlow(false)
    val isOnlyCustomizedFilterActive: StateFlow<Boolean> = _isOnlyCustomizedFilterActive.asStateFlow()

    private val _permissionStatus = MutableStateFlow(
        PermissionStatus(hasOverlayPermission = false, hasAccessibilityPermission = false, hasNotificationPermission = false)
    )
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    val intruderRecords: StateFlow<List<IntruderRecord>> = repository.intruderRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val hasPinSet: StateFlow<Boolean?> = _dataStoreRetryTrigger
        .flatMapLatest {
            repository.hasPinSetFlow
                .catch { e ->
                    _dataStoreError.value = e.message ?: "Unable to verify passcode configuration."
                    emit(true) // Fail closed instead of bypassing onboarding
                }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private data class AppFilterCriteria(
        val query: String,
        val category: AppCategory?,
        val tag: String?,
        val onlyLocked: Boolean,
        val onlyCustomized: Boolean
    )

    private val _filterCriteria = combine(
        _searchQuery,
        _selectedCategory,
        _selectedTag,
        _isOnlyLockedFilterActive,
        _isOnlyCustomizedFilterActive
    ) { query, category, tag, onlyLocked, onlyCustomized ->
        AppFilterCriteria(query, category, tag, onlyLocked, onlyCustomized)
    }

    val filteredApps: StateFlow<List<AppItem>> = combine(
        allApps,
        _filterCriteria,
        preferences
    ) { appsWithLock, criteria, prefs ->
        appsWithLock
            .filter { app ->
                val matchesQuery = criteria.query.isBlank() ||
                    app.appName.contains(criteria.query, ignoreCase = true) ||
                    app.packageName.contains(criteria.query, ignoreCase = true)
                val matchesCategory = criteria.category == null || app.category == criteria.category
                val matchesTag = criteria.tag == null || app.customTags.any { it.equals(criteria.tag, ignoreCase = true) }
                val matchesLocked = !criteria.onlyLocked || app.isLocked
                val matchesCustomized = !criteria.onlyCustomized || prefs.isCustomized(app.packageName)
                matchesQuery && matchesCategory && matchesTag && matchesLocked && matchesCustomized
            }
            .let { list ->
                when (prefs.appSortOrder) {
                    AppSortOrder.NAME_ASC -> list.sortedBy { it.appName.lowercase(Locale.ROOT) }
                    AppSortOrder.LOCKED_FIRST -> list.sortedWith(
                        compareByDescending<AppItem> { it.isLocked }
                            .thenBy { it.appName.lowercase(Locale.ROOT) }
                    )
                    AppSortOrder.CATEGORY -> list.sortedWith(
                        compareBy<AppItem> { it.category.ordinal }
                            .thenBy { it.appName.lowercase(Locale.ROOT) }
                    )
                }
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _installedApps.value = repository.getInstalledApps()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: AppCategory?) {
        _selectedCategory.value = category
        if (category != null) {
            _selectedTag.value = null
        }
    }

    fun onTagSelected(tag: String?) {
        _selectedTag.value = tag
        if (tag != null) {
            _selectedCategory.value = null
        }
    }

    fun toggleOnlyLockedFilter() {
        _isOnlyLockedFilterActive.value = !_isOnlyLockedFilterActive.value
    }

    fun toggleOnlyCustomizedFilter() {
        _isOnlyCustomizedFilterActive.value = !_isOnlyCustomizedFilterActive.value
    }

    fun setSortOrder(order: AppSortOrder) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(appSortOrder = order) }
        }
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = null
        _selectedTag.value = null
        _isOnlyLockedFilterActive.value = false
        _isOnlyCustomizedFilterActive.value = false
    }

    fun toggleAppLock(packageName: String, isCurrentlyLocked: Boolean) {
        viewModelScope.launch {
            repository.setAppLocked(packageName, !isCurrentlyLocked)
        }
    }

    fun protectAllSensitiveApps() {
        viewModelScope.launch {
            val sensitivePackages = _installedApps.value
                .filter { it.category == AppCategory.SENSITIVE || it.category == AppCategory.FINANCIAL || it.category == AppCategory.SOCIAL }
                .map { it.packageName }
            repository.lockAllSensitiveApps(sensitivePackages)
        }
    }

    fun lockCategory(category: AppCategory) {
        viewModelScope.launch {
            val packages = _installedApps.value
                .filter { it.category == category }
                .map { it.packageName }
            repository.lockAllSensitiveApps(packages)
        }
    }

    fun unlockCategory(category: AppCategory) {
        viewModelScope.launch {
            val packages = _installedApps.value
                .filter { it.category == category }
                .map { it.packageName }
            repository.unlockPackages(packages)
        }
    }

    fun unlockAllApps() {
        viewModelScope.launch {
            repository.unlockAllApps()
        }
    }

    fun setMasterPin(
        pin: String,
        onError: (String) -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.setPin(pin)
                onComplete()
            } catch (e: IllegalArgumentException) {
                onError(e.message ?: "Invalid passcode")
            } catch (e: Exception) {
                onError(e.message ?: "Failed to save passcode")
            }
        }
    }

    fun setMasterCredential(
        lockType: LockType,
        secret: String,
        onError: (String) -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.setCredential(lockType, secret)
                onComplete()
            } catch (e: IllegalArgumentException) {
                onError(
                    e.message ?: if (lockType == LockType.PATTERN) "Invalid pattern" else "Invalid passcode"
                )
            } catch (e: Exception) {
                onError(
                    e.message ?: if (lockType == LockType.PATTERN) "Failed to save pattern" else "Failed to save passcode"
                )
            }
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        return repository.verifyPin(pin)
    }

    private fun captureSelfIntruderPhoto() {
        val appInstance = try {
            AppLockApplication.instance
        } catch (_: Throwable) {
            return
        }
        val appPkg = appInstance.packageName
        val camera = com.pixelguard.applock.service.camera.SilentCameraCapture(appInstance)
        camera.captureIntruderPhoto { photoFile ->
            appInstance.applicationScope.launch {
                val record = IntruderRecord(
                    id = java.util.UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    targetPackageName = appPkg,
                    targetAppName = "Pixel Guard Settings",
                    photoPath = photoFile.absolutePath
                )
                repository.addIntruderRecord(record)
            }
        }
    }

    /**
     * Records an unrecognized biometric verification attempt on Pixel Guard itself through
     * [SessionManager] and triggers intruder capture once the configured threshold is met.
     */
    @JvmOverloads
    fun recordSelfBiometricFailure(
        onThresholdReached: () -> Unit = { captureSelfIntruderPhoto() }
    ): Int {
        val appPkg = resolveSelfPackageName()
        val attempts = com.pixelguard.applock.domain.usecase.SessionManager.incrementFailedAttempts(appPkg)
        val currentPrefs = preferences.value
        if (currentPrefs.isIntruderSelfieEnabled && attempts >= currentPrefs.failedAttemptsThreshold) {
            onThresholdReached()
        }
        return attempts
    }

    /**
     * PG-SEC-01: Rate-limited PIN verification for administrative actions (e.g. Change Master PIN).
     * Enforces progressive lockouts and triggers intruder photo capture upon exceeding failed threshold.
     */
    suspend fun verifyMasterPinForChange(currentPin: String): Boolean {
        val appPkg = resolveSelfPackageName()
        if (com.pixelguard.applock.domain.usecase.SessionManager.isLockedOut(appPkg)) {
            return false
        }
        val isCorrect = repository.verifyPin(currentPin)
        if (isCorrect) {
            return true
        } else {
            val attempts = com.pixelguard.applock.domain.usecase.SessionManager.getFailedAttempts(appPkg)
            val currentPrefs = preferences.value
            if (currentPrefs.isIntruderSelfieEnabled && attempts >= currentPrefs.failedAttemptsThreshold) {
                captureSelfIntruderPhoto()
            }
            return false
        }
    }

    fun armRecommendedShields() {
        viewModelScope.launch {
            repository.enableRecommendedShields()
        }
    }

    fun exportDiagnostics(
        passphrase: String,
        onError: (String) -> Unit = {},
        onResult: (java.io.File) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val file = repository.exportEncryptedDiagnostics(passphrase)
                onResult(file)
            } catch (e: Exception) {
                onError(e.message ?: "Failed to export diagnostics")
            }
        }
    }

    fun updatePreferences(newPrefs: LockPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(newPrefs)
        }
    }

    fun updatePreference(transform: (LockPreferences) -> LockPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
        }
    }

    fun setAppGracePeriod(packageName: String, seconds: Int) {
        viewModelScope.launch {
            repository.updatePreferences { currentPrefs ->
                val json = try {
                    org.json.JSONObject(currentPrefs.appGracePeriodsJson)
                } catch (_: Exception) {
                    org.json.JSONObject()
                }
                if (seconds == -1) {
                    json.remove(packageName)
                } else {
                    json.put(packageName, seconds)
                }
                currentPrefs.copy(appGracePeriodsJson = json.toString())
            }
        }
    }

    fun togglePinOnly(packageName: String, requirePinOnly: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { currentPrefs ->
                val set = mutableSetOf<String>()
                try {
                    val array = org.json.JSONArray(currentPrefs.pinOnlyPackagesJson)
                    for (i in 0 until array.length()) {
                        val pkg = array.optString(i)
                        if (pkg.isNotBlank()) set.add(pkg)
                    }
                } catch (_: Exception) {}

                if (requirePinOnly) {
                    set.add(packageName)
                } else {
                    set.remove(packageName)
                }
                val newArray = org.json.JSONArray(set.toList())
                currentPrefs.copy(pinOnlyPackagesJson = newArray.toString())
            }
        }
    }

    fun toggleNotificationMasking(packageName: String, isMasked: Boolean) {
        viewModelScope.launch {
            repository.updatePreferences { currentPrefs ->
                val exemptSet = mutableSetOf<String>()
                try {
                    val array = org.json.JSONArray(currentPrefs.notificationExemptPackagesJson)
                    for (i in 0 until array.length()) {
                        val pkg = array.optString(i)
                        if (pkg.isNotBlank()) exemptSet.add(pkg)
                    }
                } catch (_: Exception) {}

                // Opt-out architecture: notificationExemptPackagesJson contains packages that should NOT be masked
                if (isMasked) {
                    exemptSet.remove(packageName)
                } else {
                    exemptSet.add(packageName)
                }
                val newArray = org.json.JSONArray(exemptSet.toList())
                currentPrefs.copy(notificationExemptPackagesJson = newArray.toString())
            }
        }
    }

    fun deleteIntruderRecord(id: String) {
        viewModelScope.launch {
            repository.deleteIntruderRecord(id)
        }
    }

    fun clearAllIntruders() {
        viewModelScope.launch {
            repository.clearAllIntruderRecords()
        }
    }

    fun setCategoryOverride(packageName: String, category: AppCategory?) {
        viewModelScope.launch {
            repository.setCategoryOverride(packageName, category)
        }
    }

    fun createUserTag(tag: String) {
        viewModelScope.launch {
            repository.createUserTag(tag)
        }
    }

    fun deleteUserTag(tag: String) {
        viewModelScope.launch {
            if (_selectedTag.value?.equals(tag, ignoreCase = true) == true) {
                _selectedTag.value = null
            }
            repository.deleteUserTag(tag)
        }
    }

    fun addTagToApp(packageName: String, tag: String) {
        viewModelScope.launch {
            repository.addTagToApp(packageName, tag)
        }
    }

    fun removeTagFromApp(packageName: String, tag: String) {
        viewModelScope.launch {
            repository.removeTagFromApp(packageName, tag)
        }
    }

    fun lockTag(tag: String) {
        viewModelScope.launch {
            val packages = allApps.value
                .filter { it.customTags.any { t -> t.equals(tag, ignoreCase = true) } }
                .map { it.packageName }
            repository.lockAllSensitiveApps(packages)
        }
    }

    fun unlockTag(tag: String) {
        viewModelScope.launch {
            val packages = allApps.value
                .filter { it.customTags.any { t -> t.equals(tag, ignoreCase = true) } }
                .map { it.packageName }
            repository.unlockPackages(packages)
        }
    }

    suspend fun verifySelfPin(pin: String): Boolean {
        val appPkg = AppLockApplication.instance.packageName
        if (com.pixelguard.applock.domain.usecase.SessionManager.isLockedOut(appPkg)) {
            return false
        }
        return repository.verifyPin(pin)
    }

    fun resetSelfFailedAttempts() {
        com.pixelguard.applock.domain.usecase.SessionManager.resetPackageAttempts(AppLockApplication.instance.packageName)
    }

    fun isWeakPin(pin: String): Boolean {
        return com.pixelguard.applock.data.local.CryptoManager.isWeakPin(pin)
    }

    @androidx.annotation.VisibleForTesting
    var isTestingPermissions: Boolean = false

    fun refreshPermissions() {
        if (isTestingPermissions) return
        _permissionStatus.value = permissionChecker.checkPermissions()
    }

    fun checkPermissions(context: Context? = null) {
        refreshPermissions()
        context?.let { ctx ->
            if (_permissionStatus.value.isAllGranted) {
                com.pixelguard.applock.service.AppLockForegroundService.start(ctx)
            }
        }
    }

    @androidx.annotation.VisibleForTesting
    fun setPermissionStatusForTest(status: PermissionStatus) {
        isTestingPermissions = true
        _permissionStatus.value = status
    }
}
