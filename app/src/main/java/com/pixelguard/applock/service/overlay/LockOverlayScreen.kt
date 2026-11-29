package com.pixelguard.applock.service.overlay

import android.graphics.drawable.Drawable
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import com.pixelguard.applock.ui.theme.DarkSemanticColors
import com.pixelguard.applock.ui.theme.LocalSemanticColors
import com.pixelguard.applock.ui.theme.PixelBackgroundDark
import com.pixelguard.applock.ui.theme.PixelErrorDark
import com.pixelguard.applock.ui.theme.PixelExpressiveShapes
import com.pixelguard.applock.ui.theme.PixelGuardIcons
import com.pixelguard.applock.ui.theme.PixelGuardShapes
import com.pixelguard.applock.ui.theme.PixelOledBlack
import com.pixelguard.applock.ui.theme.PixelOnPrimaryLight
import com.pixelguard.applock.ui.theme.PixelOnSurfaceDark
import com.pixelguard.applock.ui.theme.PixelOnSurfaceVariantDark
import com.pixelguard.applock.ui.theme.PixelOutlineDark
import com.pixelguard.applock.ui.theme.PixelOutlineVariantDark
import com.pixelguard.applock.ui.theme.PixelPrimaryDark
import com.pixelguard.applock.ui.theme.PixelSurfaceContainerHigh
import com.pixelguard.applock.ui.theme.PixelSurfaceContainerLowest
import com.pixelguard.applock.ui.theme.Typography
import com.pixelguard.applock.ui.theme.semanticColors
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.pixelguard.applock.R
import androidx.core.graphics.drawable.toBitmap
import com.pixelguard.applock.data.model.LockType
import com.pixelguard.applock.ui.common.HapticManager
import com.pixelguard.applock.ui.common.PatternLockGrid
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class LockVerificationState {
    Idle,
    Verifying,
    Success,
    Failed
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun LockOverlayScreen(
    targetPackage: String,
    targetAppName: String,
    targetIcon: Drawable? = null,
    targetIconBitmap: android.graphics.Bitmap? = null,
    verificationState: LockVerificationState = LockVerificationState.Idle,
    isDecoyEnabled: Boolean,
    isBiometricEnabled: Boolean,
    isHapticsEnabled: Boolean = true,
    isAnimationsEnabled: Boolean = true,
    isDynamicThemingEnabled: Boolean = true,
    isScramblePinEnabled: Boolean = false,
    lockType: LockType = LockType.PIN,
    isHidePatternPathEnabled: Boolean = false,
    lockoutSecondsProvider: () -> Int = { 0 },
    lockoutTotalSecondsProvider: () -> Int = { 0 },
    attemptsUntilLockoutProvider: () -> Int = { 5 },
    onUnlockSuccess: () -> Unit,
    onPinSubmitted: (String) -> Unit,
    onExitToHome: () -> Unit,
    onForgotCredential: (() -> Unit)? = null
) {
    var decoyDismissed by remember { mutableStateOf(false) }
    val showDecoy = isDecoyEnabled && !decoyDismissed
    var pinInput by remember { mutableStateOf("") }
    var scrambleKey by remember { mutableStateOf(0) }
    var patternResetKey by remember { mutableStateOf(0) }
    var patternFeedbackMsg by remember { mutableStateOf<String?>(null) }
    var isPatternErrorVisible by remember { mutableStateOf(false) }
    var currentLockout by remember { mutableStateOf(lockoutSecondsProvider()) }
    var attemptsUntilLockout by remember { mutableStateOf(attemptsUntilLockoutProvider()) }
    val lockoutVersion by com.pixelguard.applock.domain.usecase.SessionManager.lockoutVersion.collectAsState()
    LaunchedEffect(lockoutVersion) {
        currentLockout = lockoutSecondsProvider()
        attemptsUntilLockout = attemptsUntilLockoutProvider()
    }
    var localState by remember { mutableStateOf<LockVerificationState?>(null) }
    val effectiveVerificationState = localState ?: verificationState
    val isUnlocked = effectiveVerificationState == LockVerificationState.Success
    val isVerifying = effectiveVerificationState == LockVerificationState.Verifying
    val isKeypadDisabled = currentLockout > 0 || isVerifying || isUnlocked
    val shakeOffset = remember { Animatable(0f) }
    val dotErrorAnim = remember { Animatable(0f) }
    val dotFadeAnim = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val hapticManager = remember(context) { HapticManager(context) }
    val wrongPatternMsg = stringResource(R.string.lock_pattern_wrong)
    val tooShortPatternMsg = stringResource(R.string.lock_pattern_too_short)

    LaunchedEffect(lockType) {
        pinInput = ""
        patternFeedbackMsg = null
        isPatternErrorVisible = false
        patternResetKey++
    }

    LaunchedEffect(currentLockout) {
        while (currentLockout > 0) {
            delay(1000L)
            currentLockout = lockoutSecondsProvider()
            attemptsUntilLockout = attemptsUntilLockoutProvider()
        }
    }

    LaunchedEffect(verificationState) {
        localState = null
        when (verificationState) {
            LockVerificationState.Verifying -> {}
            LockVerificationState.Success -> {
                currentLockout = 0
                pinInput = ""
                patternFeedbackMsg = null
                isPatternErrorVisible = false
            }
            LockVerificationState.Failed -> {
                val lockout = lockoutSecondsProvider()
                currentLockout = lockout
                attemptsUntilLockout = attemptsUntilLockoutProvider()
                if (lockType == LockType.PATTERN) {
                    isPatternErrorVisible = true
                    patternFeedbackMsg = wrongPatternMsg
                    if (isAnimationsEnabled) {
                        shakeOffset.animateTo(22f, tween(45))
                        shakeOffset.animateTo(-22f, tween(45))
                        shakeOffset.animateTo(14f, tween(45))
                        shakeOffset.animateTo(-14f, tween(45))
                        shakeOffset.animateTo(0f, tween(45))
                        delay(120L)
                    } else {
                        delay(200L)
                    }
                    isPatternErrorVisible = false
                    patternResetKey++
                } else {
                    if (isAnimationsEnabled) {
                        launch { dotErrorAnim.animateTo(1f, tween(60)) }
                        shakeOffset.animateTo(22f, tween(45))
                        shakeOffset.animateTo(-22f, tween(45))
                        shakeOffset.animateTo(14f, tween(45))
                        shakeOffset.animateTo(-14f, tween(45))
                        shakeOffset.animateTo(0f, tween(45))
                        dotFadeAnim.animateTo(0f, tween(120))
                    }
                    pinInput = ""
                    if (isScramblePinEnabled) {
                        scrambleKey++
                    }
                    dotErrorAnim.snapTo(0f)
                    dotFadeAnim.snapTo(1f)
                }
            }
            LockVerificationState.Idle -> {}
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "biometric_pulse")
    val pulseScale by if (isAnimationsEnabled) {
        infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        remember { mutableStateOf(1f) }
    }
    val pulseAlpha by if (isAnimationsEnabled) {
        infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
    } else {
        remember { mutableStateOf(0.3f) }
    }

    val defaultPrimary = PixelPrimaryDark
    val brandColor = remember(targetPackage, targetIconBitmap, targetIcon, defaultPrimary, isDynamicThemingEnabled) {
        if (isDynamicThemingEnabled) {
            resolveAppBrandColor(targetPackage, targetIconBitmap, targetIcon, defaultPrimary)
        } else {
            defaultPrimary
        }
    }

    val overlayColorScheme = remember(brandColor) {
        val lum = (0.2126f * brandColor.red + 0.7152f * brandColor.green + 0.0722f * brandColor.blue)
        val onPrimaryColor = if (lum > 0.45f) PixelOledBlack else PixelOnPrimaryLight
        darkColorScheme(
            primary = brandColor,
            onPrimary = onPrimaryColor,
            surface = PixelBackgroundDark,
            onSurface = PixelOnSurfaceDark,
            surfaceVariant = PixelSurfaceContainerHigh,
            onSurfaceVariant = PixelOnSurfaceVariantDark,
            outline = PixelOutlineDark,
            outlineVariant = PixelOutlineVariantDark,
            error = PixelErrorDark
        )
    }

    CompositionLocalProvider(
        LocalSemanticColors provides DarkSemanticColors,
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration
    ) {
        MaterialExpressiveTheme(
            colorScheme = overlayColorScheme,
            motionScheme = if (isAnimationsEnabled) MotionScheme.expressive() else MotionScheme.standard(),
            shapes = PixelGuardShapes,
            typography = Typography
        ) {
        val backgroundBrush = remember(brandColor) {
            Brush.verticalGradient(
                0.0f to brandColor.copy(alpha = 0.18f),
                0.28f to PixelSurfaceContainerLowest,
                1.0f to PixelOledBlack
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            // Real-time Hardware-Accelerated Frosted Glass Backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(24.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                brandColor.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            radius = 700f
                        )
                    )
            )
        if (showDecoy) {
            // Decoy Fake Crash Dialog
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onLongPress = {
                                    decoyDismissed = true // Secret unlock gesture: Long press dialog
                                }
                            )
                        },
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = PixelGuardIcons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.lock_decoy_keeps_stopping, targetAppName),
                                style = MaterialTheme.typography.titleMediumEmphasized
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.lock_decoy_body, targetAppName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onExitToHome,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text(text = stringResource(R.string.lock_decoy_send_feedback))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onExitToHome,
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text(
                                    text = stringResource(R.string.lock_decoy_close_app),
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Real Modern App Lock Interface (Frosted Glass & Ambient Biometrics)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                // Header & Target App Info
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    val successColor = MaterialTheme.semanticColors.success
                    val auraColor = if (isUnlocked) successColor else brandColor
                    // Dynamic Ambient Aura with Radial Glow & Pulse
                    Box(contentAlignment = Alignment.Center) {
                        // Ambient Radial Glow
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            auraColor.copy(alpha = 0.40f * pulseAlpha),
                                            auraColor.copy(alpha = 0.12f * pulseAlpha),
                                            Color.Transparent
                                        ),
                                        radius = 200f
                                    ),
                                    shape = CircleShape
                                )
                        )

                        if (isAnimationsEnabled) {
                            // Outer glowing ring
                            Box(
                                modifier = Modifier
                                    .size((92 * pulseScale).dp)
                                    .clip(CircleShape)
                                    .background(auraColor.copy(alpha = pulseAlpha * 0.24f))
                            )
                            // Inner glowing ring
                            Box(
                                modifier = Modifier
                                    .size((80 * pulseScale).dp)
                                    .clip(CircleShape)
                                    .background(auraColor.copy(alpha = pulseAlpha * 0.38f))
                            )
                        }

                        val unlockBurstScale by animateFloatAsState(
                            targetValue = if (isUnlocked) 1.25f else 1.0f,
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            label = "unlock_burst_scale"
                        )

                        // Center Lock / App Icon with Expressive MaterialShapes morph
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .graphicsLayer {
                                    scaleX = unlockBurstScale
                                    scaleY = unlockBurstScale
                                }
                                .clip(
                                    if (isUnlocked) PixelExpressiveShapes.shieldSoftBurstShape()
                                    else PixelExpressiveShapes.securityCrestShape()
                                )
                                .background((if (isUnlocked) successColor else brandColor).copy(alpha = if (isUnlocked) 0.35f else 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isUnlocked) {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Check,
                                    contentDescription = stringResource(R.string.lock_unlocked_cd),
                                    tint = successColor,
                                    modifier = Modifier.size(38.dp)
                                )
                            } else if (targetIconBitmap != null || targetIcon != null) {
                                val bitmap = targetIconBitmap ?: remember(targetIcon) {
                                    try {
                                        targetIcon?.toBitmap(120, 120)
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = targetAppName,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                } else {
                                    Icon(
                                        painter = PixelGuardIcons.Filled.Lock,
                                        contentDescription = null,
                                        tint = brandColor,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Lock,
                                    contentDescription = null,
                                    tint = brandColor,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = targetAppName,
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isVerifying) {
                            LoadingIndicator(
                                polygons = PixelExpressiveShapes.LoadingPolygons,
                                color = brandColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.lock_shield_badge),
                            style = MaterialTheme.typography.bodySmallEmphasized,
                            color = brandColor
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    if (currentLockout > 0) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.lock_lockout_banner, currentLockout),
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val reportedTotal = lockoutTotalSecondsProvider()
                            val maxPenalty = remember(reportedTotal, currentLockout > 0) {
                                when {
                                    reportedTotal > 0 -> reportedTotal.toFloat()
                                    currentLockout > 60 -> 300f
                                    currentLockout > 30 -> 60f
                                    else -> 30f
                                }
                            }
                            val progress = (currentLockout.toFloat() / maxPenalty).coerceIn(0f, 1f)
                            LinearWavyProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.width(190.dp),
                                color = MaterialTheme.colorScheme.error,
                                trackColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                amplitude = if (isAnimationsEnabled) {
                                    WavyProgressIndicatorDefaults.indicatorAmplitude
                                } else {
                                    { 0f }
                                }
                            )
                        }
                    } else {
                        if (attemptsUntilLockout in 1..2) {
                            Row(
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.lock_attempts_warning, attemptsUntilLockout, 30),
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (lockType == LockType.PIN) {
                            // PIN Dots with Shake, Error Morph and Spring-Loaded Bounce & Liquid Ripple
                            val errorRed = MaterialTheme.colorScheme.error
                            val activeDotColor = lerp(brandColor, errorRed, dotErrorAnim.value)
                            val activeAlpha = dotFadeAnim.value

                            Row(
                                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(6) { index ->
                                    val isFilled = index < pinInput.length
                                    val dotScale by animateFloatAsState(
                                        targetValue = if (isFilled) 1.25f else 1.0f,
                                        animationSpec = if (isAnimationsEnabled) {
                                            MaterialTheme.motionScheme.defaultSpatialSpec()
                                        } else {
                                            snap()
                                        },
                                        label = "pin_dot_bounce_$index"
                                    )
                                    val rippleScale by animateFloatAsState(
                                        targetValue = if (isFilled) 1.6f else 1.0f,
                                        animationSpec = if (isAnimationsEnabled) MaterialTheme.motionScheme.slowSpatialSpec() else snap(),
                                        label = "pin_dot_ripple_$index"
                                    )

                                    Box(
                                        modifier = Modifier.size(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isFilled && isAnimationsEnabled) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .graphicsLayer {
                                                        scaleX = rippleScale
                                                        scaleY = rippleScale
                                                        alpha = (0.35f * activeAlpha).coerceIn(0f, 1f)
                                                    }
                                                    .clip(CircleShape)
                                                    .background(activeDotColor)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer {
                                                    scaleX = dotScale
                                                    scaleY = dotScale
                                                    alpha = activeAlpha
                                                }
                                                .clip(CircleShape)
                                                .background(
                                                    if (isFilled) activeDotColor
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f * activeAlpha)
                                                )
                                                .then(
                                                    if (!isFilled) Modifier.border(1.dp, activeDotColor.copy(alpha = 0.4f * activeAlpha), CircleShape)
                                                    else Modifier
                                                )
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = patternFeedbackMsg ?: stringResource(R.string.lock_pattern_prompt),
                                style = MaterialTheme.typography.bodyMediumEmphasized,
                                color = if (patternFeedbackMsg != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (lockType == LockType.PIN) {
                // Glassmorphic Numeric Keypad with Elastic Shape-Morphing
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val digits = remember(isScramblePinEnabled, scrambleKey) {
                        if (isScramblePinEnabled) {
                            listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9").shuffled()
                        } else {
                            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                        }
                    }

                    val rows = listOf(
                        listOf(digits[0], digits[1], digits[2]),
                        listOf(digits[3], digits[4], digits[5]),
                        listOf(digits[6], digits[7], digits[8]),
                        listOf("bio", digits[9], "del")
                    )

                    for (row in rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (item in row) {
                                when (item) {
                                    "bio" -> {
                                        val bioInteraction = remember { MutableInteractionSource() }
                                        val isBioPressed by bioInteraction.collectIsPressedAsState()
                                        val bioScale by animateFloatAsState(
                                            targetValue = if (isBioPressed && isAnimationsEnabled) 0.88f else 1.0f,
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                            label = "bio_scale"
                                        )

                                        FilledTonalIconButton(
                                            onClick = {
                                                if (isBiometricEnabled && !isKeypadDisabled) {
                                                    hapticManager.tapClick(isHapticsEnabled)
                                                    onUnlockSuccess()
                                                }
                                            },
                                            enabled = isBiometricEnabled && !isKeypadDisabled,
                                            interactionSource = bioInteraction,
                                            shapes = IconButtonDefaults.shapes(
                                                shape = CircleShape,
                                                pressedShape = MaterialTheme.shapes.large
                                            ),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = if (isBiometricEnabled) {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(
                                                        alpha = if (isKeypadDisabled) 0.18f else if (isBioPressed) 0.65f else 0.42f
                                                    )
                                                } else Color.Transparent,
                                                disabledContainerColor = Color.Transparent
                                            ),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .graphicsLayer {
                                                    scaleX = bioScale
                                                    scaleY = bioScale
                                                }
                                        ) {
                                            if (isBiometricEnabled) {
                                                Icon(
                                                    painter = PixelGuardIcons.Outlined.Fingerprint,
                                                    contentDescription = stringResource(R.string.lock_biometrics_cd),
                                                    tint = brandColor,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                        }
                                    }
                                    "del" -> {
                                        val delInteraction = remember { MutableInteractionSource() }
                                        val isDelPressed by delInteraction.collectIsPressedAsState()
                                        val delScale by animateFloatAsState(
                                            targetValue = if (isDelPressed && isAnimationsEnabled) 0.88f else 1.0f,
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                            label = "del_scale"
                                        )

                                        val deleteDesc = stringResource(R.string.common_delete)
                                        FilledTonalIconButton(
                                            onClick = {
                                                if (isKeypadDisabled) {
                                                    hapticManager.authFailed(isHapticsEnabled)
                                                    return@FilledTonalIconButton
                                                }
                                                hapticManager.tapClick(isHapticsEnabled)
                                                if (pinInput.isNotEmpty()) {
                                                    pinInput = pinInput.dropLast(1)
                                                }
                                            },
                                            enabled = !isKeypadDisabled,
                                            interactionSource = delInteraction,
                                            shapes = IconButtonDefaults.shapes(
                                                shape = CircleShape,
                                                pressedShape = MaterialTheme.shapes.large
                                            ),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                                    alpha = if (isKeypadDisabled) 0.18f else if (isDelPressed) 0.65f else 0.45f
                                                ),
                                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                                            ),
                                            modifier = Modifier
                                                .semantics { contentDescription = deleteDesc }
                                                .size(72.dp)
                                                .graphicsLayer {
                                                    scaleX = delScale
                                                    scaleY = delScale
                                                }
                                        ) {
                                            Icon(
                                                painter = PixelGuardIcons.Outlined.Backspace,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isKeypadDisabled) 0.35f else 1f),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        val digitInteraction = remember { MutableInteractionSource() }
                                        val isDigitPressed by digitInteraction.collectIsPressedAsState()
                                        val digitScale by animateFloatAsState(
                                            targetValue = if (isDigitPressed && isAnimationsEnabled) 0.88f else 1.0f,
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                            label = "digit_scale_$item"
                                        )

                                        FilledTonalButton(
                                            onClick = {
                                                hapticManager.keypadTick(isHapticsEnabled)
                                                if (pinInput.length < 6 && !isVerifying) {
                                                    val updated = pinInput + item
                                                    pinInput = updated
                                                    if (updated.length == 6) {
                                                        localState = LockVerificationState.Verifying
                                                        onPinSubmitted(updated)
                                                        if (verificationState == LockVerificationState.Idle) {
                                                            // Legacy/fallback behavior when verificationState is not externally bound (e.g. unit tests)
                                                            scope.launch {
                                                                kotlinx.coroutines.delay(600L)
                                                                if (isVerifying && verificationState == LockVerificationState.Idle) {
                                                                    val lockout = lockoutSecondsProvider()
                                                                    currentLockout = lockout
                                                                    attemptsUntilLockout = attemptsUntilLockoutProvider()
                                                                    if (isAnimationsEnabled) {
                                                                        launch { dotErrorAnim.animateTo(1f, tween(60)) }
                                                                        shakeOffset.animateTo(22f, tween(45))
                                                                        shakeOffset.animateTo(-22f, tween(45))
                                                                        shakeOffset.animateTo(14f, tween(45))
                                                                        shakeOffset.animateTo(-14f, tween(45))
                                                                        shakeOffset.animateTo(0f, tween(45))
                                                                        dotFadeAnim.animateTo(0f, tween(120))
                                                                    }
                                                                    pinInput = ""
                                                                    if (isScramblePinEnabled) {
                                                                        scrambleKey++
                                                                    }
                                                                    dotErrorAnim.snapTo(0f)
                                                                    dotFadeAnim.snapTo(1f)
                                                                    localState = null
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !isKeypadDisabled,
                                            interactionSource = digitInteraction,
                                            shapes = ButtonDefaults.shapes(
                                                shape = CircleShape,
                                                pressedShape = MaterialTheme.shapes.large
                                            ),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                                    alpha = if (isKeypadDisabled) 0.18f else if (isDigitPressed) 0.68f else 0.42f
                                                ),
                                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                            ),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .graphicsLayer {
                                                    scaleX = digitScale
                                                    scaleY = digitScale
                                                }
                                        ) {
                                            Text(
                                                text = item,
                                                style = MaterialTheme.typography.headlineMediumEmphasized,
                                                fontSize = 30.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                } else {
                    // 3x3 Expressive Pattern Lock Grid + Biometric Action
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        PatternLockGrid(
                            modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                            maxSize = 276.dp,
                            enabled = !isKeypadDisabled && !isPatternErrorVisible,
                            isHidePath = isHidePatternPathEnabled,
                            isHapticsEnabled = isHapticsEnabled,
                            isAnimationsEnabled = isAnimationsEnabled,
                            isError = isPatternErrorVisible,
                            isSuccess = isUnlocked,
                            resetKey = patternResetKey,
                            accentColor = brandColor,
                            onPatternStarted = {
                                patternFeedbackMsg = null
                                isPatternErrorVisible = false
                            },
                            onPatternTooShort = {
                                hapticManager.authFailed(isHapticsEnabled)
                                patternFeedbackMsg = tooShortPatternMsg
                                isPatternErrorVisible = false
                            },
                            onPatternCompleted = { pattern ->
                                localState = LockVerificationState.Verifying
                                onPinSubmitted(pattern)
                                if (verificationState == LockVerificationState.Idle) {
                                    scope.launch {
                                        kotlinx.coroutines.delay(600L)
                                        if (isVerifying && verificationState == LockVerificationState.Idle) {
                                            val lockout = lockoutSecondsProvider()
                                            currentLockout = lockout
                                            attemptsUntilLockout = attemptsUntilLockoutProvider()
                                            isPatternErrorVisible = true
                                            patternFeedbackMsg = wrongPatternMsg
                                            if (isAnimationsEnabled) {
                                                shakeOffset.animateTo(22f, tween(45))
                                                shakeOffset.animateTo(-22f, tween(45))
                                                shakeOffset.animateTo(14f, tween(45))
                                                shakeOffset.animateTo(-14f, tween(45))
                                                shakeOffset.animateTo(0f, tween(45))
                                                delay(120L)
                                            }
                                            isPatternErrorVisible = false
                                            patternResetKey++
                                            localState = null
                                        }
                                    }
                                }
                            }
                        )

                        if (isBiometricEnabled) {
                            val bioInteraction = remember { MutableInteractionSource() }
                            val isBioPressed by bioInteraction.collectIsPressedAsState()
                            val bioScale by animateFloatAsState(
                                targetValue = if (isBioPressed && isAnimationsEnabled) 0.88f else 1.0f,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "pattern_bio_scale"
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    if (!isKeypadDisabled) {
                                        hapticManager.tapClick(isHapticsEnabled)
                                        onUnlockSuccess()
                                    }
                                },
                                enabled = !isKeypadDisabled,
                                interactionSource = bioInteraction,
                                shapes = IconButtonDefaults.shapes(
                                    shape = CircleShape,
                                    pressedShape = MaterialTheme.shapes.large
                                ),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = if (isKeypadDisabled) 0.18f else if (isBioPressed) 0.65f else 0.42f
                                    ),
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer {
                                        scaleX = bioScale
                                        scaleY = bioScale
                                    }
                            ) {
                                Icon(
                                    painter = PixelGuardIcons.Outlined.Fingerprint,
                                    contentDescription = stringResource(R.string.lock_biometrics_cd),
                                    tint = brandColor,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                // Footer (Forgot Credential when eligible + Back to Home button)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (onForgotCredential != null) {
                        TextButton(
                            onClick = {
                                if (!isKeypadDisabled) {
                                    hapticManager.tapClick(isHapticsEnabled)
                                    onForgotCredential()
                                }
                            },
                            enabled = !isKeypadDisabled,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (lockType == LockType.PATTERN) R.string.lock_forgot_pattern
                                    else R.string.lock_forgot_pin
                                ),
                                maxLines = 1,
                                softWrap = false,
                                color = if (isKeypadDisabled) {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                } else {
                                    brandColor
                                }
                            )
                        }
                    }
                    TextButton(
                        onClick = onExitToHome,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.lock_exit_home),
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
    }
}
}
}

/**
 * Resolves signature brand color from package name or dynamically samples the app icon.
 */
fun resolveAppBrandColor(
    packageName: String,
    iconBitmap: android.graphics.Bitmap?,
    iconDrawable: Drawable?,
    defaultColor: Color
): Color {
    val lower = packageName.lowercase(Locale.ROOT)
    val rawColor = when {
        lower.contains("whatsapp") -> Color(0xFF25D366)
        lower.contains("instagram") -> Color(0xFFE1306C)
        lower.contains("youtube") -> Color(0xFFFF2222)
        lower.contains("telegram") -> Color(0xFF2AABEE)
        lower.contains("twitter") || lower == "com.twitter.android" || lower.endsWith(".x") -> Color(0xFF1DA1F2)
        lower.contains("chrome") -> Color(0xFF4285F4)
        lower.contains("gmail") -> Color(0xFFEA4335)
        lower.contains("spotify") -> Color(0xFF1DB954)
        lower.contains("snapchat") -> Color(0xFFFFFC00)
        lower.contains("settings") -> Color(0xFF4C8DF6)
        lower.contains("reddit") -> Color(0xFFFF4500)
        lower.contains("discord") -> Color(0xFF7289DA)
        lower.contains("facebook") -> Color(0xFF4292FF)
        lower.contains("amazon") -> Color(0xFFFF9900)
        lower.contains("netflix") -> Color(0xFFE50914)
        else -> {
            val bitmap = iconBitmap ?: run {
                try {
                    iconDrawable?.toBitmap(24, 24)
                } catch (_: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                try {
                    var bestColor = defaultColor
                    var maxSaturation = 0.2f
                    val stepX = (bitmap.width / 12).coerceAtLeast(1)
                    val stepY = (bitmap.height / 12).coerceAtLeast(1)
                    for (x in stepX until bitmap.width - stepX step stepX) {
                        for (y in stepY until bitmap.height - stepY step stepY) {
                            val pixel = bitmap.getPixel(x, y)
                            val alpha = android.graphics.Color.alpha(pixel)
                            if (alpha < 128) continue
                            val r = android.graphics.Color.red(pixel)
                            val g = android.graphics.Color.green(pixel)
                            val b = android.graphics.Color.blue(pixel)
                            val hsv = FloatArray(3)
                            android.graphics.Color.RGBToHSV(r, g, b, hsv)
                            if (hsv[1] > maxSaturation && hsv[2] > 0.25f && hsv[2] < 0.95f) {
                                maxSaturation = hsv[1]
                                bestColor = Color(pixel)
                            }
                        }
                    }
                    bestColor
                } catch (_: Exception) {
                    defaultColor
                }
            } else {
                defaultColor
            }
        }
    }
    return ensureDarkOverlayContrast(rawColor, defaultColor)
}

private fun ensureDarkOverlayContrast(color: Color, defaultColor: Color): Color {
    val lum = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    if (lum >= 0.28f) return color
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    if (hsv[1] < 0.05f) return defaultColor
    hsv[2] = hsv[2].coerceAtLeast(0.84f)
    hsv[1] = hsv[1].coerceAtMost(0.85f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun resolveAppBrandColor(packageName: String, icon: Drawable?, defaultColor: Color): Color =
    resolveAppBrandColor(packageName, null, icon, defaultColor)
