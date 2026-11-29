package com.pixelguard.applock.ui.onboarding

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.google.common.truth.Truth.assertThat
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.data.repository.FakeAppLockRepository
import com.pixelguard.applock.ui.main.MainViewModel
import com.pixelguard.applock.ui.main.PermissionStatus
import com.pixelguard.applock.ui.theme.PixelAppLockTheme
import com.pixelguard.applock.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-420dpi")
class OnboardingScreenUiTest {

    @get:Rule(order = 0)
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule(order = 1)
    val composeTestRule = createComposeRule()

    private lateinit var fakeRepository: FakeAppLockRepository
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        fakeRepository = FakeAppLockRepository(initialHasPin = false)
        viewModel = MainViewModel(fakeRepository)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun initialState_displaysPermissionCardsAndRequiredBadges() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = false,
                hasUsagePermission = false,
                hasNotificationPermission = false
            )
        )

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Welcome to Pixel Guard").assertExists()
        composeTestRule.onNodeWithText("Display Over Other Apps").assertExists()
        composeTestRule.onNodeWithText("App Detection").assertExists()
        composeTestRule.onNodeWithText("Hide Notification Details").assertExists()
        composeTestRule.onNodeWithText("Turn On App Detection").assertExists()
    }

    @Test
    fun whenPermissionsGranted_andNoPin_showsCreateMasterPinCard() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Step 2: Create Passcode").assertExists()
        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").assertExists()
        composeTestRule.onNodeWithText("Confirm 6-Digit Passcode").assertExists()
        composeTestRule.onNodeWithText("Save Passcode & Finish").assertExists()
    }

    @Test
    fun pinCreation_buttonDisabledUntilBothFieldsHaveSixDigits() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        val submitButton = composeTestRule.onNodeWithText("Save Passcode & Finish")
        submitButton.assertExists()
        submitButton.assertIsNotEnabled()

        // Type only 4 digits in first field
        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").performScrollTo().performTextInput("8392")
        submitButton.assertIsNotEnabled()

        // Complete first field with 6 digits, but confirm is empty
        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").performScrollTo().performTextInput("01")
        submitButton.assertIsNotEnabled()

        // Type 6 digits in confirm
        composeTestRule.onNodeWithText("Confirm 6-Digit Passcode").performScrollTo().performTextInput("839201")
        submitButton.assertIsEnabled()
    }

    @Test
    fun pinMismatch_displaysErrorMessage() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").performScrollTo().performTextInput("839201")
        composeTestRule.onNodeWithText("Confirm 6-Digit Passcode").performScrollTo().performTextInput("839209")

        composeTestRule.onNodeWithText("Save Passcode & Finish").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Passcodes do not match").assertExists()
        assertThat(fakeRepository.storedPin).isNull()
    }

    @Test
    fun weakPin_displaysErrorMessage() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").performScrollTo().performTextInput("123456")
        composeTestRule.onNodeWithText("Confirm 6-Digit Passcode").performScrollTo().performTextInput("123456")

        composeTestRule.onNodeWithText("Save Passcode & Finish").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Passcode is too simple. Avoid repetitive or sequential digits.").assertExists()
        assertThat(fakeRepository.storedPin).isNull()
    }

    @Test
    fun pinMatch_showsRecoveryKeyDialogAndCompletesOnConfirmation() {
        var onCompleteCalled = false
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = { onCompleteCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Enter 6-Digit Passcode").performScrollTo().performTextInput("839201")
        composeTestRule.onNodeWithText("Confirm 6-Digit Passcode").performScrollTo().performTextInput("839201")

        composeTestRule.onNodeWithText("Save Passcode & Finish").performScrollTo().performClick()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        // Assert Recovery Key Dialog is visible
        composeTestRule.onNodeWithText("Save Master Recovery Key").assertExists()
        composeTestRule.onNodeWithText("Copy Recovery Key").assertExists()

        // Confirm having saved key
        composeTestRule.onNodeWithText("I Have Saved My Recovery Key").performClick()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertThat(fakeRepository.storedPin).isEqualTo("839201")
        assertThat(onCompleteCalled).isTrue()
    }

    @Test
    fun skipOptionalNotificationPermission_clickingLaterHidesLaterButton() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = false,
                hasAccessibilityPermission = false,
                hasNotificationPermission = false
            )
        )

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        val laterButton = composeTestRule.onNodeWithText("Later")
        laterButton.assertExists()
        laterButton.performClick()

        // After skipping, "Later" is replaced with an outlined "Enable" button
        composeTestRule.onNodeWithText("Later").assertDoesNotExist()
    }

    @Test
    fun whenAllPermissionsGranted_andPinAlreadyConfigured_displaysGetStartedButton() {
        var onCompleteCalled = false
        viewModel.setMasterPin("839201")
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = { onCompleteCalled = true }
                )
            }
        }

        val continueBtn = composeTestRule.onNodeWithText("Get Started")
        continueBtn.assertExists()
        continueBtn.performClick()
        assertThat(onCompleteCalled).isTrue()
    }

    @Test
    fun whenAccessibilityPermissionNotGranted_displaysTurnOnAppDetection() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = false,
                hasUsagePermission = false,
                hasNotificationPermission = false
            )
        )

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Turn On App Detection").assertExists()
    }

    @Test
    fun grantRequiredPermissionsButton_isEnabledAndClickable() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = false,
                hasUsagePermission = false,
                hasNotificationPermission = false
            )
        )

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        val button = composeTestRule.onNodeWithText("Turn On App Detection")
        button.assertExists()
        button.assertIsEnabled()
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
    fun patternSetup_switchToPattern_drawsConfirmsAndSaves() {
        var onCompleteCalled = false
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = { onCompleteCalled = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Pattern").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Step 2: Create Pattern").assertExists()
        composeTestRule.onNodeWithText("Draw an unlock pattern (at least 4 dots)").assertExists()

        val saveBtn = composeTestRule.onNodeWithText("Save Pattern & Finish")
        saveBtn.assertIsNotEnabled()

        composeTestRule.onNodeWithTag("pattern_lock_grid").performScrollTo().performTouchInput {
            swipePatternNodes(0, 1, 2, 5)
        }
        composeTestRule.onNodeWithText("Draw your pattern again to confirm").assertExists()

        composeTestRule.onNodeWithTag("pattern_lock_grid").performScrollTo().performTouchInput {
            swipePatternNodes(0, 1, 2, 5)
        }
        composeTestRule.onNodeWithText("Pattern confirmed").assertExists()
        saveBtn.assertIsEnabled()
        saveBtn.performScrollTo().performClick()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertThat(viewModel.preferences.value.lockType).isEqualTo(LockType.PATTERN)
        assertThat(fakeRepository.storedPin).isEqualTo("0125")

        composeTestRule.onNodeWithText("Save Master Recovery Key").assertExists()
        composeTestRule.onNodeWithText("I Have Saved My Recovery Key").performClick()
        assertThat(onCompleteCalled).isTrue()
    }

    @Test
    fun patternSetup_mismatchShowsErrorAndRedrawResets() {
        viewModel.setPermissionStatusForTest(
            PermissionStatus(
                hasOverlayPermission = true,
                hasUsagePermission = true,
                hasNotificationPermission = false
            )
        )
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        composeTestRule.setContent {
            PixelAppLockTheme {
                OnboardingScreen(
                    viewModel = viewModel,
                    onComplete = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Pattern").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("pattern_lock_grid").performScrollTo().performTouchInput {
            swipePatternNodes(0, 1, 2, 5)
        }
        composeTestRule.onNodeWithTag("pattern_lock_grid").performScrollTo().performTouchInput {
            swipePatternNodes(0, 3, 6, 7)
        }

        composeTestRule.onNodeWithText("Patterns do not match. Try again.").assertExists()
        composeTestRule.onNodeWithText("Redraw").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Draw an unlock pattern (at least 4 dots)").assertExists()
    }
}
