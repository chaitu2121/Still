package com.example.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.app.NotificationCompat
import com.example.time.FocusSessionSnapshot
import com.example.time.SessionState

/**
 * Builds the native Android 16 / OPPO ColorOS Live Update [NotificationCompat.ProgressStyle]
 * and dynamic circular timer emblem for STILL's active Focus/Break sessions.
 *
 * Uses the Progress-Centric + Chronometer Live Update pipeline (NOT MediaSession) so
 * ColorOS renders a genuine Timer & Progress Live Alert capsule instead of a Music Player UI.
 */
class StillLiveAlertManager(
    private val context: Context
) {

    /**
     * Constructs a [NotificationCompat.ProgressStyle] with 4 segments (25% each) and
     * 3 mindful milestone points (25%, 50%, 75%) matching STILL's session milestones.
     */
    fun buildTimerProgressStyle(snapshot: FocusSessionSnapshot): NotificationCompat.ProgressStyle {
        val isFocus = snapshot.mode == "FOCUS"
        val isRunning = snapshot.state == SessionState.RUNNING

        val activeColor = if (isFocus) {
            Color.parseColor("#E07A5F") // Warm Terracotta Focus
        } else {
            Color.parseColor("#81B29A") // Serene Sage Break
        }
        val completedPointColor = if (isFocus) {
            Color.parseColor("#F4A261")
        } else {
            Color.parseColor("#A8DADC")
        }
        val upcomingColor = Color.parseColor("#38FFFFFF")

        val totalMs = snapshot.configuredDurationMillis.coerceAtLeast(1L)
        val elapsedMs = snapshot.calculatedElapsedMillis.coerceIn(0L, totalMs)
        val progressPermille = ((elapsedMs * 1000L) / totalMs).toInt().coerceIn(0, 1000)

        val segments = listOf(
            NotificationCompat.ProgressStyle.Segment(250).setColor(
                if (progressPermille >= 10) activeColor else upcomingColor
            ),
            NotificationCompat.ProgressStyle.Segment(250).setColor(
                if (progressPermille >= 250) activeColor else upcomingColor
            ),
            NotificationCompat.ProgressStyle.Segment(250).setColor(
                if (progressPermille >= 500) activeColor else upcomingColor
            ),
            NotificationCompat.ProgressStyle.Segment(250).setColor(
                if (progressPermille >= 750) activeColor else upcomingColor
            )
        )

        val points = listOf(
            NotificationCompat.ProgressStyle.Point(250).setColor(
                if (progressPermille >= 250) completedPointColor else upcomingColor
            ),
            NotificationCompat.ProgressStyle.Point(500).setColor(
                if (progressPermille >= 500) completedPointColor else upcomingColor
            ),
            NotificationCompat.ProgressStyle.Point(750).setColor(
                if (progressPermille >= 750) completedPointColor else upcomingColor
            )
        )

        return NotificationCompat.ProgressStyle()
            .setStyledByProgress(true)
            .setProgressIndeterminate(false)
            .setProgress(progressPermille)
            .setProgressSegments(segments)
            .setProgressPoints(points)
    }

    /**
     * Renders a crisp 192x192 Obsidian & Mode-Accent circular timer progress emblem
     * for the Live Update notification card and ColorOS capsule badge.
     */
    fun renderCapsuleEmblemBitmap(snapshot: FocusSessionSnapshot): Bitmap {
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val isFocus = snapshot.mode == "FOCUS"
        val accentColor = if (isFocus) Color.parseColor("#E07A5F") else Color.parseColor("#81B29A")
        val accentGlow = if (isFocus) Color.parseColor("#38E07A5F") else Color.parseColor("#3881B29A")
        val obsidianBg = Color.parseColor("#0D0F14")
        val trackColor = Color.parseColor("#26FFFFFF")

        val cx = size / 2f
        val cy = size / 2f

        // 1. Deep Obsidian circular timer badge background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = obsidianBg
        }
        canvas.drawCircle(cx, cy, size * 0.48f, bgPaint)

        // 2. Subtle inner ambient halo
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = accentGlow
        }
        canvas.drawCircle(cx, cy, size * 0.34f, glowPaint)

        // 3. Timer progress track ring
        val strokeWidth = 14f
        val inset = 22f
        val arcRect = RectF(inset, inset, size - inset, size - inset)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = trackColor
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawOval(arcRect, trackPaint)

        // 4. Remaining countdown arc
        val total = snapshot.configuredDurationMillis.coerceAtLeast(1L)
        val remainingFraction = (snapshot.calculatedRemainingMillis.toFloat() / total.toFloat()).coerceIn(0.04f, 1.0f)
        val sweepAngle = remainingFraction * 360f
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = accentColor
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcRect, -90f, sweepAngle, false, progressPaint)

        // 5. Center minutes readout
        val remainingMinutes = ((snapshot.calculatedRemainingMillis + 59_999L) / 60_000L).coerceAtLeast(0L)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val fontMetrics = textPaint.fontMetrics
        val textY = cy - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText("${remainingMinutes}m", cx, textY, textPaint)

        return bitmap
    }
}
