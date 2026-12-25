package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StillBrandWordmark
import com.example.ui.components.ZenAmbientCanvas
import com.example.ui.theme.ZenThemePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Premium animated native splash screen for Still (by MOMENT).
 *
 * Core Concept:
 * Noise fades away. Motion settles. Everything becomes Still.
 * Followed by subtle signature branding: "by MOMENT"
 */
@Composable
fun StillSplashScreen(
    preset: ZenThemePreset = ZenThemePreset.OATMEAL_STONE,
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Wordmark Animatable values
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkScale = remember { Animatable(1.08f) }
    val wordmarkOffsetY = remember { Animatable(10f) }

    // Zen accent dot / focal stillness indicator
    val accentDotAlpha = remember { Animatable(0f) }
    val accentDotScale = remember { Animatable(0.3f) }

    // Bottom branding Animatable
    val brandingAlpha = remember { Animatable(0f) }
    val brandingOffsetY = remember { Animatable(6f) }

    // Cinematic easing curve for luxury, precise settling
    val sereneEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    LaunchedEffect(Unit) {
        // 0.0 - 0.25 sec: calm empty screen, settling into stillness
        delay(250)

        // 0.25 - 1.15 sec: Still signature wordmark smoothly reveals and resolves into stillness
        launch {
            wordmarkAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing)
            )
        }
        launch {
            wordmarkScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = sereneEase)
            )
        }
        launch {
            wordmarkOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 850, easing = sereneEase)
            )
        }

        launch {
            delay(450)
            accentDotAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(450)
            accentDotScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = sereneEase)
            )
        }

        // 1.0 - 1.5 sec: by MOMENT gently fades in as an elegant signature
        delay(700) // ~950ms elapsed
        launch {
            brandingAlpha.animateTo(
                targetValue = 0.85f,
                animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing)
            )
        }
        launch {
            brandingOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 600, easing = sereneEase)
            )
        }

        // Brief moment of complete, pristine stillness (1.5 - 2.1s)
        delay(900)

        // Automatically transition seamlessly into the main interface
        onSplashFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("still_splash_screen")
    ) {
        // Generative ambient canvas matching the current theme
        ZenAmbientCanvas(
            preset = preset,
            isRunning = false,
            modifier = Modifier.fillMaxSize()
        )

        // Center: Primary Signature Wordmark "Still"
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    translationY = wordmarkOffsetY.value * density
                    scaleX = wordmarkScale.value
                    scaleY = wordmarkScale.value
                    alpha = wordmarkAlpha.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            StillBrandWordmark(
                color = MaterialTheme.colorScheme.onBackground,
                width = 140.dp,
                height = 48.dp,
                modifier = Modifier.testTag("splash_wordmark_still")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Minimalist focal dot signifying serene focus & stillness
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer {
                        alpha = accentDotAlpha.value
                        scaleX = accentDotScale.value
                        scaleY = accentDotScale.value
                    }
                    .background(preset.focusColor, CircleShape)
                    .testTag("splash_zen_dot")
            )
        }

        // Bottom Branding: "by MOMENT"
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
                .graphicsLayer {
                    translationY = brandingOffsetY.value * density
                    alpha = brandingAlpha.value
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.testTag("splash_branding_moment")
            ) {
                Text(
                    text = "by",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )

                Text(
                    text = "MOMENT",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 3.5.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                )
            }
        }
    }
}
