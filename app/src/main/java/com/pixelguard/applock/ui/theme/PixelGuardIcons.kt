package com.pixelguard.applock.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.pixelguard.applock.R

/**
 * Material Symbols Rounded icon registry for Pixel Guard.
 *
 * Uses bundled vector drawables (`ic_ms_*`) downloaded from the official Material Symbols
 * Rounded set (both outlined `default` and active `fill1` weights), eliminating the large
 * legacy `material-icons-extended` artifact.
 */
object PixelGuardIcons {

    object Drawables {
        @DrawableRes val AccessibilityNew = R.drawable.ic_ms_accessibility_new
        @DrawableRes val AccountBalance = R.drawable.ic_ms_account_balance
        @DrawableRes val AccountBalanceFilled = R.drawable.ic_ms_account_balance_filled
        @DrawableRes val Add = R.drawable.ic_ms_add
        @DrawableRes val Apps = R.drawable.ic_ms_apps
        @DrawableRes val ArrowBack = R.drawable.ic_ms_arrow_back
        @DrawableRes val ArrowDropDown = R.drawable.ic_ms_arrow_drop_down
        @DrawableRes val Backspace = R.drawable.ic_ms_backspace
        @DrawableRes val BackspaceFilled = R.drawable.ic_ms_backspace_filled
        @DrawableRes val Bedtime = R.drawable.ic_ms_bedtime
        @DrawableRes val BedtimeFilled = R.drawable.ic_ms_bedtime_filled
        @DrawableRes val ChatBubble = R.drawable.ic_ms_chat_bubble
        @DrawableRes val ChatBubbleFilled = R.drawable.ic_ms_chat_bubble_filled
        @DrawableRes val Check = R.drawable.ic_ms_check
        @DrawableRes val CheckCircle = R.drawable.ic_ms_check_circle
        @DrawableRes val CheckCircleFilled = R.drawable.ic_ms_check_circle_filled
        @DrawableRes val Close = R.drawable.ic_ms_close
        @DrawableRes val Dashboard = R.drawable.ic_ms_dashboard
        @DrawableRes val DashboardFilled = R.drawable.ic_ms_dashboard_filled
        @DrawableRes val Delete = R.drawable.ic_ms_delete
        @DrawableRes val DeleteFilled = R.drawable.ic_ms_delete_filled
        @DrawableRes val DeleteSweep = R.drawable.ic_ms_delete_sweep
        @DrawableRes val DeleteSweepFilled = R.drawable.ic_ms_delete_sweep_filled
        @DrawableRes val Description = R.drawable.ic_ms_description
        @DrawableRes val DescriptionFilled = R.drawable.ic_ms_description_filled
        @DrawableRes val Encrypted = R.drawable.ic_ms_encrypted
        @DrawableRes val EncryptedFilled = R.drawable.ic_ms_encrypted_filled
        @DrawableRes val ExpandLess = R.drawable.ic_ms_expand_less
        @DrawableRes val ExpandMore = R.drawable.ic_ms_expand_more
        @DrawableRes val Fingerprint = R.drawable.ic_ms_fingerprint
        @DrawableRes val FitScreen = R.drawable.ic_ms_fit_screen
        @DrawableRes val HourglassTop = R.drawable.ic_ms_hourglass_top
        @DrawableRes val HourglassTopFilled = R.drawable.ic_ms_hourglass_top_filled
        @DrawableRes val Info = R.drawable.ic_ms_info
        @DrawableRes val InfoFilled = R.drawable.ic_ms_info_filled
        @DrawableRes val Key = R.drawable.ic_ms_key
        @DrawableRes val KeyFilled = R.drawable.ic_ms_key_filled
        @DrawableRes val Keyboard = R.drawable.ic_ms_keyboard
        @DrawableRes val Label = R.drawable.ic_ms_label
        @DrawableRes val LabelFilled = R.drawable.ic_ms_label_filled
        @DrawableRes val Layers = R.drawable.ic_ms_layers
        @DrawableRes val LayersFilled = R.drawable.ic_ms_layers_filled
        @DrawableRes val Lock = R.drawable.ic_ms_lock
        @DrawableRes val LockFilled = R.drawable.ic_ms_lock_filled
        @DrawableRes val LockOpen = R.drawable.ic_ms_lock_open
        @DrawableRes val LockOpenFilled = R.drawable.ic_ms_lock_open_filled
        @DrawableRes val MotionPhotosOn = R.drawable.ic_ms_motion_photos_on
        @DrawableRes val NoPhotography = R.drawable.ic_ms_no_photography
        @DrawableRes val NoPhotographyFilled = R.drawable.ic_ms_no_photography_filled
        @DrawableRes val Notifications = R.drawable.ic_ms_notifications
        @DrawableRes val NotificationsFilled = R.drawable.ic_ms_notifications_filled
        @DrawableRes val NotificationsActive = R.drawable.ic_ms_notifications_active
        @DrawableRes val NotificationsActiveFilled = R.drawable.ic_ms_notifications_active_filled
        @DrawableRes val Palette = R.drawable.ic_ms_palette
        @DrawableRes val PaletteFilled = R.drawable.ic_ms_palette_filled
        @DrawableRes val PhotoCamera = R.drawable.ic_ms_photo_camera
        @DrawableRes val PhotoCameraFilled = R.drawable.ic_ms_photo_camera_filled
        @DrawableRes val PhotoLibrary = R.drawable.ic_ms_photo_library
        @DrawableRes val PhotoLibraryFilled = R.drawable.ic_ms_photo_library_filled
        @DrawableRes val Refresh = R.drawable.ic_ms_refresh
        @DrawableRes val RestartAlt = R.drawable.ic_ms_restart_alt
        @DrawableRes val Schedule = R.drawable.ic_ms_schedule
        @DrawableRes val ScheduleFilled = R.drawable.ic_ms_schedule_filled
        @DrawableRes val Search = R.drawable.ic_ms_search
        @DrawableRes val Security = R.drawable.ic_ms_security
        @DrawableRes val SecurityFilled = R.drawable.ic_ms_security_filled
        @DrawableRes val Settings = R.drawable.ic_ms_settings
        @DrawableRes val SettingsFilled = R.drawable.ic_ms_settings_filled
        @DrawableRes val Shield = R.drawable.ic_ms_shield
        @DrawableRes val ShieldFilled = R.drawable.ic_ms_shield_filled
        @DrawableRes val Sort = R.drawable.ic_ms_sort
        @DrawableRes val Timer = R.drawable.ic_ms_timer
        @DrawableRes val TimerFilled = R.drawable.ic_ms_timer_filled
        @DrawableRes val Tune = R.drawable.ic_ms_tune
        @DrawableRes val VerifiedUser = R.drawable.ic_ms_verified_user
        @DrawableRes val VerifiedUserFilled = R.drawable.ic_ms_verified_user_filled
        @DrawableRes val Vibration = R.drawable.ic_ms_vibration
        @DrawableRes val VisibilityOff = R.drawable.ic_ms_visibility_off
        @DrawableRes val VisibilityOffFilled = R.drawable.ic_ms_visibility_off_filled
        @DrawableRes val Warning = R.drawable.ic_ms_warning
        @DrawableRes val WarningFilled = R.drawable.ic_ms_warning_filled
        @DrawableRes val ZoomIn = R.drawable.ic_ms_zoom_in
        @DrawableRes val ZoomOut = R.drawable.ic_ms_zoom_out
    }

    object Outlined {
        val AccountBalance: Painter @Composable get() = painterResource(Drawables.AccountBalance)
        val Add: Painter @Composable get() = painterResource(Drawables.Add)
        val Apps: Painter @Composable get() = painterResource(Drawables.Apps)
        val ArrowBack: Painter @Composable get() = painterResource(Drawables.ArrowBack)
        val ArrowDropDown: Painter @Composable get() = painterResource(Drawables.ArrowDropDown)
        val Backspace: Painter @Composable get() = painterResource(Drawables.Backspace)
        val Bedtime: Painter @Composable get() = painterResource(Drawables.Bedtime)
        val ChatBubble: Painter @Composable get() = painterResource(Drawables.ChatBubble)
        val Check: Painter @Composable get() = painterResource(Drawables.Check)
        val CheckCircle: Painter @Composable get() = painterResource(Drawables.CheckCircle)
        val Close: Painter @Composable get() = painterResource(Drawables.Close)
        val Dashboard: Painter @Composable get() = painterResource(Drawables.Dashboard)
        val Delete: Painter @Composable get() = painterResource(Drawables.Delete)
        val DeleteSweep: Painter @Composable get() = painterResource(Drawables.DeleteSweep)
        val Description: Painter @Composable get() = painterResource(Drawables.Description)
        val Encrypted: Painter @Composable get() = painterResource(Drawables.Encrypted)
        val ExpandLess: Painter @Composable get() = painterResource(Drawables.ExpandLess)
        val ExpandMore: Painter @Composable get() = painterResource(Drawables.ExpandMore)
        val Fingerprint: Painter @Composable get() = painterResource(Drawables.Fingerprint)
        val FitScreen: Painter @Composable get() = painterResource(Drawables.FitScreen)
        val HourglassTop: Painter @Composable get() = painterResource(Drawables.HourglassTop)
        val Info: Painter @Composable get() = painterResource(Drawables.Info)
        val Key: Painter @Composable get() = painterResource(Drawables.Key)
        val Keyboard: Painter @Composable get() = painterResource(Drawables.Keyboard)
        val Label: Painter @Composable get() = painterResource(Drawables.Label)
        val Layers: Painter @Composable get() = painterResource(Drawables.Layers)
        val Lock: Painter @Composable get() = painterResource(Drawables.Lock)
        val LockOpen: Painter @Composable get() = painterResource(Drawables.LockOpen)
        val MotionPhotosOn: Painter @Composable get() = painterResource(Drawables.MotionPhotosOn)
        val NoPhotography: Painter @Composable get() = painterResource(Drawables.NoPhotography)
        val Notifications: Painter @Composable get() = painterResource(Drawables.Notifications)
        val NotificationsActive: Painter @Composable get() = painterResource(Drawables.NotificationsActive)
        val Palette: Painter @Composable get() = painterResource(Drawables.Palette)
        val PhotoCamera: Painter @Composable get() = painterResource(Drawables.PhotoCamera)
        val PhotoLibrary: Painter @Composable get() = painterResource(Drawables.PhotoLibrary)
        val Refresh: Painter @Composable get() = painterResource(Drawables.Refresh)
        val RestartAlt: Painter @Composable get() = painterResource(Drawables.RestartAlt)
        val Schedule: Painter @Composable get() = painterResource(Drawables.Schedule)
        val Search: Painter @Composable get() = painterResource(Drawables.Search)
        val Security: Painter @Composable get() = painterResource(Drawables.Security)
        val Settings: Painter @Composable get() = painterResource(Drawables.Settings)
        val Shield: Painter @Composable get() = painterResource(Drawables.Shield)
        val Sort: Painter @Composable get() = painterResource(Drawables.Sort)
        val Timer: Painter @Composable get() = painterResource(Drawables.Timer)
        val Tune: Painter @Composable get() = painterResource(Drawables.Tune)
        val VerifiedUser: Painter @Composable get() = painterResource(Drawables.VerifiedUser)
        val Vibration: Painter @Composable get() = painterResource(Drawables.Vibration)
        val VisibilityOff: Painter @Composable get() = painterResource(Drawables.VisibilityOff)
        val Warning: Painter @Composable get() = painterResource(Drawables.Warning)
        val ZoomIn: Painter @Composable get() = painterResource(Drawables.ZoomIn)
        val ZoomOut: Painter @Composable get() = painterResource(Drawables.ZoomOut)
    }

    object Filled {
        val AccountBalance: Painter @Composable get() = painterResource(Drawables.AccountBalanceFilled)
        val Backspace: Painter @Composable get() = painterResource(Drawables.BackspaceFilled)
        val Bedtime: Painter @Composable get() = painterResource(Drawables.BedtimeFilled)
        val ChatBubble: Painter @Composable get() = painterResource(Drawables.ChatBubbleFilled)
        val CheckCircle: Painter @Composable get() = painterResource(Drawables.CheckCircleFilled)
        val Dashboard: Painter @Composable get() = painterResource(Drawables.DashboardFilled)
        val Delete: Painter @Composable get() = painterResource(Drawables.DeleteFilled)
        val DeleteSweep: Painter @Composable get() = painterResource(Drawables.DeleteSweepFilled)
        val Description: Painter @Composable get() = painterResource(Drawables.DescriptionFilled)
        val Encrypted: Painter @Composable get() = painterResource(Drawables.EncryptedFilled)
        val HourglassTop: Painter @Composable get() = painterResource(Drawables.HourglassTopFilled)
        val Info: Painter @Composable get() = painterResource(Drawables.InfoFilled)
        val Key: Painter @Composable get() = painterResource(Drawables.KeyFilled)
        val Label: Painter @Composable get() = painterResource(Drawables.LabelFilled)
        val Layers: Painter @Composable get() = painterResource(Drawables.LayersFilled)
        val Lock: Painter @Composable get() = painterResource(Drawables.LockFilled)
        val LockOpen: Painter @Composable get() = painterResource(Drawables.LockOpenFilled)
        val NoPhotography: Painter @Composable get() = painterResource(Drawables.NoPhotographyFilled)
        val Notifications: Painter @Composable get() = painterResource(Drawables.NotificationsFilled)
        val NotificationsActive: Painter @Composable get() = painterResource(Drawables.NotificationsActiveFilled)
        val Palette: Painter @Composable get() = painterResource(Drawables.PaletteFilled)
        val PhotoCamera: Painter @Composable get() = painterResource(Drawables.PhotoCameraFilled)
        val PhotoLibrary: Painter @Composable get() = painterResource(Drawables.PhotoLibraryFilled)
        val Schedule: Painter @Composable get() = painterResource(Drawables.ScheduleFilled)
        val Security: Painter @Composable get() = painterResource(Drawables.SecurityFilled)
        val Settings: Painter @Composable get() = painterResource(Drawables.SettingsFilled)
        val Shield: Painter @Composable get() = painterResource(Drawables.ShieldFilled)
        val Timer: Painter @Composable get() = painterResource(Drawables.TimerFilled)
        val VerifiedUser: Painter @Composable get() = painterResource(Drawables.VerifiedUserFilled)
        val VisibilityOff: Painter @Composable get() = painterResource(Drawables.VisibilityOffFilled)
        val Warning: Painter @Composable get() = painterResource(Drawables.WarningFilled)
    }
}
