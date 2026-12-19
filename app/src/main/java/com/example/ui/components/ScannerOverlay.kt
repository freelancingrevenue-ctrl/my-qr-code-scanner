package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.IndigoAccent

@Composable
fun ScannerOverlay(
    modifier: Modifier = Modifier,
    isScanning: Boolean = true,
    overlayColor: Color = Color(0x99000000),
    cornerColor: Color = CyanPrimary,
    laserColor: Color = CyanPrimary
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner_animation")

    // Smooth sinusoidal/cubic vertical sweep between 6% and 94% of the viewfinder height
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserProgress"
    )

    // Subtle optical breathing pulse for HUD brackets and reticle
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticlePulse"
    )

    // Smooth fade transition when scanning pauses (e.g. barcode captured or sheet opened)
    val scanAlpha by animateFloatAsState(
        targetValue = if (isScanning) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "scanAlpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            // Calculate square scan window in optical center
            val boxSize = (canvasWidth.coerceAtMost(canvasHeight) * 0.72f).coerceAtLeast(240.dp.toPx())
            val left = (canvasWidth - boxSize) / 2f
            val top = (canvasHeight - boxSize) / 2.2f
            val right = left + boxSize
            val bottom = top + boxSize
            val cornerRadius = 24.dp.toPx()
            val cornerLength = 36.dp.toPx()
            val strokeWidth = 5.dp.toPx()

            // Draw darkened background with transparent cutout
            val backgroundPath = Path().apply {
                addRect(Rect(0f, 0f, canvasWidth, canvasHeight))
            }
            val cutoutPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
                    )
                )
            }

            drawPath(
                path = Path.combine(
                    operation = PathOperation.Difference,
                    path1 = backgroundPath,
                    path2 = cutoutPath
                ),
                color = overlayColor
            )

            // Draw subtle frame border
            drawRoundRect(
                color = Color.White.copy(alpha = 0.2f),
                topLeft = Offset(left, top),
                size = Size(boxSize, boxSize),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Precision HUD elements inside the viewfinder (subtle optical reticle)
            val centerX = (left + right) / 2f
            val centerY = (top + bottom) / 2f
            val reticleSize = 10.dp.toPx()
            val reticleColor = Color.White.copy(alpha = 0.3f * pulseAlpha)

            // Center crosshair (+)
            drawLine(
                color = reticleColor,
                start = Offset(centerX - reticleSize, centerY),
                end = Offset(centerX + reticleSize, centerY),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = reticleColor,
                start = Offset(centerX, centerY - reticleSize),
                end = Offset(centerX, centerY + reticleSize),
                strokeWidth = 1.2.dp.toPx()
            )

            // Precision alignment tick marks at 25%, 50%, 75% along side borders
            val tickLengths = 6.dp.toPx()
            val tickColor = cornerColor.copy(alpha = 0.22f * pulseAlpha)
            val tickFractions = floatArrayOf(0.25f, 0.5f, 0.75f)
            for (frac in tickFractions) {
                val tickY = top + (boxSize * frac)
                // Left border ticks
                drawLine(
                    color = tickColor,
                    start = Offset(left + 2.dp.toPx(), tickY),
                    end = Offset(left + 2.dp.toPx() + tickLengths, tickY),
                    strokeWidth = 1.2.dp.toPx()
                )
                // Right border ticks
                drawLine(
                    color = tickColor,
                    start = Offset(right - 2.dp.toPx(), tickY),
                    end = Offset(right - 2.dp.toPx() - tickLengths, tickY),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Draw 4 distinct glowing corner brackets
            // Top-Left
            val tlPath = Path().apply {
                moveTo(left, top + cornerLength)
                lineTo(left, top + cornerRadius)
                quadraticTo(left, top, left + cornerRadius, top)
                lineTo(left + cornerLength, top)
            }
            // Top-Right
            val trPath = Path().apply {
                moveTo(right - cornerLength, top)
                lineTo(right - cornerRadius, top)
                quadraticTo(right, top, right, top + cornerRadius)
                lineTo(right, top + cornerLength)
            }
            // Bottom-Left
            val blPath = Path().apply {
                moveTo(left, bottom - cornerLength)
                lineTo(left, bottom - cornerRadius)
                quadraticTo(left, bottom, left + cornerRadius, bottom)
                lineTo(left + cornerLength, bottom)
            }
            // Bottom-Right
            val brPath = Path().apply {
                moveTo(right - cornerLength, bottom)
                lineTo(right - cornerRadius, bottom)
                quadraticTo(right, bottom, right, bottom - cornerRadius)
                lineTo(right, bottom - cornerLength)
            }

            // Layer 1: Soft Ambient Corner Glow
            val cornerGlowColor = cornerColor.copy(alpha = 0.22f * pulseAlpha)
            val glowWidth = strokeWidth * 1.8f
            drawPath(path = tlPath, color = cornerGlowColor, style = Stroke(width = glowWidth, cap = StrokeCap.Round))
            drawPath(path = trPath, color = cornerGlowColor, style = Stroke(width = glowWidth, cap = StrokeCap.Round))
            drawPath(path = blPath, color = cornerGlowColor, style = Stroke(width = glowWidth, cap = StrokeCap.Round))
            drawPath(path = brPath, color = cornerGlowColor, style = Stroke(width = glowWidth, cap = StrokeCap.Round))

            // Layer 2: Sharp Corner Brackets
            val sharpCornerColor = cornerColor.copy(alpha = 0.95f)
            drawPath(path = tlPath, color = sharpCornerColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
            drawPath(path = trPath, color = sharpCornerColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
            drawPath(path = blPath, color = sharpCornerColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
            drawPath(path = brPath, color = sharpCornerColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))

            // Draw Professional Multi-Layer Animated Scan Line Overlay
            if (scanAlpha > 0.01f) {
                val laserY = top + (boxSize * laserProgress)
                val laserMargin = 10.dp.toPx()
                val curtainHeight = 44.dp.toPx()

                // Clip the sweep light effects strictly within the rounded viewfinder window
                clipPath(path = cutoutPath) {
                    // 1. Radiant Sweeping Light Curtain (Vertical Gradient Ambient Field)
                    val curtainBrush = Brush.verticalGradient(
                        colors = listOf(
                            laserColor.copy(alpha = 0f),
                            laserColor.copy(alpha = 0.04f * scanAlpha),
                            laserColor.copy(alpha = 0.16f * scanAlpha),
                            laserColor.copy(alpha = 0.04f * scanAlpha),
                            laserColor.copy(alpha = 0f)
                        ),
                        startY = laserY - curtainHeight,
                        endY = laserY + curtainHeight
                    )

                    drawRect(
                        brush = curtainBrush,
                        topLeft = Offset(left, laserY - curtainHeight),
                        size = Size(boxSize, curtainHeight * 2f)
                    )

                    // 2. Wide Outer Ambient Glow Beam
                    val outerGlowBrush = Brush.horizontalGradient(
                        colors = listOf(
                            laserColor.copy(alpha = 0f),
                            laserColor.copy(alpha = 0.15f * scanAlpha),
                            laserColor.copy(alpha = 0.35f * scanAlpha),
                            laserColor.copy(alpha = 0.15f * scanAlpha),
                            laserColor.copy(alpha = 0f)
                        ),
                        startX = left + laserMargin,
                        endX = right - laserMargin
                    )

                    drawLine(
                        brush = outerGlowBrush,
                        start = Offset(left + laserMargin, laserY),
                        end = Offset(right - laserMargin, laserY),
                        strokeWidth = 10.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // 3. Medium Luminous Beam Body with Cyan-to-Indigo Shift
                    val midBrush = Brush.horizontalGradient(
                        colors = listOf(
                            laserColor.copy(alpha = 0f),
                            laserColor.copy(alpha = 0.6f * scanAlpha),
                            IndigoAccent.copy(alpha = 0.85f * scanAlpha),
                            laserColor.copy(alpha = 0.6f * scanAlpha),
                            laserColor.copy(alpha = 0f)
                        ),
                        startX = left + laserMargin,
                        endX = right - laserMargin
                    )

                    drawLine(
                        brush = midBrush,
                        start = Offset(left + laserMargin, laserY),
                        end = Offset(right - laserMargin, laserY),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // 4. Razor-Sharp Ultra-Bright White Core Beam
                    val coreBrush = Brush.horizontalGradient(
                        colors = listOf(
                            laserColor.copy(alpha = 0f),
                            laserColor.copy(alpha = 0.6f * scanAlpha),
                            Color.White.copy(alpha = 0.95f * scanAlpha),
                            laserColor.copy(alpha = 0.6f * scanAlpha),
                            laserColor.copy(alpha = 0f)
                        ),
                        startX = left + laserMargin,
                        endX = right - laserMargin
                    )

                    drawLine(
                        brush = coreBrush,
                        start = Offset(left + laserMargin, laserY),
                        end = Offset(right - laserMargin, laserY),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // 5. Optical End-Point Pips & Center Tracker
                    // Left and right laser emitter pips
                    drawCircle(
                        color = laserColor.copy(alpha = 0.85f * scanAlpha),
                        radius = 2.5.dp.toPx(),
                        center = Offset(left + laserMargin + 6.dp.toPx(), laserY)
                    )
                    drawCircle(
                        color = laserColor.copy(alpha = 0.85f * scanAlpha),
                        radius = 2.5.dp.toPx(),
                        center = Offset(right - laserMargin - 6.dp.toPx(), laserY)
                    )

                    // Center focus dot with glowing halo
                    drawCircle(
                        color = laserColor.copy(alpha = 0.35f * scanAlpha),
                        radius = 5.dp.toPx(),
                        center = Offset(centerX, laserY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f * scanAlpha),
                        radius = 2.dp.toPx(),
                        center = Offset(centerX, laserY)
                    )
                }
            }
        }
    }
}

