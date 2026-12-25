package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom Signature Wordmark for "Still".
 *
 * Design:
 * - Refined slanted italic / cursive character (~14° natural forward cadence)
 * - Custom personality in the capital 'S' with confident flowing curves
 * - Smooth continuous rhythm across 't', 'i', 'l', 'l' with elegant letter connections
 * - Precision tittle and subtle exit flourish
 * - Minimal, modern, highly legible at small header scale
 */
@Composable
fun StillBrandWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    height: Dp = 22.dp,
    width: Dp = 64.dp
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .testTag("still_custom_wordmark")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val scaleX = size.width / 110f
            val scaleY = size.height / 38f

            val strokeWidth = 2.7f * ((scaleX + scaleY) / 2f)
            val strokeStyle = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // --- Letter 'S' ---
            // Elegant top crest, spine curvature, and relaxed open lower bowl
            val pathS = Path().apply {
                moveTo(24f * scaleX, 9.5f * scaleY)
                // Top loop/crest
                cubicTo(
                    21f * scaleX, 4f * scaleY,
                    12f * scaleX, 3.5f * scaleY,
                    8f * scaleX, 8f * scaleY
                )
                // Spine turning through center
                cubicTo(
                    4.5f * scaleX, 12f * scaleY,
                    8f * scaleX, 18.5f * scaleY,
                    17f * scaleX, 21.5f * scaleY
                )
                // Lower sweeping bowl
                cubicTo(
                    25f * scaleX, 24.5f * scaleY,
                    26f * scaleX, 31f * scaleY,
                    20f * scaleX, 34.5f * scaleY
                )
                // Base return
                cubicTo(
                    15f * scaleX, 37f * scaleY,
                    7f * scaleX, 34.5f * scaleY,
                    4.5f * scaleX, 30f * scaleY
                )
            }
            drawPath(path = pathS, color = color, style = strokeStyle)

            // --- Letter 't' ---
            // Connected stem with forward slant and smooth bottom curve
            val pathT = Path().apply {
                moveTo(38f * scaleX, 8f * scaleY)
                lineTo(34.5f * scaleX, 27f * scaleY)
                // Bottom curve connecting forward
                cubicTo(
                    34f * scaleX, 31f * scaleY,
                    36.5f * scaleX, 33.5f * scaleY,
                    41f * scaleX, 33f * scaleY
                )
                lineTo(47f * scaleX, 30f * scaleY)
            }
            drawPath(path = pathT, color = color, style = strokeStyle)

            // 't' Crossbar
            val pathTCross = Path().apply {
                moveTo(29f * scaleX, 17f * scaleY)
                lineTo(43f * scaleX, 15.8f * scaleY)
            }
            drawPath(path = pathTCross, color = color, style = strokeStyle)

            // --- Letter 'i' ---
            // Slanted downstroke and connection into first 'l'
            val pathI = Path().apply {
                moveTo(51.5f * scaleX, 16f * scaleY)
                lineTo(48.5f * scaleX, 28f * scaleY)
                cubicTo(
                    48f * scaleX, 31.5f * scaleY,
                    50.5f * scaleX, 33.5f * scaleY,
                    55f * scaleX, 32.5f * scaleY
                )
                lineTo(60f * scaleX, 29f * scaleY)
            }
            drawPath(path = pathI, color = color, style = strokeStyle)

            // Dot on 'i' (precisely positioned tittle)
            val dotCenter = androidx.compose.ui.geometry.Offset(
                x = 54f * scaleX,
                y = 9.5f * scaleY
            )
            drawCircle(
                color = color,
                radius = 1.6f * ((scaleX + scaleY) / 2f),
                center = dotCenter
            )

            // --- First 'l' ---
            // Tall graceful slanted stem
            val pathL1 = Path().apply {
                moveTo(68f * scaleX, 5f * scaleY)
                lineTo(63.5f * scaleX, 28f * scaleY)
                cubicTo(
                    63f * scaleX, 31.5f * scaleY,
                    65.5f * scaleX, 33.5f * scaleY,
                    70f * scaleX, 32.5f * scaleY
                )
                lineTo(76f * scaleX, 29f * scaleY)
            }
            drawPath(path = pathL1, color = color, style = strokeStyle)

            // --- Second 'l' ---
            // Matching tall stem with subtle signature terminal finish
            val pathL2 = Path().apply {
                moveTo(84f * scaleX, 5f * scaleY)
                lineTo(79.5f * scaleX, 28f * scaleY)
                cubicTo(
                    79f * scaleX, 32f * scaleY,
                    82f * scaleX, 34f * scaleY,
                    87f * scaleX, 32.5f * scaleY
                )
                // Soft signature terminal stroke
                cubicTo(
                    92f * scaleX, 31f * scaleY,
                    97f * scaleX, 28.5f * scaleY,
                    101f * scaleX, 26f * scaleY
                )
            }
            drawPath(path = pathL2, color = color, style = strokeStyle)
        }
    }
}
