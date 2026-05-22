package com.example.thepull.ui.game

import android.view.MotionEvent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.thepull.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GameCanvas(
    engine: GameEngine,
    reloadDelayMs: Long,
    onShoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    // Screen sizes
    var canvasWidth by remember { mutableStateOf(1080f) }
    var canvasHeight by remember { mutableStateOf(1920f) }

    // Touch & Drag state
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isReloading by remember { mutableStateOf(false) }

    // Screenshake state
    var screenshake by remember { mutableStateOf(0f) }
    var reloadProgress by remember { mutableStateOf(0f) }

    // Constants for projection
    val focalLength = 80f
    val horizonY = canvasHeight * 0.42f
    val centerScreenX = canvasWidth / 2f

    // Catapult Anchor point on screen
    val catapultAnchorX = centerScreenX
    val catapultAnchorY = canvasHeight - 200f
    val maxDragRadius = 250f

    // Projection helpers
    fun project3DTo2D(x: Float, y: Float, z: Float): Offset {
        val scale = focalLength / (focalLength + z)
        val px = centerScreenX + (x * scale * (canvasWidth / 160f))
        val pyGround = horizonY + (canvasHeight - horizonY) * scale
        val py = pyGround - (y * scale * (canvasHeight / 100f))
        return Offset(px, py)
    }

    fun getProjectedRadius(baseRadius: Float, z: Float): Float {
        val scale = focalLength / (focalLength + z)
        return baseRadius * scale * (canvasWidth / 160f)
    }

    // Ticking game frame updates + screenshake decay (integrated to avoid recompose loop)
    LaunchedEffect(Unit) {
        var lastTime = System.nanoTime()
        while (true) {
            val now = System.nanoTime()
            val dt = ((now - lastTime) / 1_000_000_000f).coerceAtMost(0.03f)
            lastTime = now
            engine.update(dt)
            if (screenshake > 0.1f) screenshake *= 0.85f else if (screenshake > 0f) screenshake = 0f
            delay(16) // ~60fps target
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    if (isReloading) return@pointerInteropFilter false

                    val touchX = event.x
                    val touchY = event.y

                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            // Only initiate drag if touching close to the catapult anchor
                            val dx = touchX - catapultAnchorX
                            val dy = touchY - catapultAnchorY
                            if (sqrt(dx * dx + dy * dy) < maxDragRadius) {
                                isDragging = true
                                dragX = dx.coerceIn(-maxDragRadius, maxDragRadius)
                                dragY = dy.coerceIn(0f, maxDragRadius) // Drag down only
                            }
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (isDragging) {
                                val dx = touchX - catapultAnchorX
                                val dy = touchY - catapultAnchorY
                                val dist = sqrt(dx * dx + dy * dy)
                                if (dist > maxDragRadius) {
                                    val angle = atan2(dy, dx)
                                    dragX = cos(angle) * maxDragRadius
                                    dragY = sin(angle) * maxDragRadius
                                } else {
                                    dragX = dx
                                    dragY = dy
                                }
                            }
                        }
                        MotionEvent.ACTION_UP -> {
                            if (isDragging) {
                                isDragging = false
                                // Launch projectile!
                                engine.fireProjectile(dragX, dragY)
                                onShoot()

                                // Trigger screenshake
                                val dragDist = sqrt(dragX * dragX + dragY * dragY)
                                screenshake = dragDist / 12f

                                // Reset drag positions
                                dragX = 0f
                                dragY = 0f

                                // Start Reload Cooldown
                                coroutineScope.launch {
                                    isReloading = true
                                    val startTime = System.currentTimeMillis()
                                    while (System.currentTimeMillis() - startTime < reloadDelayMs) {
                                        reloadProgress = (System.currentTimeMillis() - startTime).toFloat() / reloadDelayMs
                                        delay(16)
                                    }
                                    isReloading = false
                                    reloadProgress = 0f
                                }
                            }
                        }
                    }
                    true
                }
        ) {
            canvasWidth = size.width
            canvasHeight = size.height

            // Calculate active screenshake offset
            val shakeOffsetX = if (screenshake > 0) (Math.random() * 2 - 1).toFloat() * screenshake else 0f
            val shakeOffsetY = if (screenshake > 0) (Math.random() * 2 - 1).toFloat() * screenshake else 0f

            withTransform({
                translate(left = shakeOffsetX, top = shakeOffsetY)
            }) {
                // 1. Draw Environment background and sky
                drawSkyAndGround(engine.theme, horizonY, canvasWidth, canvasHeight)

                // 2. Draw Wind Indicator
                drawWindIndicator(engine.theme, engine.wind, canvasWidth, textMeasurer)

                // 3. Draw Active Targets
                engine.targets.forEach { target ->
                    if (!target.isDead) {
                        drawTarget(engine.theme, target, ::project3DTo2D, ::getProjectedRadius)
                    }
                }

                // 4. Draw Projectile Flight Dust Trails and Splashes
                engine.particles.forEach { part ->
                    val projOffset = project3DTo2D(part.x, part.y, part.z)
                    val projRad = getProjectedRadius(part.size, part.z)
                    if (projOffset.x in 0f..canvasWidth && projOffset.y in 0f..canvasHeight) {
                        drawCircle(
                            color = Color(part.color).copy(alpha = part.alpha),
                            radius = projRad,
                            center = projOffset
                        )
                    }
                }

                // 5. Draw Flight Projectiles
                engine.projectiles.forEach { proj ->
                    val projOffset = project3DTo2D(proj.x, proj.y, proj.z)
                    val projRad = getProjectedRadius(proj.radius, proj.z)
                    
                    // Draw shadow first
                    val shadowOffset = project3DTo2D(proj.x, 0f, proj.z)
                    val shadowRad = getProjectedRadius(proj.radius, proj.z)
                    drawOval(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(shadowOffset.x - shadowRad, shadowOffset.y - shadowRad * 0.4f),
                        size = Size(shadowRad * 2f, shadowRad * 0.8f)
                    )

                    // Draw projectile itself
                    drawProjectile(engine.theme, projOffset, projRad)
                }

                // 6. Draw Trajectory Line if Dragging
                if (isDragging) {
                    val points = engine.getTrajectoryPoints(dragX, dragY)
                    points.forEachIndexed { index, point ->
                        val pos2d = project3DTo2D(point.first, point.second, point.third)
                        val size = getProjectedRadius(1.2f, point.third)
                        val guideColor = when (engine.theme) {
                            GameSaveState.THEME_MEDIEVAL -> Color(0xFFD2B48C)
                            GameSaveState.THEME_MODERN -> Color(0xFFE0E0E0)
                            else -> Color(0xFF00FFFF).copy(alpha = 0.7f)
                        }
                        drawCircle(
                            color = guideColor,
                            radius = maxOf(2f, size),
                            center = pos2d
                        )
                    }
                }

                // 7. Draw Catapult (First Person view at the bottom)
                drawFirstPersonCatapult(
                    theme = engine.theme,
                    anchorX = catapultAnchorX,
                    anchorY = catapultAnchorY,
                    dragX = dragX,
                    dragY = dragY,
                    isReloading = isReloading,
                    reloadProgress = reloadProgress
                )

                // 8. Draw Text Popups (e.g. "+25 Gold")
                engine.popups.forEach { pop ->
                    val popOffset = project3DTo2D(pop.x, pop.y, pop.z)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = pop.text,
                        style = TextStyle(
                            color = Color(pop.color).copy(alpha = pop.alpha),
                            fontSize = 18.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        ),
                        topLeft = Offset(popOffset.x - 50f, popOffset.y - 30f)
                    )
                }
            }
        }
    }
}

// Environment Background Drawers
private fun DrawScope.drawSkyAndGround(theme: String, horizonY: Float, width: Float, height: Float) {
    when (theme) {
        GameSaveState.THEME_MEDIEVAL -> {
            // Sunset sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2C3E50), Color(0xFFD35400), Color(0xFFF39C12))
                ),
                size = Size(width, horizonY)
            )
            // Green pastures
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF27AE60), Color(0xFF1E824C))
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(width, height - horizonY)
            )
            // Draw distant castle elements procedurally
            drawDistantCastle(width, horizonY)
        }
        GameSaveState.THEME_MODERN -> {
            // Bright daylight sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2980B9), Color(0xFF6DD5FA), Color(0xFFFFFFFF))
                ),
                size = Size(width, horizonY)
            )
            // Tarmac/Grid shooting range
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFBDC3C7), Color(0xFF7F8C8D))
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(width, height - horizonY)
            )
            // Grid lines perspective
            drawRangeGrid(width, height, horizonY)
        }
        GameSaveState.THEME_FUTURISTIC -> {
            // Cyber space night
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                ),
                size = Size(width, horizonY)
            )
            // Synthwave grid ground
            drawRect(
                color = Color(0xFF050510),
                topLeft = Offset(0f, horizonY),
                size = Size(width, height - horizonY)
            )
            drawCyberGrid(width, height, horizonY)
        }
    }
}

private fun DrawScope.drawDistantCastle(width: Float, horizonY: Float) {
    val castleColor = Color(0xFF5A5A5A)
    val castlePath = Path().apply {
        moveTo(width * 0.4f, horizonY)
        lineTo(width * 0.4f, horizonY - 40f)
        lineTo(width * 0.42f, horizonY - 40f)
        lineTo(width * 0.42f, horizonY - 60f)
        lineTo(width * 0.44f, horizonY - 60f)
        lineTo(width * 0.44f, horizonY - 40f)
        lineTo(width * 0.46f, horizonY - 40f)
        lineTo(width * 0.46f, horizonY - 70f) // Tall tower
        lineTo(width * 0.49f, horizonY - 70f)
        lineTo(width * 0.49f, horizonY - 40f)
        lineTo(width * 0.52f, horizonY - 40f)
        lineTo(width * 0.52f, horizonY)
        close()
    }
    drawPath(castlePath, castleColor)
}

private fun DrawScope.drawRangeGrid(width: Float, height: Float, horizonY: Float) {
    val linePaint = Color(0x33FFFFFF)
    val totalLines = 11
    val startX = width / 2f

    // Perspective lines
    for (i in 0..totalLines) {
        val fraction = i.toFloat() / totalLines.toFloat()
        val bottomX = width * fraction
        drawLine(
            color = linePaint,
            start = Offset(startX, horizonY),
            end = Offset(bottomX, height),
            strokeWidth = 3f
        )
    }

    // Horizontal segments
    var currY = horizonY
    var offsetStep = 8f
    while (currY < height) {
        drawLine(
            color = linePaint,
            start = Offset(0f, currY),
            end = Offset(width, currY),
            strokeWidth = 2f
        )
        currY += offsetStep
        offsetStep *= 1.35f // Perspective spacing expansion
    }
}

private fun DrawScope.drawCyberGrid(width: Float, height: Float, horizonY: Float) {
    val gridColor = Color(0xFF00FFFF).copy(alpha = 0.4f)
    val neonPink = Color(0xFFFF007F).copy(alpha = 0.5f)
    val totalLines = 13
    val startX = width / 2f

    // Radial perspective lines
    for (i in 0..totalLines) {
        val fraction = i.toFloat() / totalLines.toFloat()
        val bottomX = width * fraction
        drawLine(
            color = gridColor,
            start = Offset(startX, horizonY),
            end = Offset(bottomX, height),
            strokeWidth = 4f
        )
    }

    // Neon horizon line
    drawLine(
        color = neonPink,
        start = Offset(0f, horizonY),
        end = Offset(width, horizonY),
        strokeWidth = 6f
    )

    // Horizontal perspective grid
    var currY = horizonY
    var offsetStep = 10f
    while (currY < height) {
        drawLine(
            color = gridColor,
            start = Offset(0f, currY),
            end = Offset(width, currY),
            strokeWidth = 2f
        )
        currY += offsetStep
        offsetStep *= 1.4f
    }
}

// Wind Indicator Drawer
private fun DrawScope.drawWindIndicator(theme: String, wind: Float, width: Float, textMeasurer: androidx.compose.ui.text.TextMeasurer) {
    val rightEdge = width - 40f
    val indicatorY = 120f
    val barHalfWidth = 100f
    
    // Background bar
    drawLine(
        color = Color.LightGray.copy(alpha = 0.5f),
        start = Offset(rightEdge - barHalfWidth * 2, indicatorY),
        end = Offset(rightEdge, indicatorY),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )

    // Center divider
    val centerBarX = rightEdge - barHalfWidth
    drawLine(
        color = Color.White,
        start = Offset(centerBarX, indicatorY - 12f),
        end = Offset(centerBarX, indicatorY + 12f),
        strokeWidth = 4f
    )

    // Active wind arrow/fill
    val windFillX = centerBarX + (wind / 4f) * barHalfWidth
    val windColor = if (wind < 0) Color(0xFFFF5722) else Color(0xFF03A9F4)
    
    drawLine(
        color = windColor,
        start = Offset(centerBarX, indicatorY),
        end = Offset(windFillX, indicatorY),
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )

    // Text Label
    val windSpeedText = "Wind: ${String.format("%.1f", abs(wind) * 5)} mph ${if (wind < 0) "Left" else "Right"}"
    val labelColor = when (theme) {
        GameSaveState.THEME_FUTURISTIC -> Color(0xFF00FFFF)
        else -> Color.White
    }

    drawText(
        textMeasurer = textMeasurer,
        text = windSpeedText,
        style = TextStyle(color = labelColor, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        topLeft = Offset(rightEdge - barHalfWidth * 2, indicatorY - 35f)
    )
}

// Target Drawer
private fun DrawScope.drawTarget(
    theme: String,
    target: GameTarget,
    project3D: (Float, Float, Float) -> Offset,
    projectRadius: (Float, Float) -> Float
) {
    val center2D = project3D(target.x, target.y, target.z)
    val radius2D = projectRadius(target.radius, target.z)

    if (center2D.x < -radius2D || center2D.x > size.width + radius2D || center2D.y < -radius2D || center2D.y > size.height + radius2D) {
        return // Off-screen culling
    }

    // Draw shadow on the ground first
    val shadowCenter = project3D(target.x, 0f, target.z)
    val shadowRad = projectRadius(target.radius, target.z)
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(shadowCenter.x - shadowRad, shadowCenter.y - shadowRad * 0.3f),
        size = Size(shadowRad * 2f, shadowRad * 0.6f)
    )

    when (theme) {
        GameSaveState.THEME_MEDIEVAL -> {
            // Draw Target board or Crow
            if (target.type == TargetType.DYNAMIC) {
                // Procedural Crow drawing (simple wing animation based on system time)
                val flap = sin(System.currentTimeMillis() * 0.01f) > 0
                val bodyColor = Color(0xFF2C3E50)
                
                // Wings
                val wingPath = Path().apply {
                    moveTo(center2D.x, center2D.y)
                    if (flap) {
                        lineTo(center2D.x - radius2D, center2D.y - radius2D * 0.8f)
                        lineTo(center2D.x, center2D.y - radius2D * 0.3f)
                        moveTo(center2D.x, center2D.y)
                        lineTo(center2D.x + radius2D, center2D.y - radius2D * 0.8f)
                        lineTo(center2D.x, center2D.y - radius2D * 0.3f)
                    } else {
                        lineTo(center2D.x - radius2D, center2D.y + radius2D * 0.4f)
                        lineTo(center2D.x, center2D.y - radius2D * 0.1f)
                        moveTo(center2D.x, center2D.y)
                        lineTo(center2D.x + radius2D, center2D.y + radius2D * 0.4f)
                        lineTo(center2D.x, center2D.y - radius2D * 0.1f)
                    }
                }
                drawPath(wingPath, bodyColor, style = Stroke(width = 4f))

                // Core body
                drawCircle(color = bodyColor, radius = radius2D * 0.4f, center = center2D)
                // Beak
                val beakPath = Path().apply {
                    val side = if (target.vx > 0) 1 else -1
                    moveTo(center2D.x + side * radius2D * 0.3f, center2D.y - radius2D * 0.1f)
                    lineTo(center2D.x + side * radius2D * 0.7f, center2D.y)
                    lineTo(center2D.x + side * radius2D * 0.3f, center2D.y + radius2D * 0.1f)
                    close()
                }
                drawPath(beakPath, Color(0xFFF39C12))
            } else if (target.type == TargetType.SPECIAL_EXPLOSIVE) {
                // Wooden Red Powder Barrel
                val barrelColor = Color(0xFFC0392B)
                drawRect(
                    color = barrelColor,
                    topLeft = Offset(center2D.x - radius2D * 0.7f, center2D.y - radius2D),
                    size = Size(radius2D * 1.4f, radius2D * 2f),
                )
                // Draw yellow TNT bands
                drawRect(
                    color = Color(0xFFF1C40F),
                    topLeft = Offset(center2D.x - radius2D * 0.7f, center2D.y - radius2D * 0.3f),
                    size = Size(radius2D * 1.4f, radius2D * 0.6f),
                )
            } else {
                // Static Wooden Shield target
                val rings = 3
                val ringColors = listOf(Color(0xFF8B4513), Color.White, Color(0xFFC0392B))
                for (i in 0 until rings) {
                    val r = radius2D * (1f - i.toFloat() / rings.toFloat())
                    drawCircle(color = ringColors[i], radius = r, center = center2D)
                }
                // Draw support stand leg (wooden post)
                drawLine(
                    color = Color(0xFF5C3317),
                    start = Offset(center2D.x, center2D.y + radius2D),
                    end = Offset(center2D.x, center2D.y + radius2D * 2f),
                    strokeWidth = radius2D * 0.15f
                )
            }
        }
        GameSaveState.THEME_MODERN -> {
            if (target.type == TargetType.DYNAMIC) {
                // Modern Drone target with propellers
                val droneBody = Color(0xFF34495E)
                // Center core
                drawRect(
                    color = droneBody,
                    topLeft = Offset(center2D.x - radius2D * 0.6f, center2D.y - radius2D * 0.2f),
                    size = Size(radius2D * 1.2f, radius2D * 0.4f)
                )
                // Wings & Rotors
                drawLine(color = droneBody, start = Offset(center2D.x - radius2D, center2D.y), end = Offset(center2D.x + radius2D, center2D.y), strokeWidth = 3f)
                drawCircle(color = Color.LightGray, radius = radius2D * 0.3f, center = Offset(center2D.x - radius2D, center2D.y), style = Stroke(width = 2f))
                drawCircle(color = Color.LightGray, radius = radius2D * 0.3f, center = Offset(center2D.x + radius2D, center2D.y), style = Stroke(width = 2f))
                // Sensor camera blinking red dot
                val blinking = sin(System.currentTimeMillis() * 0.015f) > 0
                drawCircle(color = if (blinking) Color.Red else Color.DarkGray, radius = radius2D * 0.12f, center = center2D)
            } else if (target.type == TargetType.SPECIAL_GOLD) {
                // Floating Golden Egg/Pouch
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFDF00), Color(0xFFD4AF37))),
                    radius = radius2D,
                    center = center2D
                )
                // sparkles
                drawStarSparkle(center2D, radius2D)
            } else if (target.type == TargetType.SPECIAL_EXPLOSIVE) {
                // Glowing Gas Canister
                drawRoundRect(
                    color = Color(0xFFE74C3C),
                    topLeft = Offset(center2D.x - radius2D * 0.6f, center2D.y - radius2D * 0.9f),
                    size = Size(radius2D * 1.2f, radius2D * 1.8f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                // Cap
                drawRect(
                    color = Color.DarkGray,
                    topLeft = Offset(center2D.x - radius2D * 0.25f, center2D.y - radius2D * 1.1f),
                    size = Size(radius2D * 0.5f, radius2D * 0.2f)
                )
            } else {
                // Modern target bullseye (Olympic style)
                val ringColors = listOf(Color.White, Color.Black, Color(0xFF3498DB), Color(0xFFE74C3C), Color(0xFFFFEB3B))
                for (i in ringColors.indices) {
                    val r = radius2D * (1f - i.toFloat() / ringColors.size.toFloat())
                    drawCircle(color = ringColors[i], radius = r, center = center2D)
                }
            }
        }
        GameSaveState.THEME_FUTURISTIC -> {
            // Holographic aesthetic
            val glowColor = when (target.type) {
                TargetType.SPECIAL_GOLD -> Color(0xFFFF00FF) // Cyber Magenta
                TargetType.SPECIAL_EXPLOSIVE -> Color(0xFFFF3333) // Danger Red
                else -> Color(0xFF00FFFF) // Cyber Cyan
            }
            
            // Draw holographic outer ring
            drawCircle(
                color = glowColor,
                radius = radius2D,
                center = center2D,
                style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
            )
            
            // Inner Core
            drawCircle(
                brush = Brush.radialGradient(listOf(glowColor.copy(alpha = 0.8f), Color.Transparent)),
                radius = radius2D * 0.5f,
                center = center2D
            )

            // Scanning crosshairs
            drawLine(color = glowColor, start = Offset(center2D.x - radius2D * 1.2f, center2D.y), end = Offset(center2D.x + radius2D * 1.2f, center2D.y), strokeWidth = 1.5f)
            drawLine(color = glowColor, start = Offset(center2D.x, center2D.y - radius2D * 1.2f), end = Offset(center2D.x, center2D.y + radius2D * 1.2f), strokeWidth = 1.5f)

            if (target.type == TargetType.DYNAMIC) {
                // Drone structure lines
                drawCircle(color = glowColor.copy(alpha = 0.3f), radius = radius2D * 0.3f, center = center2D)
            }
        }
    }
}

private fun DrawScope.drawStarSparkle(center: Offset, radius: Float) {
    val starPath = Path().apply {
        moveTo(center.x, center.y - radius * 1.1f)
        quadraticTo(center.x, center.y, center.x + radius * 1.1f, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius * 1.1f)
        quadraticTo(center.x, center.y, center.x - radius * 1.1f, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius * 1.1f)
        close()
    }
    drawPath(starPath, Color.White.copy(alpha = 0.9f))
}

// Projectile Drawer
private fun DrawScope.drawProjectile(theme: String, offset: Offset, radius: Float) {
    val r = maxOf(3f, radius)
    when (theme) {
        GameSaveState.THEME_MEDIEVAL -> {
            // Rough stone texture
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9E9E9E), Color(0xFF616161), Color(0xFF212121))
                ),
                radius = r,
                center = offset
            )
        }
        GameSaveState.THEME_MODERN -> {
            // Chrome shiny steel ball
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFDCDCDC), Color(0xFF708090), Color(0xFF2F4F4F)),
                    center = Offset(offset.x - r * 0.3f, offset.y - r * 0.3f)
                ),
                radius = r,
                center = offset
            )
        }
        GameSaveState.THEME_FUTURISTIC -> {
            // Neon glowing energy orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFF00FFFF), Color(0xFF00008B), Color.Transparent)
                ),
                radius = r,
                center = offset
            )
        }
    }
}

// First Person Catapult Renderer (Overlayed at bottom of viewport)
private fun DrawScope.drawFirstPersonCatapult(
    theme: String,
    anchorX: Float,
    anchorY: Float,
    dragX: Float,
    dragY: Float,
    isReloading: Boolean,
    reloadProgress: Float
) {
    val frameColor: Color
    val bandColor: Color
    val pouchColor: Color

    val frameWidth = size.width * 0.55f
    val pillarHeight = 350f
    
    val leftPillarX = anchorX - frameWidth / 2f
    val rightPillarX = anchorX + frameWidth / 2f
    val pillarTopY = anchorY - pillarHeight

    // Pouch location based on current drag state
    val currentPouchX = anchorX + dragX
    val currentPouchY = anchorY + dragY

    when (theme) {
        GameSaveState.THEME_MEDIEVAL -> {
            frameColor = Color(0xFF5C4033) // Dark oak wood
            bandColor = Color(0xFF8B7355)  // Hemp rope
            pouchColor = Color(0xFF3D2314) // Leather pouch

            // Draw wooden base structure
            // Diagonal supports
            drawLine(frameColor, Offset(leftPillarX, anchorY), Offset(leftPillarX + 70f, anchorY - 120f), strokeWidth = 35f, cap = StrokeCap.Round)
            drawLine(frameColor, Offset(rightPillarX, anchorY), Offset(rightPillarX - 70f, anchorY - 120f), strokeWidth = 35f, cap = StrokeCap.Round)

            // Main vertical wooden pillars
            drawLine(frameColor, Offset(leftPillarX, anchorY), Offset(leftPillarX, pillarTopY), strokeWidth = 45f, cap = StrokeCap.Round)
            drawLine(frameColor, Offset(rightPillarX, anchorY), Offset(rightPillarX, pillarTopY), strokeWidth = 45f, cap = StrokeCap.Round)
            
            // Draw cross beams
            drawLine(frameColor, Offset(leftPillarX, anchorY - 60f), Offset(rightPillarX, anchorY - 60f), strokeWidth = 35f)

            // Draw elastic ropes stretching to pouch
            if (!isReloading) {
                drawLine(bandColor, Offset(leftPillarX, pillarTopY + 30f), Offset(currentPouchX - 25f, currentPouchY), strokeWidth = 10f)
                drawLine(bandColor, Offset(rightPillarX, pillarTopY + 30f), Offset(currentPouchX + 25f, currentPouchY), strokeWidth = 10f)
            }

            // Draw projectile sitting in the pouch if not launched and not reloading
            if (!isReloading) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF9E9E9E), Color(0xFF424242))),
                    radius = 35f,
                    center = Offset(currentPouchX, currentPouchY)
                )
            }

            // Draw Leather Pouch
            drawRoundRect(
                color = pouchColor,
                topLeft = Offset(currentPouchX - 35f, currentPouchY - 20f),
                size = Size(70f, 40f),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }

        GameSaveState.THEME_MODERN -> {
            frameColor = Color(0xFF7F8C8D) // Anodized aluminum
            bandColor = Color(0xFFFF5722)  // High-tension latex orange
            pouchColor = Color(0xFF1C1C1C) // Synthetic rubber pouch

            // Draw modern metal prongs (V-slingshot style)
            val path = Path().apply {
                moveTo(anchorX - 50f, anchorY + 100f)
                quadraticTo(anchorX - 100f, anchorY, leftPillarX, pillarTopY)
                moveTo(anchorX + 50f, anchorY + 100f)
                quadraticTo(anchorX + 100f, anchorY, rightPillarX, pillarTopY)
            }
            drawPath(path, frameColor, style = Stroke(width = 30f, cap = StrokeCap.Round))

            // Draw orange latex bands
            if (!isReloading) {
                drawLine(bandColor, Offset(leftPillarX, pillarTopY + 10f), Offset(currentPouchX - 20f, currentPouchY), strokeWidth = 8f)
                drawLine(bandColor, Offset(rightPillarX, pillarTopY + 10f), Offset(currentPouchX + 20f, currentPouchY), strokeWidth = 8f)
            }

            // Draw Steel ball inside pouch
            if (!isReloading) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFC0C0C0), Color(0xFF555555)),
                        center = Offset(currentPouchX - 10f, currentPouchY - 10f)
                    ),
                    radius = 30f,
                    center = Offset(currentPouchX, currentPouchY)
                )
            }

            // Draw Rubber Pouch
            drawRoundRect(
                color = pouchColor,
                topLeft = Offset(currentPouchX - 30f, currentPouchY - 18f),
                size = Size(60f, 36f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }

        GameSaveState.THEME_FUTURISTIC -> {
            frameColor = Color(0xFF00D2FF) // Holographic neon cyan
            bandColor = Color(0xFFFF007F)  // Plasma energy band pink
            pouchColor = Color(0xFF0F0F2D) // Energy matrix core

            // Draw Railgun electromagnetic guides
            drawLine(Color(0xFF1E272C), Offset(leftPillarX, anchorY + 100f), Offset(leftPillarX, pillarTopY), strokeWidth = 35f, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E272C), Offset(rightPillarX, anchorY + 100f), Offset(rightPillarX, pillarTopY), strokeWidth = 35f, cap = StrokeCap.Round)

            // Neon overlays
            drawLine(frameColor, Offset(leftPillarX, anchorY + 50f), Offset(leftPillarX, pillarTopY), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(frameColor, Offset(rightPillarX, anchorY + 50f), Offset(rightPillarX, pillarTopY), strokeWidth = 10f, cap = StrokeCap.Round)

            // Draw energy charging arcs at the tips
            drawCircle(frameColor, radius = 15f, center = Offset(leftPillarX, pillarTopY), style = Stroke(width = 3f))
            drawCircle(frameColor, radius = 15f, center = Offset(rightPillarX, pillarTopY), style = Stroke(width = 3f))

            // Plasma bands stretching
            if (!isReloading) {
                drawLine(
                    brush = Brush.linearGradient(listOf(bandColor, Color.White, bandColor)),
                    start = Offset(leftPillarX, pillarTopY),
                    end = Offset(currentPouchX, currentPouchY),
                    strokeWidth = 6f
                )
                drawLine(
                    brush = Brush.linearGradient(listOf(bandColor, Color.White, bandColor)),
                    start = Offset(rightPillarX, pillarTopY),
                    end = Offset(currentPouchX, currentPouchY),
                    strokeWidth = 6f
                )
            }

            // Energy projectile loaded
            if (!isReloading) {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, Color(0xFF00FFFF), Color.Transparent)),
                    radius = 32f,
                    center = Offset(currentPouchX, currentPouchY)
                )
            }

            // Magnetic container field
            drawCircle(
                color = frameColor.copy(alpha = 0.5f),
                radius = 35f,
                center = Offset(currentPouchX, currentPouchY),
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f))
            )
        }
    }

    // Reload arc indicator drawn regardless of theme when reloading
    if (isReloading && reloadProgress > 0f) {
        val arcRadius = 52f
        val arcColor = when (theme) {
            GameSaveState.THEME_MEDIEVAL -> Color(0xFF8B7355)
            GameSaveState.THEME_MODERN -> Color(0xFFFF5722)
            else -> Color(0xFF00FFFF)
        }
        drawArc(
            color = arcColor.copy(alpha = 0.25f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(anchorX - arcRadius, anchorY - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = 5f)
        )
        drawArc(
            color = arcColor,
            startAngle = -90f,
            sweepAngle = 360f * reloadProgress,
            useCenter = false,
            topLeft = Offset(anchorX - arcRadius, anchorY - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
    }
}
