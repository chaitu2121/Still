package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZenThemePreset
import kotlin.math.sin

@Composable
fun ZenAmbientCanvas(
    preset: ZenThemePreset,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambientAnimation")
    
    // Slow meditative breathing cycle for atmospheric glow
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = if (isRunning) 1.15f else 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientPulse"
    )

    // Subtle drift for zen contour lines
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f, // 2 * PI
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientDrift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 1. Draw thematic background radial glow
        val center = Offset(width * 0.5f, height * 0.38f)
        val glowRadius = width * 0.75f * pulse

        val glowBrush = Brush.radialGradient(
            colors = listOf(
                preset.accentGlow.copy(alpha = if (preset.isDark) 0.16f else 0.08f),
                preset.accentGlow.copy(alpha = if (preset.isDark) 0.06f else 0.03f),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        )

        drawCircle(
            brush = glowBrush,
            center = center,
            radius = glowRadius
        )

        // 2. Thematic Zen Artwork / Waves / Constellation elements
        when (preset) {
            ZenThemePreset.OATMEAL_STONE -> {
                // Subtle zen sand ripple arcs
                val lineColor = preset.focusColor.copy(alpha = 0.07f)
                for (i in 1..4) {
                    val r = (width * 0.45f) + (i * 24.dp.toPx()) + (sin(drift + i) * 6f)
                    drawCircle(
                        color = lineColor,
                        center = center,
                        radius = r,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Minimalist cairn stone silhouettes near bottom right
                val stoneBase = Offset(width * 0.85f, height * 0.88f)
                drawCircle(
                    color = preset.focusColor.copy(alpha = 0.06f),
                    center = stoneBase,
                    radius = 28.dp.toPx()
                )
                drawCircle(
                    color = preset.focusColor.copy(alpha = 0.08f),
                    center = stoneBase.copy(y = stoneBase.y - 24.dp.toPx()),
                    radius = 20.dp.toPx()
                )
                drawCircle(
                    color = preset.focusColor.copy(alpha = 0.1f),
                    center = stoneBase.copy(y = stoneBase.y - 42.dp.toPx()),
                    radius = 13.dp.toPx()
                )
            }

            ZenThemePreset.MIDNIGHT_OBSIDIAN -> {
                // Minimalist celestial starlight particles & focus orbit ring
                val starColor = Color.White.copy(alpha = 0.25f)
                val stars = listOf(
                    Offset(width * 0.15f, height * 0.12f) to 1.5f,
                    Offset(width * 0.82f, height * 0.18f) to 2.0f,
                    Offset(width * 0.22f, height * 0.75f) to 1.8f,
                    Offset(width * 0.78f, height * 0.82f) to 1.4f,
                    Offset(width * 0.90f, height * 0.45f) to 1.6f,
                    Offset(width * 0.10f, height * 0.50f) to 1.2f
                )
                stars.forEach { (pos, radiusDp) ->
                    val twinkle = (sin(drift * 2 + pos.x) * 0.5f + 0.5f) * 0.3f + 0.1f
                    drawCircle(
                        color = starColor.copy(alpha = twinkle),
                        center = pos,
                        radius = radiusDp.dp.toPx()
                    )
                }

                // Subtle orbital ring
                drawCircle(
                    color = preset.accentGlow.copy(alpha = 0.05f),
                    center = center,
                    radius = width * 0.52f,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            ZenThemePreset.KYOTO_SAGE -> {
                // Bamboo / pine delicate curved lines in background
                val path = Path()
                val bambooColor = preset.focusColor.copy(alpha = 0.05f)
                for (col in listOf(0.12f, 0.24f, 0.82f, 0.92f)) {
                    val x = width * col
                    path.reset()
                    path.moveTo(x, 0f)
                    val sway = sin(drift + col * 5) * 12f
                    path.quadraticTo(x + sway, height * 0.5f, x, height)
                    drawPath(
                        path = path,
                        color = bambooColor,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            ZenThemePreset.COSMIC_TWILIGHT -> {
                // Aurora flow curves
                val auroraBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        preset.shortBreakColor.copy(alpha = 0.08f),
                        preset.focusColor.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
                drawRect(brush = auroraBrush)

                // Ethereal nebula rings
                drawCircle(
                    color = preset.focusColor.copy(alpha = 0.04f),
                    center = center,
                    radius = width * 0.58f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            ZenThemePreset.DUNE_TERRACOTTA -> {
                // Serene sand dune wave contours
                val dunePath = Path()
                val duneColor = preset.focusColor.copy(alpha = 0.06f)
                
                // Top dune wave
                dunePath.moveTo(0f, height * 0.72f)
                dunePath.cubicTo(
                    width * 0.35f, height * 0.68f + sin(drift) * 8f,
                    width * 0.70f, height * 0.76f,
                    width, height * 0.70f
                )
                drawPath(path = dunePath, color = duneColor, style = Stroke(width = 1.8.dp.toPx()))

                // Lower dune wave
                dunePath.reset()
                dunePath.moveTo(0f, height * 0.84f)
                dunePath.cubicTo(
                    width * 0.40f, height * 0.88f,
                    width * 0.75f, height * 0.80f + sin(drift + 1) * 8f,
                    width, height * 0.86f
                )
                drawPath(path = dunePath, color = duneColor, style = Stroke(width = 1.8.dp.toPx()))
            }
        }
    }
}
