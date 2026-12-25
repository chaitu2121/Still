package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ritual.RitualState
import com.example.ritual.RitualStatePhase
import java.util.Locale

@Composable
fun ProgressRing(
    progress: Float, // 0.0 to 1.0
    secondsRemaining: Int,
    isRunning: Boolean,
    mode: TimerMode,
    activeTaskTitle: String?,
    onRingClick: () -> Unit,
    onAdjustTime: (Int) -> Unit, // e.g. +300 or -300 seconds
    modifier: Modifier = Modifier,
    modeColor: Color = mode.defaultColor,
    ritualState: RitualState = RitualState(),
    onRitualDotTouchDown: () -> Unit = {},
    onRitualDotTouchUp: () -> Unit = {},
    onSkipRitual: () -> Unit = {}
) {
    val context = LocalContext.current
    val isReducedMotion = remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val minutes = secondsRemaining / 60
    val seconds = secondsRemaining % 60
    val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    val animatedTimerProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "progress"
    )

    // Gentle breathing pulse during focus
    val infiniteTransition = rememberInfiniteTransition(label = "breathe")
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning && !isReducedMotion) 1.03f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    // Armed pulse for the central STILL dot
    val armedDotPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = if (ritualState.phase == RitualStatePhase.ARMED && !isReducedMotion) 1.06f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "armedDotPulse"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)

    // Calculate dynamic scale and glow for active breathing ritual
    val ritualScale: Float = if (isReducedMotion) {
        1.0f
    } else {
        when (ritualState.phase) {
            RitualStatePhase.ARMED -> armedDotPulse
            RitualStatePhase.INHALE -> 1.0f + (0.24f * ritualState.phaseProgress)
            RitualStatePhase.HOLD -> 1.24f
            RitualStatePhase.EXHALE -> 1.24f - (0.24f * ritualState.phaseProgress)
            RitualStatePhase.CYCLE_COMPLETE -> 1.0f
            RitualStatePhase.RITUAL_COMPLETE, RitualStatePhase.STARTING_SESSION -> 1.05f
            else -> 1.0f
        }
    }

    val ritualGlowAlpha: Float = when (ritualState.phase) {
        RitualStatePhase.ARMED -> 0.18f
        RitualStatePhase.INHALE -> 0.15f + (0.22f * ritualState.phaseProgress)
        RitualStatePhase.HOLD -> 0.37f
        RitualStatePhase.EXHALE -> 0.37f - (0.22f * ritualState.phaseProgress)
        RitualStatePhase.CYCLE_COMPLETE -> 0.15f
        RitualStatePhase.RITUAL_COMPLETE, RitualStatePhase.STARTING_SESSION -> 0.40f
        else -> 0.0f
    }

    val activeArcProgress: Float = if (ritualState.isArmedOrActive) {
        if (ritualState.isRitualActive) {
            ritualState.totalProgress.coerceIn(0.01f, 1f)
        } else if (ritualState.phase == RitualStatePhase.RITUAL_COMPLETE || ritualState.phase == RitualStatePhase.STARTING_SESSION) {
            1.0f
        } else {
            0.02f
        }
    } else {
        animatedTimerProgress
    }

    Box(
        modifier = modifier
            .size(290.dp)
            .scale(if (ritualState.isArmedOrActive) 1f else breatheScale)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!ritualState.isArmedOrActive) {
                        onRingClick()
                    }
                }
            )
            .testTag("progress_ring"),
        contentAlignment = Alignment.Center
    ) {
        // Drawing canvas for circular progress
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
            val arcSize = Size(diameter, diameter)

            // Background Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active Progress Arc
            if (activeArcProgress > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            modeColor.copy(alpha = 0.7f),
                            modeColor,
                            modeColor
                        )
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * activeArcProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Inner Content Switcher (Timer vs Ritual)
        AnimatedContent(
            targetState = ritualState.isArmedOrActive,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "ringContentSwitch"
        ) { isRitual ->
            if (isRitual) {
                // Pre-Focus Breath Ritual Screen Inside Ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "PRE-FOCUS RITUAL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.5.sp,
                        color = modeColor.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Central STILL Dot with reactive breath expansion & glow
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(100.dp)
                            .scale(ritualScale)
                            .pointerInput(ritualState.phase) {
                                if (ritualState.phase == RitualStatePhase.ARMED) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        onRitualDotTouchDown()
                                        waitForUpOrCancellation()
                                        onRitualDotTouchUp()
                                    }
                                }
                            }
                            .testTag("still_central_dot")
                    ) {
                        // Radial soft glow behind the dot
                        if (ritualGlowAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                modeColor.copy(alpha = ritualGlowAlpha),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        // Central Terracotta / Mode Dot
                        Surface(
                            shape = CircleShape,
                            color = modeColor,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                // Subtle inner ring indicator
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f))
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (ritualState.phase) {
                        RitualStatePhase.ARMED -> {
                            Text(
                                text = "REST THUMB ON DOT",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "3 Breaths • 42s Settling Space",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                        RitualStatePhase.INHALE, RitualStatePhase.HOLD, RitualStatePhase.EXHALE, RitualStatePhase.CYCLE_COMPLETE -> {
                            val phaseLabel = when (ritualState.phase) {
                                RitualStatePhase.INHALE -> "INHALE"
                                RitualStatePhase.HOLD -> "HOLD"
                                RitualStatePhase.EXHALE -> "EXHALE"
                                else -> "SETTLING"
                            }
                            Text(
                                text = phaseLabel,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 4.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("ritual_phase_text")
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // 3 subtle cycle dots indicator
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val currentCycle1Based = ritualState.currentCycle + 1
                                for (c in 1..3) {
                                    val isCurrentOrPast = c <= currentCycle1Based
                                    Box(
                                        modifier = Modifier
                                            .size(if (c == currentCycle1Based) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrentOrPast) modeColor
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                            )
                                    )
                                }
                            }
                        }
                        RitualStatePhase.RITUAL_COMPLETE, RitualStatePhase.STARTING_SESSION -> {
                            Text(
                                text = "STILLNESS",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 3.sp,
                                color = modeColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Entering Focus...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> {}
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Minimal guilt-free skip button
                    TextButton(
                        onClick = onSkipRitual,
                        modifier = Modifier.testTag("btn_skip_ritual")
                    ) {
                        Text(
                            text = "Skip ritual ›",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            } else {
                // Standard Pomodoro Timer Content Inside Ring
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    // Mode Header
                    Text(
                        text = when (mode) {
                            TimerMode.FOCUS -> "MINDFUL FOCUS"
                            TimerMode.SHORT_BREAK -> "SHORT REST"
                            TimerMode.LONG_BREAK -> "DEEP REST"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = modeColor.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Main Time Display
                    Text(
                        text = timeFormatted,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-1).sp,
                        modifier = Modifier.testTag("time_display")
                    )

                    // Active Task preview if available
                    if (!activeTaskTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = "● $activeTaskTitle",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (isRunning) "Tap to pause" else "Tap to begin",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Quick adjustment chips (-5m, +5m)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            onClick = { onAdjustTime(-300) },
                            modifier = Modifier.testTag("btn_minus_5m")
                        ) {
                            Text(
                                text = "-5m",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            onClick = { onAdjustTime(300) },
                            modifier = Modifier.testTag("btn_plus_5m")
                        ) {
                            Text(
                                text = "+5m",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
