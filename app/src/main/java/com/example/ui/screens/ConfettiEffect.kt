package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.GoldAccent
import java.util.Random
import kotlin.math.sin

@Composable
fun ConfettiEffect(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    
    // Smooth continuous animation progress
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        
        // Beautiful, bright and highly festive premium palette
        val colors = listOf(
            Color(0xFFFFD700), // Gold
            Color(0xFF10B981), // Emerald Green
            Color(0xFF06B6D4), // Cyan
            Color(0xFF8B5CF6), // Violet
            Color(0xFFF43F5E), // Rose Red
            Color(0xFFF59E0B), // Warm Amber
            Color(0xFFEC4899), // Hot Pink
            Color(0xFF3B82F6)  // Bright Blue
        )
        
        // Render 120 diverse confetti particles with beautiful, dynamic physics
        for (i in 0..120) {
            val random = Random(i.toLong() * 37)
            
            // Randomize starting horizontal position
            val startX = random.nextFloat() * width
            
            // Diverse vertical falling speed (moderate and natural)
            val speedY = 120f + random.nextFloat() * 240f
            
            // Elegant horizontal swaying parameters (removes the straight vertical lines)
            val swayAmplitude = 30f + random.nextFloat() * 70f
            val swayFrequency = 2f * 3.14159f * (1f + random.nextFloat() * 2f)
            val swayPhase = random.nextFloat() * 2f * 3.14159f
            
            // Initial vertical offset so particles are scattered across the screen height
            val initialYOffset = random.nextFloat() * height
            val y = (progress * speedY + initialYOffset) % height
            
            // Dynamic X position with beautiful wave-like swaying
            val currentSway = sin(progress * swayFrequency + swayPhase) * swayAmplitude
            val x = (startX + currentSway + width) % width
            
            // Continuous rotation angle
            val rotationSpeed = 180f + random.nextFloat() * 540f
            val initialRotation = random.nextFloat() * 360f
            val rotationAngle = (progress * rotationSpeed + initialRotation) % 360f
            
            // Shape properties
            val color = colors[random.nextInt(colors.size)]
            val sizePx = 12f + random.nextFloat() * 16f
            val shapeType = random.nextInt(4) // 0: Rect, 1: Circle, 2: Ribbon/Pill, 3: Triangle
            
            // Dynamic alpha fade-out at the very top and very bottom for realism
            val alpha = when {
                y < 50f -> (y / 50f) * 0.9f
                y > height - 100f -> ((height - y) / 100f) * 0.9f
                else -> 0.9f
            }.coerceIn(0.1f, 0.9f)

            rotate(degrees = rotationAngle, pivot = Offset(x, y)) {
                when (shapeType) {
                    0 -> { // Elegant Square
                        drawRect(
                            color = color,
                            topLeft = Offset(x - sizePx / 2, y - sizePx / 2),
                            size = Size(sizePx, sizePx),
                            alpha = alpha
                        )
                    }
                    1 -> { // Shiny Circle Dot
                        drawCircle(
                            color = color,
                            center = Offset(x, y),
                            radius = sizePx / 2,
                            alpha = alpha
                        )
                    }
                    2 -> { // Swaying Ribbon Pill
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x - sizePx / 4, y - sizePx),
                            size = Size(sizePx / 2, sizePx * 2),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(sizePx / 4),
                            alpha = alpha
                        )
                    }
                    3 -> { // Perfect Triangle Sparkle
                        val path = Path().apply {
                            moveTo(x, y - sizePx / 2)
                            lineTo(x - sizePx / 2, y + sizePx / 2)
                            lineTo(x + sizePx / 2, y + sizePx / 2)
                            close()
                        }
                        drawPath(
                            path = path,
                            color = color,
                            alpha = alpha
                        )
                    }
                }
            }
        }
    }
}
