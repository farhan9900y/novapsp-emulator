package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlin.math.sin

/**
 * Animated XMB Wave Background
 * Simulates the iconic PSP XMB silk waves using real-time sinewave draws.
 */
@Composable
fun RetroWaveBackground(
    modifier: Modifier = Modifier,
    waveColor: Color = NeonCyan,
    isAnimated: Boolean = true
) {
    if (!isAnimated) {
        Box(modifier = modifier.background(DarkBackground))
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "XMBWave")
    
    // Wave phase animation offsets
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase1"
    )

    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "phase2"
    )

    Canvas(modifier = modifier.fillMaxSize().background(DarkBackground)) {
        val width = size.width
        val height = size.height

        val path1 = Path()
        val path2 = Path()

        path1.moveTo(0f, height * 0.5f)
        path2.moveTo(0f, height * 0.55f)

        // Plot sine wave curves across the screen width
        for (x in 0..width.toInt() step 5) {
            val relativeX = x.toFloat() / width
            
            // First wave harmonic
            val y1 = height * 0.5f + 
                    sin(relativeX * 2 * Math.PI + phase1).toFloat() * 90f * sin(relativeX * Math.PI).toFloat()
            path1.lineTo(x.toFloat(), y1)

            // Second wave harmonic (offset frequency and amplitude)
            val y2 = height * 0.56f + 
                    sin(relativeX * 3.5 * Math.PI + phase2).toFloat() * 60f * sin(relativeX * Math.PI).toFloat()
            path2.lineTo(x.toFloat(), y2)
        }

        // Draw flowing waves with translucent linear gradients
        drawPath(
            path = path1,
            color = waveColor.copy(alpha = 0.25f),
            style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 10f), 0f))
        )
        drawPath(
            path = path1,
            color = waveColor.copy(alpha = 0.45f),
            style = Stroke(width = 3f)
        )

        drawPath(
            path = path2,
            color = NeonMagenta.copy(alpha = 0.2f),
            style = Stroke(width = 8f, pathEffect = PathEffect.cornerPathEffect(50f))
        )
        drawPath(
            path = path2,
            color = NeonMagenta.copy(alpha = 0.4f),
            style = Stroke(width = 2.5f)
        )
    }
}

/**
 * Modern Glowing Metric HUD Panel
 */
@Composable
fun DashboardMetricMeter(
    title: String,
    value: String,
    percentage: Float, // 0.0f to 1.0f
    badge: String? = null,
    glowColor: Color = NeonCyan,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(DarkSurfaceVariant.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .border(1.dp, glowColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    color = GrayText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .background(glowColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, glowColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            color = glowColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = value,
                    color = WhiteMain,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.alignByBaseline()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Glowing percentage bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percentage.coerceIn(0.01f, 1.0f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(glowColor.copy(alpha = 0.6f), glowColor)
                            )
                        )
                        .drawBehind {
                            drawRect(
                                color = glowColor,
                                alpha = 0.35f,
                                blendMode = BlendMode.Screen
                            )
                        }
                )
            }
        }
    }
}

/**
 * Tactile Controller HUD Action Button with dynamic lighting
 */
@Composable
fun VirtualOnScreenButton(
    label: String,
    icon: ImageVector? = null,
    color: Color = NeonCyan,
    size: Dp = 62.dp,
    onPressedState: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "PressScale"
    )

    val shadowElevation by animateDpAsState(
        targetValue = if (isPressed) 0.dp else 4.dp,
        label = "Elev"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(shadowElevation, CircleShape)
            .scale(scale)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (isPressed) {
                        listOf(color.copy(alpha = 0.4f), color.copy(alpha = 0.15f))
                    } else {
                        listOf(DarkSurface.copy(alpha = 0.9f), DarkBackground.copy(alpha = 0.95f))
                    }
                )
            )
            .border(
                width = if (isPressed) 2.5.dp else 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(color, color.copy(alpha = 0.3f))
                ),
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        onPressedState(true)
                        try {
                            awaitRelease()
                        } finally {
                            isPressed = false
                            onPressedState(false)
                        }
                    }
                )
            }
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Text(
                text = label,
                color = color,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        // Concentric decorative retro rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = color.copy(alpha = 0.08f),
                radius = (size.toPx() / 2f) * 0.8f,
                style = Stroke(width = 1f)
            )
        }
    }
}

/**
 * 3D-Card Tilt effect wrapper helper
 */
private fun Modifier.scale(scale: Float) = this.graphicsLayer(scaleX = scale, scaleY = scale)
