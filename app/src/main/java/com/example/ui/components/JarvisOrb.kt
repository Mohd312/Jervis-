package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.model.VoiceState
import com.example.ui.theme.LocalJarvisColors
import kotlin.math.sin

@Composable
fun JarvisOrbConsole(
    voiceState: VoiceState,
    rmsLevel: Float,
    partialTranscript: String,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val jarvisColors = LocalJarvisColors.current
    val transition = rememberInfiniteTransition(label = "jarvis_orb")

    val slowRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (voiceState == VoiceState.PROCESSING) 2800 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rotation"
    )

    val reverseRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reverse_rotation"
    )

    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.LISTENING -> 600
                    VoiceState.SPEAKING -> 700
                    VoiceState.PROCESSING -> 450
                    VoiceState.IDLE -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val coreColor = when (voiceState) {
        VoiceState.LISTENING -> jarvisColors.orbCore
        VoiceState.PROCESSING -> jarvisColors.goldAccent
        VoiceState.SPEAKING -> jarvisColors.success
        VoiceState.IDLE -> jarvisColors.orbCore
    }
    val secondaryColor = jarvisColors.orbHalo

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOrbClick
                )
                .testTag("jarvis_orb_button")
                .semantics {
                    contentDescription = when (voiceState) {
                        VoiceState.IDLE -> "Activate JARVIS voice assistant"
                        VoiceState.LISTENING -> "Listening, tap to stop"
                        VoiceState.PROCESSING -> "JARVIS processing command"
                        VoiceState.SPEAKING -> "JARVIS speaking, tap to interrupt"
                    }
                }
        ) {
            Canvas(modifier = Modifier.size(164.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.36f * (pulse + rmsLevel * 0.14f)

                // Ambient Radial Halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            coreColor.copy(alpha = 0.28f),
                            secondaryColor.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.50f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = center
                )

                // Outer segmented arc reactor ring
                rotate(degrees = slowRotation, pivot = center) {
                    val arcRadius = baseRadius * 1.24f
                    for (i in 0 until 4) {
                        drawArc(
                            color = coreColor.copy(alpha = 0.72f),
                            startAngle = i * 90f + 10f,
                            sweepAngle = 56f,
                            useCenter = false,
                            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                            size = Size(arcRadius * 2f, arcRadius * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Counter-rotating inner precision ring
                rotate(degrees = reverseRotation, pivot = center) {
                    val innerRadius = baseRadius * 0.98f
                    for (i in 0 until 6) {
                        drawArc(
                            color = secondaryColor.copy(alpha = 0.85f),
                            startAngle = i * 60f + 8f,
                            sweepAngle = 32f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                            size = Size(innerRadius * 2f, innerRadius * 2f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Glowing nucleus
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            coreColor.copy(alpha = 0.85f),
                            secondaryColor.copy(alpha = 0.55f),
                            coreColor.copy(alpha = 0.18f)
                        ),
                        center = center,
                        radius = baseRadius * 0.72f
                    ),
                    radius = baseRadius * 0.72f,
                    center = center
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (voiceState) {
                            VoiceState.LISTENING -> Icons.Default.Stop
                            VoiceState.SPEAKING -> Icons.Default.GraphicEq
                            else -> Icons.Default.Mic
                        },
                        contentDescription = null,
                        tint = coreColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live Voice Waveform Bar Visualizer
        VoiceWaveformStrip(
            active = voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING || voiceState == VoiceState.PROCESSING,
            rmsLevel = rmsLevel,
            phase = wavePhase,
            accentColor = coreColor
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (voiceState) {
                    VoiceState.IDLE -> "TAP ORB TO SPEAK"
                    VoiceState.LISTENING -> "LISTENING • TAP TO STOP"
                    VoiceState.PROCESSING -> "ANALYZING COMMAND"
                    VoiceState.SPEAKING -> "SPEAKING • TAP TO INTERRUPT"
                },
                style = MaterialTheme.typography.labelMedium,
                color = coreColor
            )
        }

        if (partialTranscript.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"$partialTranscript\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VoiceWaveformStrip(
    active: Boolean,
    rmsLevel: Float,
    phase: Float,
    accentColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth(0.65f)
            .height(26.dp)
    ) {
        val barCount = 24
        val spacing = size.width / barCount
        val barWidth = spacing * 0.48f
        val maxH = size.height
        for (i in 0 until barCount) {
            val norm = if (active) {
                val wave = (sin(phase + i * 0.45f) + 1f) / 2f
                (0.22f + wave * (0.45f + rmsLevel * 0.35f)).coerceIn(0.15f, 1f)
            } else {
                0.16f
            }
            val barH = maxH * norm
            val x = i * spacing + (spacing - barWidth) / 2f
            val y = (maxH - barH) / 2f
            drawRoundRect(
                color = accentColor.copy(alpha = if (active) 0.85f else 0.30f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
