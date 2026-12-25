package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.haptics.StillHapticEngine
import com.example.ritual.BreathHapticEngine
import com.example.ritual.RitualState
import com.example.sensor.CoordinatorDiagnostics
import com.example.sensor.FlipToStillState
import com.example.sensor.OrientationDiagnostics
import com.example.sensor.OrientationZone
import java.util.Locale

@Composable
fun SensorDiagnosticsDialog(
    orientationDiag: OrientationDiagnostics,
    coordinatorDiag: CoordinatorDiagnostics,
    isTimerRunning: Boolean,
    onDismiss: () -> Unit,
    ritualHapticEngine: BreathHapticEngine? = null,
    stillHapticEngine: StillHapticEngine? = null,
    ritualState: RitualState? = null,
    authoritativeSnapshot: com.example.time.FocusSessionSnapshot? = null,
    onTestChime: (() -> Unit)? = null
) {
    var lastActionStatus by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hardware & Sensor Diagnostics",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Authoritative Focus Timer Engine (Vivo T2 5G Verified)
                if (authoritativeSnapshot != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            DiagHeader("AUTHORITATIVE TIMER ENGINE (VIVO T2 5G)")
                            DiagRow(label = "Session ID", value = authoritativeSnapshot.sessionId.take(12))
                            DiagRow(label = "Engine State", value = authoritativeSnapshot.state.name, isHighlight = authoritativeSnapshot.isRunning)
                            DiagRow(label = "Mode", value = authoritativeSnapshot.mode)
                            DiagRow(label = "Clock Source", value = "Monotonic (SystemClock.elapsedRealtime)")
                            DiagRow(label = "Current Monotonic", value = "${authoritativeSnapshot.currentMonotonicElapsedMillis} ms")
                            DiagRow(label = "Running Start", value = authoritativeSnapshot.runningSegmentStartElapsedMillis?.let { "$it ms" } ?: "None")
                            DiagRow(label = "Active Accumulated", value = "${authoritativeSnapshot.accumulatedActiveMillis / 1000}s (${authoritativeSnapshot.accumulatedActiveMillis} ms)")
                            DiagRow(label = "Paused Accumulated", value = "${authoritativeSnapshot.accumulatedPausedMillis / 1000}s (${authoritativeSnapshot.accumulatedPausedMillis} ms)")
                            DiagRow(label = "Remaining Seconds", value = "${authoritativeSnapshot.remainingSeconds}s (${String.format(Locale.US, "%02d:%02d", authoritativeSnapshot.remainingSeconds / 60, authoritativeSnapshot.remainingSeconds % 60)})", isHighlight = authoritativeSnapshot.isRunning)
                            DiagRow(label = "Last Transition", value = "${authoritativeSnapshot.lastTransitionName} @ ${authoritativeSnapshot.lastTransitionElapsedMillis} ms")
                            DiagRow(label = "Reboot Detected", value = if (authoritativeSnapshot.isRebootDetected) "YES (Recovered)" else "NO")
                        }
                    }
                }

                // Pre-Focus Ritual & Haptic Diagnostics Card
                if (ritualHapticEngine != null || ritualState != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            DiagHeader("PRE-FOCUS RITUAL & HAPTIC ENGINE")
                            if (ritualState != null) {
                                DiagRow(label = "Ritual Phase", value = ritualState.phase.name, isHighlight = ritualState.isArmedOrActive)
                                DiagRow(label = "Cycle / Total", value = "${ritualState.currentCycle + 1} of 3")
                                DiagRow(label = "Total Progress", value = "${(ritualState.totalProgress * 100).toInt()}%")
                                DiagRow(label = "Dot Touch Active", value = if (ritualState.isTouchingDot) "TRUE" else "FALSE")
                            }
                            if (ritualHapticEngine != null) {
                                DiagRow(
                                    label = "Vibrator Hardware",
                                    value = if (ritualHapticEngine.isAvailable) "DETECTED (Online)" else "NOT DETECTED",
                                    isHighlight = ritualHapticEngine.isAvailable
                                )
                                DiagRow(
                                    label = "Amplitude Control",
                                    value = if (ritualHapticEngine.hasAmplitudeControl) "SUPPORTED" else "FALLBACK (Duration Swell)"
                                )
                                DiagRow(
                                    label = "Hardware Primitives",
                                    value = if (ritualHapticEngine.supportsPrimitives) "SUPPORTED" else "LEGACY"
                                )
                                DiagRow(
                                    label = "Last Haptic Status",
                                    value = lastActionStatus ?: ritualHapticEngine.lastExecutionResult
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "STEP 1: Direct Physical Motor Tests (Bypass Logic)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            val ok = ritualHapticEngine.triggerSimpleBasicVibration()
                                            lastActionStatus = if (ok) "200ms Pulse Executed" else "Failed to vibrate"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Test 200ms Pulse",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondary,
                                        onClick = {
                                            val ok = ritualHapticEngine.triggerShortPulse()
                                            lastActionStatus = if (ok) "50ms Pulse Executed" else "Failed to vibrate"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Test 50ms Pulse",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "STEP 2: Breath Waveforms & Chime",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        onClick = {
                                            ritualHapticEngine.triggerInhaleWaveform()
                                            lastActionStatus = "Inhale waveform triggered"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Inhale",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(vertical = 5.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        onClick = {
                                            ritualHapticEngine.triggerHoldWaveform()
                                            lastActionStatus = "Hold anchor triggered"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Hold",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(vertical = 5.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        onClick = {
                                            ritualHapticEngine.triggerExhaleWaveform()
                                            lastActionStatus = "Exhale waveform triggered"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Exhale",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(vertical = 5.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        onClick = {
                                            ritualHapticEngine.triggerCompletionHaptic()
                                            lastActionStatus = "Gong completion triggered"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Gong",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(vertical = 5.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                    if (onTestChime != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            onClick = onTestChime,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Chime",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(vertical = 5.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                if (stillHapticEngine != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "STEP 3: Flip-to-Still Haptics",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            onClick = {
                                                stillHapticEngine.performFlipConfirmed()
                                                lastActionStatus = "Flip confirmed (70ms) executed"
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Flip 70ms",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 5.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            onClick = {
                                                stillHapticEngine.performReturnConfirmed()
                                                lastActionStatus = "Return confirmed (55ms) executed"
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Return 55ms",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 5.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            onClick = {
                                                stillHapticEngine.performMilestone(50)
                                                lastActionStatus = "Milestone 50% double pulse executed"
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "50% Pulse",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(vertical = 5.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Sensor Status Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        DiagHeader("HARDWARE SENSORS")
                        DiagRow(
                            label = "Sensor Available",
                            value = if (orientationDiag.isAvailable) "YES" else "NO",
                            isHighlight = orientationDiag.isAvailable
                        )
                        DiagRow(label = "Primary Source", value = orientationDiag.sensorType)
                        DiagRow(
                            label = "Sensor Active",
                            value = if (orientationDiag.isRunning) "ACTIVE (COLLECTING)" else "INACTIVE (COLD/OFF)",
                            isHighlight = orientationDiag.isRunning
                        )
                    }
                }

                // Orientation Vectors & Classification
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        DiagHeader("ORIENTATION ESTIMATION")
                        DiagRow(
                            label = "Gravity Z Vector",
                            value = String.format(Locale.US, "%.2f m/s²", orientationDiag.rawZ)
                        )
                        DiagRow(
                            label = "Planar Tilt (X,Y)",
                            value = String.format(Locale.US, "%.2f m/s²", orientationDiag.planarTilt)
                        )
                        DiagRow(
                            label = "Instant Zone",
                            value = orientationDiag.instantZone.name,
                            isHighlight = orientationDiag.instantZone != OrientationZone.UNCERTAIN
                        )
                        DiagRow(
                            label = "Confirmed Zone",
                            value = orientationDiag.confirmedZone.name,
                            isHighlight = orientationDiag.confirmedZone == OrientationZone.FACE_DOWN
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Qualification Stability Window:",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { orientationDiag.qualificationProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }

                // State Machine & Authoritative Timer
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        DiagHeader("STATE MACHINE & PIPELINE")
                        DiagRow(
                            label = "Coordinator State",
                            value = coordinatorDiag.state.name,
                            isHighlight = coordinatorDiag.state == FlipToStillState.STILL_ACTIVE
                        )
                        DiagRow(
                            label = "Authoritative Timer",
                            value = if (isTimerRunning) "RUNNING" else "PAUSED",
                            isHighlight = isTimerRunning
                        )
                        DiagRow(label = "Last Semantic Event", value = coordinatorDiag.lastSemanticEvent)
                        DiagRow(label = "Last Timer Command", value = coordinatorDiag.lastTimerCommand)
                        DiagRow(label = "Last Haptic Cue", value = coordinatorDiag.lastHapticEvent)
                        DiagRow(label = "Last Audio Cue", value = coordinatorDiag.lastSoundEvent)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_close_diagnostics")
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun DiagHeader(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(6.dp))
}

@Composable
private fun DiagRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
