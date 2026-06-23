package com.example.ui.screens

import android.media.ToneGenerator
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.gestures.detectDragGestures
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.ui.VirtualOnScreenButton
import com.example.ui.theme.*
import com.example.ui.viewmodel.PspViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun EmulatorSimulatorScreen(
    viewModel: PspViewModel,
    modifier: Modifier = Modifier
) {
    val game by viewModel.runningGame.collectAsState()
    val isFastForward by viewModel.isFastForward.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    
    // Telemetry Monitors
    val liveFps by viewModel.fps.collectAsState()
    val liveGpu by viewModel.gpuUsage.collectAsState()
    val liveRam by viewModel.ramUsage.collectAsState()
    val batteryLvl by viewModel.batteryLevel.collectAsState()

    val currentScreen by viewModel.currentScreen.collectAsState()

    // Save States Data
    val gameId = game?.id ?: ""
    val saveStates by viewModel.getSaveStates(gameId).collectAsState(initial = emptyList())

    // Dialogue menus
    var showStateMenu by remember { mutableStateOf(false) }
    var selectedSaveForDetails by remember { mutableStateOf<GameSaveState?>(null) }
    var showSaveNotification by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    if (game == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            Text("No loaded simulation. Directing back...", color = GrayText)
        }
        LaunchedEffect(Unit) { viewModel.navigateTo("homescreen") }
        return
    }

    // Launch save alerts internally
    val alerts by viewModel.statusAlerts.collectAsState()
    LaunchedEffect(alerts) {
        alerts?.let {
            showSaveNotification = it
            viewModel.clearAlert()
            scope.launch {
                delay(2000)
                showSaveNotification = null
            }
        }
    }

    // Simulation Clock for gameplay Canvas
    val infiniteTransition = rememberInfiniteTransition(label = "simClock")
    val animTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "animTime"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(12.dp)
    ) {
        // Landscape Emulator Title and Controller Mapping Overlay button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.stopGame() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Exit to Menu", tint = NeonMagenta)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "NovaPSP Simulator Active",
                        color = GrayText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = game!!.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Quick emulator controllers row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = { viewModel.setFastForward(!isFastForward) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isFastForward) NeonYellow.copy(alpha = 0.2f) else DarkSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (isFastForward) Icons.Default.FastForward else Icons.Default.PlayArrow,
                        contentDescription = "Fast Forward",
                        tint = if (isFastForward) NeonYellow else Color.White
                    )
                }

                IconButton(
                    onClick = { showStateMenu = true },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = DarkSurfaceVariant)
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save Slots", tint = NeonCyan)
                }

                IconButton(
                    onClick = { viewModel.toggleMute() },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isMuted) NeonMagenta.copy(alpha = 0.2f) else DarkSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Mute sound",
                        tint = if (isMuted) NeonMagenta else Color.White
                    )
                }
            }
        }

        // Layout representing the classic PSP Handheld bezel/body
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF0F1015), RoundedCornerShape(24.dp))
                .border(2.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT PSP SECTION: D-Pad & Analog Stick
            Column(
                modifier = Modifier
                    .weight(0.24f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceAround,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Retro D-Pad (Up, Down, Left, Right directional buttons)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(Color(0xFF14151C), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // DPad Up Button
                    VirtualOnScreenButton(
                        label = "▲",
                        color = Color.White,
                        size = 32.dp,
                        onPressedState = { if (it) viewModel.triggerVibe(15) },
                        modifier = Modifier.align(Alignment.TopCenter).padding(2.dp)
                    )
                    // DPad Left Button
                    VirtualOnScreenButton(
                        label = "◀",
                        color = Color.White,
                        size = 32.dp,
                        onPressedState = { if (it) viewModel.triggerVibe(15) },
                        modifier = Modifier.align(Alignment.CenterStart).padding(2.dp)
                    )
                    // DPad Right Button
                    VirtualOnScreenButton(
                        label = "▶",
                        color = Color.White,
                        size = 32.dp,
                        onPressedState = { if (it) viewModel.triggerVibe(15) },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(2.dp)
                    )
                    // DPad Down Button
                    VirtualOnScreenButton(
                        label = "▼",
                        color = Color.White,
                        size = 32.dp,
                        onPressedState = { if (it) viewModel.triggerVibe(15) },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(2.dp)
                    )
                }

                // PSP Analog Stick (Dynamic circular slidepad)
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF2E313D), Color(0xFF12131A))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                        .pointerInput(Unit) {
                            // Touch mapping vibrates analog slightly on entry
                            this.detectDragGestures(
                                onDragStart = { viewModel.triggerVibe(10) },
                                onDrag = { change, dragAmount -> 
                                    // Simulated analog stick slide
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Textured grip lines
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFF262730), CircleShape)
                            .border(1.dp, NeonCyan.copy(alpha = 0.4f), CircleShape)
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.width / 4,
                            style = Stroke(width = 1f)
                        )
                    }
                }
            }

            // MIDDLE PSP SECTION: Game Render Canvas Screen
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Game Screen Render Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .border(1.5.dp, if (isFastForward) NeonYellow else NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                ) {
                    val activeShader = game!!.selectedShader

                    // Main Emulator Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        
                        // Game Scene Vector simulations
                        when (game!!.category) {
                            "RPG" -> { // Crisis Core Cyber Sword Scene
                                val angle = animTime * 0.1f
                                val cx = w / 2f
                                val cy = h / 2f
                                
                                // Glowing background particles
                                for (i in 0..10) {
                                    val px = cx + cos(angle + i) * (110f + i * 5)
                                    val py = cy + sin(angle + i) * (60f + i * 3)
                                    drawCircle(
                                        color = NeonPurple.copy(alpha = 0.4f),
                                        radius = 4f + (i % 3),
                                        center = Offset(px, py)
                                    )
                                }

                                // Massive 3D Buster sword vector draw
                                val busterWidth = 14f
                                val busterLength = 130f
                                
                                val edgeX = cx + cos(angle) * busterLength
                                val edgeY = cy + sin(angle) * busterLength
                                
                                drawLine(
                                    color = Color.LightGray,
                                    start = Offset(cx, cy),
                                    end = Offset(edgeX, edgeY),
                                    strokeWidth = busterWidth
                                )
                                drawLine(
                                    color = NeonYellow,
                                    start = Offset(cx, cy),
                                    end = Offset(edgeX, edgeY),
                                    strokeWidth = 2f
                                )
                                
                                // HP status simulation overlays
                                drawCircle(color = NeonCyan, radius = 5f, center = Offset(cx, cy))
                            }
                            
                            "Racing", "Sci-Fi Racing" -> { // Ridge Racer Track Scene
                                val flowY = (animTime * 15f) % h
                                val roadWidthBottom = w * 0.8f
                                val roadWidthTop = w * 0.2f
                                val horizonY = h * 0.4f

                                val leftTop = Offset(w / 2f - roadWidthTop / 2f, horizonY)
                                val rightTop = Offset(w / 2f + roadWidthTop / 2f, horizonY)
                                val leftBottom = Offset(w / 2f - roadWidthBottom / 2f, h)
                                val rightBottom = Offset(w / 2f + roadWidthBottom / 2f, h)

                                // Draw Road lanes
                                val roadPath = Path().apply {
                                    moveTo(leftTop.x, leftTop.y)
                                    lineTo(rightTop.x, rightTop.y)
                                    lineTo(rightBottom.x, rightBottom.y)
                                    lineTo(leftBottom.x, leftBottom.y)
                                    close()
                                }
                                drawPath(path = roadPath, color = Color(0xFF1B1D2A))

                                // Neon lines side crash barriers
                                drawLine(color = NeonCyan, start = leftTop, end = leftBottom, strokeWidth = 4f)
                                drawLine(color = NeonMagenta, start = rightTop, end = rightBottom, strokeWidth = 4f)

                                // Sliding road dash lines
                                drawLine(
                                    color = Color.White,
                                    start = Offset(w/2, horizonY + flowY * 0.3f),
                                    end = Offset(w/2, (horizonY + flowY * 0.3f) + 15f),
                                    strokeWidth = 3f
                                )

                                // Cyber racing player car drawing
                                val carWidth = 60f
                                val carHeight = 30f
                                val carX = w/2 - carWidth / 2 + sin(animTime * 0.4f) * 40f
                                val carY = h - carHeight - 12f
                                drawRect(
                                    color = if (game!!.category == "Racing") Color.White else NeonPurplishBlue,
                                    topLeft = Offset(carX, carY),
                                    size = androidx.compose.ui.geometry.Size(carWidth, carHeight)
                                )
                                // Red taillights
                                drawCircle(color = Color.Red, radius = 4f, center = Offset(carX + 4f, carY + carHeight - 2f))
                                drawCircle(color = Color.Red, radius = 4f, center = Offset(carX + carWidth - 4f, carY + carHeight - 2f))
                            }
                            
                            else -> { // God of War Action sparks
                                val cx = w / 2f
                                val cy = h / 2f
                                // Fire circle path
                                val radiusScale = 60f + sin(animTime * 0.8f) * 15f
                                for (i in 0..360 step 20) {
                                    val r = Math.toRadians(i.toDouble())
                                    val px = cx + cos(r).toFloat() * radiusScale
                                    val py = cy + sin(r).toFloat() * radiusScale
                                    
                                    // Swing fire red sparks
                                    drawCircle(
                                        color = NeonMagenta.copy(alpha = 0.8f),
                                        radius = 6f,
                                        center = Offset(px, py)
                                    )
                                    drawLine(
                                        color = NeonYellow,
                                        start = Offset(cx, cy),
                                        end = Offset(px, py),
                                        strokeWidth = 1.5f
                                    )
                                }
                            }
                        }

                        // Retro CRT scanlines custom post-shader filter overlay
                        if (activeShader == "Scanline-Retro" || activeShader == "CRT-Linside") {
                            for (y in 0..h.toInt() step 6) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    start = Offset(0f, y.toFloat()),
                                    end = Offset(w, y.toFloat()),
                                    strokeWidth = 1.5f
                                )
                            }
                        } else if (activeShader == "Cartoon-Cel") {
                            // Pencil outlines frame redraw
                            drawRect(color = Color.White.copy(alpha = 0.08f), style = Stroke(width = 3f))
                        }
                    }

                    // Top-Left In-Game HUD: Telemetry Metrics
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${liveFps}fps",
                            color = if (liveFps >= 60) NeonGreen else NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "GPU: ${liveGpu}%",
                            color = NeonPurple,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "RAM: ${liveRam}M",
                            color = NeonYellow,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Top-Right In-Game HUD: Memory profile state & API
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = game!!.graphicsApi.uppercase(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // In-Game Notification overlay (Floating toast)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSaveNotification != null,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(DarkSurfaceVariant, RoundedCornerShape(20.dp))
                                .border(1.dp, NeonCyan, RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = showSaveNotification ?: "",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // BOTTOM PSP ROW: SELECT, START, HOME keys
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VirtualOnScreenButton(
                        label = "HOME",
                        size = 38.dp,
                        color = NeonMagenta,
                        onPressedState = { if (it) { viewModel.stopGame() } }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        VirtualOnScreenButton(
                            label = "SELECT",
                            size = 38.dp,
                            color = Color.White,
                            onPressedState = { if (it) viewModel.triggerVibe(15) }
                        )
                        VirtualOnScreenButton(
                            label = "START",
                            size = 38.dp,
                            color = Color.White,
                            onPressedState = { if (it) { viewModel.triggerVibe(20) } }
                        )
                    }
                }
            }

            // RIGHT PSP SECTION: Classic Symbol Buttons (△, ○, ✕, ▢)
            Column(
                modifier = Modifier
                    .weight(0.24f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .background(Color(0xFF14151C), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Triangle (△) Button
                    VirtualOnScreenButton(
                        label = "△",
                        color = NeonGreen,
                        size = 36.dp,
                        onPressedState = {
                            if (it) {
                                viewModel.triggerVibe(15)
                            }
                        },
                        modifier = Modifier.align(Alignment.TopCenter).padding(2.dp)
                    )

                    // Square (▢) Button
                    VirtualOnScreenButton(
                        label = "▢",
                        color = NeonPurple,
                        size = 36.dp,
                        onPressedState = {
                            if (it) {
                                viewModel.triggerVibe(15)
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterStart).padding(2.dp)
                    )

                    // Circle (○) Button
                    VirtualOnScreenButton(
                        label = "○",
                        color = NeonMagenta,
                        size = 36.dp,
                        onPressedState = {
                            if (it) {
                                viewModel.triggerVibe(15)
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd).padding(2.dp)
                    )

                    // Cross (✕) Button
                    VirtualOnScreenButton(
                        label = "✕",
                        color = NeonCyan,
                        size = 36.dp,
                        onPressedState = {
                            if (it) {
                                viewModel.triggerVibe(15)
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(2.dp)
                    )
                }
            }
        }
    }

    // Live In-Game State slots save/load Menu
    if (showStateMenu) {
        Dialog(onDismissRequest = { showStateMenu = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(16.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERSISTENT SAVE/LOAD STATES",
                            color = WhiteMain,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                        IconButton(onClick = { showStateMenu = false }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = GrayText)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Real-time state snapshot slots persisted recursively in the database:",
                        color = GrayText,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // 4 Interactive Slots
                    for (slotIdx in 0..3) {
                        val matchingSave = saveStates.find { it.slotIndex == slotIdx }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(DarkSurfaceVariant, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(0.6f)) {
                                Text(
                                    text = "Slot ${slotIdx + 1}",
                                    color = NeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = matchingSave?.description ?: "Empty Save Slot",
                                    color = if (matchingSave != null) WhiteMain else GrayText,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }

                            Row {
                                if (matchingSave != null) {
                                    Button(
                                        onClick = {
                                            viewModel.loadSaveState(gameId, matchingSave)
                                            showStateMenu = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text("LOAD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }

                                Button(
                                    onClick = {
                                        viewModel.createSaveState(gameId, slotIdx)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("SAVE", color = DarkBackground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

val NeonPurplishBlue = Color(0xFF5B69FF)
