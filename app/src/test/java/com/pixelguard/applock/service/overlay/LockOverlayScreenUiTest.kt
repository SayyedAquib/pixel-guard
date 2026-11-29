package com.pixelguard.applock.service.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.ui.theme.PixelAppLockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class LockOverlayScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun displaysTargetAppNameAndSecuredBadge() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Pixel Bank").assertExists()
        composeTestRule.onNodeWithText("Secured by Pixel Guard").assertExists()
        composeTestRule.onNodeWithText("Exit to Home").assertExists()
    }

    @Test
    fun clickingKeypadDigits_submitsOnSixthDigit() {
        var submittedPin: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPin = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        composeTestRule.onNodeWithText("4").performClick()
        composeTestRule.onNodeWithText("5").performClick()
        assertThat(submittedPin).isNull()

        composeTestRule.onNodeWithText("6").performClick()
        assertThat(submittedPin).isEqualTo("123456")
    }

    @Test
    fun backspaceButton_removesLastDigitBeforeSubmitting() {
        var submittedPin: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPin = it },
                    onExitToHome = {}
                )
            }
        }

        // Type "1", "2"
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()

        // Delete "2"
        composeTestRule.onNodeWithContentDescription("Delete").performClick()

        // Type "9", "8", "7", "6", "5" -> Should result in "198765"
        composeTestRule.onNodeWithText("9").performClick()
        composeTestRule.onNodeWithText("8").performClick()
        composeTestRule.onNodeWithText("7").performClick()
        composeTestRule.onNodeWithText("6").performClick()
        composeTestRule.onNodeWithText("5").performClick()

        assertThat(submittedPin).isEqualTo("198765")
    }

    @Test
    fun lockedOutState_displaysCountdownBannerAndDisablesKeypad() {
        var submittedPin: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockoutSecondsProvider = { 30 },
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPin = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Locked out. Try again in 30s").assertIsDisplayed()

        // Clicks should not register when disabled
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        composeTestRule.onNodeWithText("4").performClick()

        assertThat(submittedPin).isNull()
    }

    @Test
    fun preLockoutWarning_displaysCautionBadgeWhenTwoAttemptsRemain() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockoutSecondsProvider = { 0 },
                    attemptsUntilLockoutProvider = { 2 },
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("2 attempts remaining before 30s lockout").assertIsDisplayed()
    }

    @Test
    fun cancelToHomeButton_callsOnExitCallback() {
        var exitCalled = false

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = { exitCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Exit to Home").performClick()
        assertThat(exitCalled).isTrue()
    }

    @Test
    fun decoyCrashMode_displaysCrashDialogAndCloseAppButton() {
        var exitCalled = false

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = true,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = { exitCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Pixel Bank keeps stopping").assertExists()
        composeTestRule.onNodeWithText("Close app").performClick()
        assertThat(exitCalled).isTrue()
    }

    @Test
    fun decoyCrashMode_sendFeedbackButtonExitsToHome() {
        var exitCalled = false

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = true,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = { exitCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Send feedback").performClick()
        assertThat(exitCalled).isTrue()
    }

    @Test
    fun biometricButton_callsUnlockSuccess() {
        var unlockSuccessCalled = false

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = true,
                    onUnlockSuccess = { unlockSuccessCalled = true },
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Pixel Biometrics").performClick()
        assertThat(unlockSuccessCalled).isTrue()
    }

    @Test
    fun scrambledKeypad_rendersAllTenDigits() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    isScramblePinEnabled = true,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        for (digit in 0..9) {
            composeTestRule.onNodeWithText(digit.toString()).assertExists()
        }
    }

    @Test
    fun unlockSuccessAndVerifying_neverDisplaysLockoutBanner() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    verificationState = LockVerificationState.Success,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockoutSecondsProvider = { 0 },
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Locked out. Try again in 0s").assertDoesNotExist()
        composeTestRule.onNodeWithText("Locked out. Try again in 30s").assertDoesNotExist()
    }

    @Test
    fun decoyCrash_whenPreferenceLoadsAfterInitialComposition_activatesDecoyDialog() {
        val isDecoyState = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = isDecoyState.value,
                    isBiometricEnabled = false,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Pixel Bank keeps stopping").assertDoesNotExist()

        composeTestRule.runOnIdle {
            isDecoyState.value = true
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Pixel Bank keeps stopping").assertIsDisplayed()
    }

    @Test
    fun extendedLockout_300s_rendersCountdownBanner() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockoutSecondsProvider = { 300 },
                    lockoutTotalSecondsProvider = { 300 },
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Locked out. Try again in 300s").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.TouchInjectionScope.swipePatternNodes(vararg nodes: Int) {
        fun center(node: Int): Offset {
            val ratios = floatArrayOf(0.14f, 0.50f, 0.86f)
            return Offset(width * ratios[node % 3], height * ratios[node / 3])
        }
        down(center(nodes.first()))
        for (i in 1 until nodes.size) {
            moveTo(center(nodes[i]))
        }
        up()
    }

    @Test
    fun patternLock_submitsEncodedPatternOnFourOrMoreNodes() {
        var submittedPattern: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockType = LockType.PATTERN,
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPattern = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Draw your pattern to unlock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pattern_lock_grid").performTouchInput {
            swipePatternNodes(0, 1, 2, 5)
        }

        assertThat(submittedPattern).isEqualTo("0125")
    }

    @Test
    fun patternLock_shortDragUnderFourNodes_ignoresSubmissionAndShowsNotice() {
        var submittedPattern: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockType = LockType.PATTERN,
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPattern = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("pattern_lock_grid").performTouchInput {
            swipePatternNodes(0, 1)
        }

        assertThat(submittedPattern).isNull()
        composeTestRule.onNodeWithText("Connect at least 4 dots").assertIsDisplayed()
    }

    @Test
    fun patternLock_lockedOut_disablesSwipeSubmission() {
        var submittedPattern: String? = null

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = false,
                    lockType = LockType.PATTERN,
                    lockoutSecondsProvider = { 30 },
                    onUnlockSuccess = {},
                    onPinSubmitted = { submittedPattern = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Locked out. Try again in 30s").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pattern_lock_grid").performTouchInput {
            swipePatternNodes(0, 1, 2, 5)
        }

        assertThat(submittedPattern).isNull()
    }

    @Test
    fun patternLock_hidePathAndBiometric_submitsAndTriggersBiometric() {
        var submittedPattern: String? = null
        var bioCalled = false

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = true,
                    lockType = LockType.PATTERN,
                    isHidePatternPathEnabled = true,
                    onUnlockSuccess = { bioCalled = true },
                    onPinSubmitted = { submittedPattern = it },
                    onExitToHome = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Pixel Biometrics").performClick()
        assertThat(bioCalled).isTrue()

        composeTestRule.onNodeWithTag("pattern_lock_grid").performTouchInput {
            swipePatternNodes(0, 8, 7) // 0->8 auto-connects 4, yielding 0487
        }
        assertThat(submittedPattern).isEqualTo("0487")
    }

    @Test
    fun forgotCredentialAction_whenPinProvided_showsForgotPasscodeAndInvokesCallback() {
        var forgotClicks = 0

        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.applock",
                    targetAppName = "Pixel Guard",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = true,
                    lockType = LockType.PIN,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {},
                    onForgotCredential = { forgotClicks++ }
                )
            }
        }

        composeTestRule.onNodeWithText("Forgot Passcode?").assertIsDisplayed().performClick()
        assertThat(forgotClicks).isEqualTo(1)
    }

    @Test
    fun forgotCredentialAction_whenPatternAndLockedOut_isDisplayedButDisabled() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.applock",
                    targetAppName = "Pixel Guard",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = true,
                    lockType = LockType.PATTERN,
                    lockoutSecondsProvider = { 25 },
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {},
                    onForgotCredential = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Forgot Pattern?").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun forgotCredentialAction_whenNull_isHidden() {
        composeTestRule.setContent {
            PixelAppLockTheme {
                LockOverlayScreen(
                    targetPackage = "com.pixelguard.bank",
                    targetAppName = "Pixel Bank",
                    targetIcon = null,
                    isDecoyEnabled = false,
                    isBiometricEnabled = true,
                    lockType = LockType.PIN,
                    onUnlockSuccess = {},
                    onPinSubmitted = {},
                    onExitToHome = {},
                    onForgotCredential = null
                )
            }
        }

        composeTestRule.onNodeWithText("Forgot Passcode?").assertDoesNotExist()
        composeTestRule.onNodeWithText("Forgot Pattern?").assertDoesNotExist()
    }

    @Test
    fun patternMode_compactViewport_footerButtonsRemainScrollableAndClickable() {
        var forgotClicks = 0

        composeTestRule.setContent {
            PixelAppLockTheme {
                Box(modifier = Modifier.height(520.dp)) {
                    LockOverlayScreen(
                        targetPackage = "com.pixelguard.applock",
                        targetAppName = "Google Authenticator Plus",
                        targetIcon = null,
                        isDecoyEnabled = false,
                        isBiometricEnabled = true,
                        lockType = LockType.PATTERN,
                        onUnlockSuccess = {},
                        onPinSubmitted = {},
                        onExitToHome = {},
                        onForgotCredential = { forgotClicks++ }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Forgot Pattern?").performScrollTo().performClick()
        assertThat(forgotClicks).isEqualTo(1)
    }

    @Test
    fun resolveAppBrandColor_boostsDarkSampledColorAndDoesNotMatchArbitraryDotX() {
        val defaultColor = Color(0xFFA8C7FA)
        val bitmap = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.rgb(18, 35, 92))

        val resolved = resolveAppBrandColor(
            packageName = "com.example.xmlviewer",
            iconBitmap = bitmap,
            iconDrawable = null,
            defaultColor = defaultColor
        )

        val lum = 0.2126f * resolved.red + 0.7152f * resolved.green + 0.0722f * resolved.blue
        assertThat(resolved).isNotEqualTo(Color(0xFF1DA1F2))
        assertThat(lum).isAtLeast(0.28f)
    }
}
