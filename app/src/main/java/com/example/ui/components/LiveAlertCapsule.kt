package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * OPPO ColorOS 15/16 inspired **Timer Live Alert** (Fluid Cloud) Dynamic Capsule.
 * Purpose-built as a precision countdown timer capsule (zero music player UI):
 * - Compact Pill: Live circular countdown arc with leading glow dot, active task/mode status, and tabular MM:SS pill badge.
 * - Expanded Card: Large tabular timer readout, circular OPPO-style Pause/Resume/Reset/Expand controls, and a 4-stage milestone progress bar (25%, 50%, 75%).
 */
@Composable
fun LiveAlertCapsule(
    visible: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    mode: TimerMode,
    modeColor: Color,
    secondsRemaining: Int,
    totalDurationSeconds: Int,
    isRunning: Boolean,
    activeTaskTitle: String?,
    ambientSound: String,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onReturnToTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elapsedProgress = if (totalDurationSeconds > 0) {
        ((totalDurationSeconds - secondsRemaining).toFloat() / totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val remainingFraction = (1f - elapsedProgress).coerceIn(0f, 1f)

    val minutes = secondsRemaining / 60
    val seconds = secondsRemaining % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    val capsuleWidth by animateDpAsState(
        targetValue = if (isExpanded) 348.dp else 224.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 380f
        ),
        label = "capsuleWidth"
    )

    val capsuleHeight by animateDpAsState(
        targetValue = if (isExpanded) 148.dp else 44.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 380f
        ),
        label = "capsuleHeight"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (isExpanded) 28.dp else 22.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "capsuleCornerRadius"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight / 2 },
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
        ) + scaleIn(
            initialScale = 0.55f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)
        ) + fadeIn(animationSpec = tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { fullHeight -> fullHeight / 3 },
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f)
        ) + scaleOut(
            targetScale = 0.65f,
            transformOrigin = TransformOrigin(0.5f, 0f),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f)
        ) + fadeOut(animationSpec = tween(150)),
        modifier = modifier
    ) {
        val obsidianSurface = Color(0xFF0B0D12)
        val borderBrush = Brush.horizontalGradient(
            colors = listOf(
                modeColor.copy(alpha = 0.65f),
                Color.White.copy(alpha = 0.16f),
                modeColor.copy(alpha = 0.55f)
            )
        )

        Box(
            modifier = Modifier
                .width(capsuleWidth)
                .height(capsuleHeight)
                .shadow(
                    elevation = if (isExpanded) 22.dp else 12.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = modeColor.copy(alpha = 0.45f),
                    spotColor = modeColor.copy(alpha = 0.55f)
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(obsidianSurface)
                .border(
                    width = 1.2.dp,
                    brush = borderBrush,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = modeColor),
                    onClick = onToggleExpanded
                )
                .testTag("live_alert_capsule")
        ) {
            // Subtle inner radial glow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                modeColor.copy(alpha = if (isExpanded) 0.16f else 0.12f),
                                Color.Transparent
                            ),
                            radius = if (isExpanded) 420f else 180f
                        )
                    )
            )

            AnimatedContent(
                targetState = isExpanded,
                transitionSpec = {
                    fadeIn(tween(160)) togetherWith fadeOut(tween(110))
                },
                label = "capsuleContentTransition"
            ) { expanded ->
                if (!expanded) {
                    CompactTimerLiveAlertPill(
                        mode = mode,
                        modeColor = modeColor,
                        remainingFraction = remainingFraction,
                        formattedTime = formattedTime,
                        isRunning = isRunning,
                        activeTaskTitle = activeTaskTitle
                    )
                } else {
                    ExpandedTimerFluidCloudCard(
                        mode = mode,
                        modeColor = modeColor,
                        elapsedProgress = elapsedProgress,
                        formattedTime = formattedTime,
                        isRunning = isRunning,
                        activeTaskTitle = activeTaskTitle,
                        onTogglePlayPause = onTogglePlayPause,
                        onReset = onReset,
                        onReturnToTimer = onReturnToTimer,
                        onCollapse = onToggleExpanded
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTimerLiveAlertPill(
    mode: TimerMode,
    modeColor: Color,
    remainingFraction: Float,
    formattedTime: String,
    isRunning: Boolean,
    activeTaskTitle: String?
) {
    val infiniteTransition = rememberInfiniteTransition(label = "timerPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = if (isRunning) 1.0f else 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Live Circular Countdown Ring with Leading Tip Dot + Timer Icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.6.dp.toPx()
                    val radius = (size.minDimension - stroke) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Background track ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Remaining countdown arc
                    val sweep = (remainingFraction * 360f).coerceAtLeast(10f)
                    drawArc(
                        color = modeColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Leading tip indicator dot on the countdown ring
                    val endAngleRad = Math.toRadians((-90.0 + sweep.toDouble()))
                    val tipX = center.x + (radius * cos(endAngleRad)).toFloat()
                    val tipY = center.y + (radius * sin(endAngleRad)).toFloat()
                    drawCircle(
                        color = Color.White,
                        radius = 2.2.dp.toPx(),
                        center = Offset(tipX, tipY)
                    )
                }
                Icon(
                    imageVector = if (mode == TimerMode.FOCUS) Icons.Default.Timer else Icons.Default.Spa,
                    contentDescription = null,
                    tint = modeColor,
                    modifier = Modifier.size(13.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Mode / Active Task label + Live Timer Status Dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRunning) modeColor.copy(alpha = pulseAlpha)
                            else Color(0xFFF4A261)
                        )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (!activeTaskTitle.isNullOrBlank()) {
                        activeTaskTitle
                    } else if (mode == TimerMode.FOCUS) {
                        if (isRunning) "Focusing" else "Paused"
                    } else {
                        if (isRunning) "Break" else "Paused"
                    },
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right: OPPO Timer Capsule Tabular MM:SS Pill Badge
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = modeColor.copy(alpha = 0.18f)
        ) {
            Text(
                text = formattedTime,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = TextStyle(
                    color = modeColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

@Composable
private fun ExpandedTimerFluidCloudCard(
    mode: TimerMode,
    modeColor: Color,
    elapsedProgress: Float,
    formattedTime: String,
    isRunning: Boolean,
    activeTaskTitle: String?,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onReturnToTimer: () -> Unit,
    onCollapse: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = elapsedProgress,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "expandedProgress"
    )
    val percentComplete = (elapsedProgress * 100).toInt().coerceIn(0, 100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header: Timer Mode Badge + Task Name + Milestone Dots + Collapse
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(modeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mode == TimerMode.FOCUS) Icons.Default.Timer else Icons.Default.Spa,
                        contentDescription = null,
                        tint = modeColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when (mode) {
                            TimerMode.FOCUS -> "FOCUS TIMER"
                            TimerMode.SHORT_BREAK -> "SHORT BREAK TIMER"
                            TimerMode.LONG_BREAK -> "LONG BREAK TIMER"
                        },
                        color = modeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = if (!activeTaskTitle.isNullOrBlank()) activeTaskTitle else "STILL • $percentComplete% elapsed",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 185.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Status Pill (Running / Paused)
                Surface(
                    color = if (isRunning) modeColor.copy(alpha = 0.16f) else Color(0xFFF4A261).copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isRunning) "LIVE" else "PAUSED",
                        color = if (isRunning) modeColor else Color(0xFFF4A261),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Collapse Timer Capsule",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Center Row: OPPO Native Timer-Style Large Countdown + Circular Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Large Tabular MM:SS Countdown
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formattedTime,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "remaining",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Right: OPPO Timer Capsule Circular Controls (Pause/Resume, Reset, Expand Full Timer)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pause / Resume Primary Circular Button
                Surface(
                    shape = CircleShape,
                    color = modeColor,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("live_alert_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isRunning) "Pause" else "Resume",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Reset Circular Button
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onReset)
                        .testTag("live_alert_reset")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset",
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Return to Full Ritual Timer Button
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onReturnToTimer)
                        .testTag("live_alert_open_timer")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Open Full Timer",
                            tint = modeColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Bottom Row: Segmented 4-Stage Timer Progress Bar with 25% / 50% / 75% Milestone Nodes
        SegmentedTimerMilestoneBar(
            progress = animatedProgress,
            modeColor = modeColor
        )
    }
}

@Composable
private fun SegmentedTimerMilestoneBar(
    progress: Float,
    modeColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val width = size.width
        val cy = size.height / 2f
        val strokeWidth = 4.dp.toPx()
        val gap = 6.dp.toPx()
        val segmentWidth = (width - gap * 3f) / 4f

        for (i in 0 until 4) {
            val segStart = i * (segmentWidth + gap)
            val segEnd = segStart + segmentWidth
            val segStartFraction = i * 0.25f
            val segEndFraction = (i + 1) * 0.25f

            // Background segment track
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(segStart, cy),
                end = Offset(segEnd, cy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )

            // Active progress within this segment
            if (progress > segStartFraction) {
                val localFraction = ((progress - segStartFraction) / (segEndFraction - segStartFraction)).coerceIn(0f, 1f)
                val activeEnd = segStart + segmentWidth * localFraction
                drawLine(
                    color = modeColor,
                    start = Offset(segStart, cy),
                    end = Offset(activeEnd, cy),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }

            // Milestone node dot at 25%, 50%, 75%
            if (i < 3) {
                val nodeX = segEnd + gap / 2f
                val milestoneFraction = (i + 1) * 0.25f
                val reached = progress >= milestoneFraction
                drawCircle(
                    color = if (reached) modeColor else Color.White.copy(alpha = 0.25f),
                    radius = if (reached) 3.dp.toPx() else 2.dp.toPx(),
                    center = Offset(nodeX, cy)
                )
            }
        }
    }
}
