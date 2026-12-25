package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First-Time Feature Guide for Pre-Focus Breath Ritual.
 * Requirements (Page 19, Safeguard #1):
 * - 3 serene screens:
 *     1. What the ritual does (42-second breathing space)
 *     2. How the central STILL dot works (Inhale 4s, Hold 4s, Exhale 6s)
 *     3. Optional & Skippable (No pressure, no guilt, skip anytime)
 * - Branded CTA on final screen: "Turn on Stillness" in subtle cursive/italic styling.
 * - Can be revisited later from Settings.
 */
@Composable
fun PreFocusOnboardingDialog(
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    var currentStep by remember { mutableIntStateOf(0) }

    data class OnboardingStep(
        val icon: ImageVector,
        val title: String,
        val subtitle: String,
        val detail: String
    )

    val steps = listOf(
        OnboardingStep(
            icon = Icons.Default.Air,
            title = "Pre-Focus Breath Ritual",
            subtitle = "A 42-second breathing space",
            detail = "Before diving into deep focus, take three gentle cycles to quiet cognitive noise, lower baseline heart rate, and settle your intention."
        ),
        OnboardingStep(
            icon = Icons.Default.TouchApp,
            title = "Touch the STILL Dot",
            subtitle = "Inhale (4s) • Hold (4s) • Exhale (6s)",
            detail = "Rest your thumb on the central terracotta dot to begin. The dot expands with gentle haptic shape. Once started, you may relax your hand."
        ),
        OnboardingStep(
            icon = Icons.Default.CheckCircleOutline,
            title = "Optional & Gentle",
            subtitle = "Skip without guilt anytime",
            detail = "Some days you need the breath; other days you're already in flow. Tap Skip anytime to begin your session instantly with no penalty."
        )
    )

    val step = steps[currentStep]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Step Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(steps.size) { index ->
                        Box(
                            modifier = Modifier
                                .size(if (index == currentStep) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == currentStep) accentColor
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Animated step content
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "preFocusOnboardingContent"
                ) { current ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.12f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = current.icon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = current.title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = current.subtitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentColor,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = current.detail,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (currentStep < steps.size - 1) {
                Button(
                    onClick = { currentStep++ },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.testTag("btn_onboarding_next")
                ) {
                    Text("Next", color = Color.White)
                }
            } else {
                // Final screen: Branded CTA "Turn on Stillness" with subtle cursive/italic styling
                Button(
                    onClick = {
                        onComplete()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.testTag("btn_turn_on_stillness")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Turn on Stillness",
                            color = Color.White,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (currentStep > 0) {
                TextButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.testTag("btn_onboarding_back")
                ) {
                    Text("Back")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_onboarding_close")
                ) {
                    Text("Close")
                }
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}
