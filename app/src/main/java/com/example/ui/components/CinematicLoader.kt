package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * FrameShift "optical aperture" loader.
 * Two counter-rotating arcs orbit a soft glowing core, so waiting feels intentional
 * instead of showing a plain spinner.
 */
@Composable
fun CinematicLoader(
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 64.dp,
    accent: Color = Color(0xFF38BDF8),
) {
    val transition = rememberInfiniteTransition(label = "cinematicLoader")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "loaderRotation",
    )
    val reverseRotation by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1750, easing = LinearEasing)),
        label = "loaderReverse",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loaderPulse",
    )
    val glow by transition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loaderGlow",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (this.size.minDimension * 0.065f).coerceAtLeast(2.2f)
                val outerPad = stroke
                val outerSize = Size(
                    this.size.width - outerPad * 2f,
                    this.size.height - outerPad * 2f,
                )
                val outerTopLeft = Offset(outerPad, outerPad)

                // Soft halo + glass track
                drawCircle(
                    color = accent.copy(alpha = glow),
                    radius = this.size.minDimension * 0.44f,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = this.size.minDimension * 0.36f,
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                // Main sweeping aperture arc
                rotate(rotation) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to accent.copy(alpha = 0f),
                            0.5f to accent.copy(alpha = 0.55f),
                            1f to accent,
                        ),
                        startAngle = -90f,
                        sweepAngle = 235f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }

                // Counter-rotating inner arc for depth
                val innerPad = outerPad + stroke * 2.2f
                val innerSize = Size(
                    this.size.width - innerPad * 2f,
                    this.size.height - innerPad * 2f,
                )
                rotate(reverseRotation) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.7f),
                        startAngle = 20f,
                        sweepAngle = 85f,
                        useCenter = false,
                        topLeft = Offset(innerPad, innerPad),
                        size = innerSize,
                        style = Stroke(width = stroke * 0.55f, cap = StrokeCap.Round),
                    )
                }

                // Optical core
                drawCircle(color = accent, radius = stroke * 0.85f)
            }
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.1.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.9f),
            )
        }
    }
}
