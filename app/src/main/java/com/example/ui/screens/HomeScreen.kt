package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.data.model.ShaderPack
import com.example.data.model.TexturePack
import com.example.ui.DashboardMetricMeter
import com.example.ui.RetroWaveBackground
import com.example.ui.theme.*
import com.example.ui.viewmodel.PspViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PspViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Core States
    val filteredGames by viewModel.filteredGames.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val statusAlert by viewModel.statusAlerts.collectAsState()

    // Telemetry Dashboard
    val fps by viewModel.fps.collectAsState()
    val gpuUsage by viewModel.gpuUsage.collectAsState()
    val ramUsage by viewModel.ramUsage.collectAsState()
    val batteryLevel by viewModel.batteryLevel.collectAsState()
    val batteryCharging by viewModel.batteryCharging.collectAsState()
    val performanceProfile by viewModel.performanceProfile.collectAsState()

    // Aesthetics
    val wallpaper by viewModel.homeWallpaper.collectAsState()
    val isMusicPlaying by viewModel.isMusicPlaying.collectAsState()
    val currentBgmTrack by viewModel.currentBgmTrack.collectAsState()
    val customPlaylists by viewModel.customPlaylists.collectAsState()
    val showNeonGlow by viewModel.showNeonGlow.collectAsState()

    // Interactive Dialogs
    var selectedGameForOptions by remember { mutableStateOf<PspGame?>(null) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    // Alert snackbar host
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusAlert) {
        statusAlert?.let {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
                viewModel.clearAlert()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Wallpaper layers
        if (wallpaper == "Classic XMB Wave" || wallpaper == "Aurora Nebula Waves") {
            val waveColor = if (wallpaper == "Classic XMB Wave") NeonCyan else NeonPurple
            RetroWaveBackground(
                waveColor = waveColor,
                isAnimated = true,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Static Wallpaper Image
            Image(
                painter = painterResource(id = getCoverDrawableId("img_novapsp_bg")),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(alpha = 0.45f)
            )
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            topBar = {
                // Futuristic Top Menu bar
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = DarkSurface.copy(alpha = 0.55f)
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Cyclone,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier
                                    .size(26.dp)
                                    .rotate(35f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "N O V A   P S P",
                                color = WhiteMain,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { showWallpaperDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Themes",
                                tint = NeonMagenta
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showImportDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Import ISO/CSO",
                                tint = NeonCyan
                            )
                        }
                        IconButton(onClick = { viewModel.navigateTo("settings") }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = WhiteMain
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Search & Quick Actions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search ROMs, ISOs, CSO games...", color = GrayText, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = GrayText)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WhiteMain,
                            unfocusedTextColor = WhiteMain,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GrayText.copy(alpha = 0.3f),
                            focusedContainerColor = DarkSurface.copy(alpha = 0.8f),
                            unfocusedContainerColor = DarkSurface.copy(alpha = 0.5f)
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Category sliders
                    val categories = listOf("All", "Favorites", "Action", "RPG", "Racing", "Sci-Fi Racing")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories.size) { index ->
                            val cat = categories[index]
                            val isSelected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(32.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                                        } else {
                                            SolidColor(DarkSurfaceVariant.copy(alpha = 0.7f))
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) NeonCyan else Color.Transparent,
                                        RoundedCornerShape(32.dp)
                                    )
                                    .clickable {
                                        viewModel.setCategory(cat)
                                        viewModel.triggerVibe(15)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) DarkBackground else GrayText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // 3D Game Cover flow section description
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3D GAME MOUNTS",
                        color = GrayText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "LONG-PRESS TO MOD",
                        color = NeonMagenta,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }

                // 3D CSS-Style Cover Flow Carousel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (filteredGames.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = GrayText.copy(alpha = 0.5f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No PSP games found in category.",
                                color = GrayText,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.simulateGameScan() },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                            ) {
                                Text("Scan Device Downloads", color = DarkBackground, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        val state = rememberLazyListState()
                        LazyRow(
                            state = state,
                            contentPadding = PaddingValues(horizontal = 64.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(filteredGames) { index, game ->
                                // Calculate 3D math offset values based on carousel scroll position
                                val layoutInfo = state.layoutInfo
                                val visibleItems = layoutInfo.visibleItemsInfo
                                val itemInfo = visibleItems.firstOrNull { it.index == index }
                                
                                val scale = if (itemInfo != null) {
                                    val centerValue = layoutInfo.viewportEndOffset.toFloat() / 2f
                                    val itemCenterValue = itemInfo.offset.toFloat() + (itemInfo.size.toFloat() / 2f)
                                    val distanceValue = kotlin.math.abs(centerValue - itemCenterValue)
                                    val fractionValue = distanceValue / centerValue
                                    (1f - fractionValue * 0.25f).coerceIn(0.75f, 1.1f)
                                } else 0.85f

                                val rotationY = if (itemInfo != null) {
                                    val centerValue = layoutInfo.viewportEndOffset.toFloat() / 2f
                                    val itemCenterValue = itemInfo.offset.toFloat() + (itemInfo.size.toFloat() / 2f)
                                    val diffValue = centerValue - itemCenterValue
                                    (diffValue / centerValue) * 35f
                                } else 0f

                                PspGameCover3D(
                                    game = game,
                                    scale = scale,
                                    rotationY = rotationY,
                                    isGlowing = showNeonGlow && scale > 0.95f,
                                    onPlayClicked = { viewModel.launchGame(game) },
                                    onLongPress = {
                                        viewModel.triggerVibe(80)
                                        selectedGameForOptions = game
                                    }
                                )
                            }
                        }
                    }
                }

                // Systems HUD dashboard (Battery, CPU, Memory etc.)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "LIVE TELEMETRY HUD",
                        color = GrayText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricMeter(
                            title = "Frames/Sec",
                            value = "$fps FPS",
                            percentage = fps.toFloat() / 120.0f,
                            badge = if (fps > 60) "JIT Fast" else "Balanced",
                            glowColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricMeter(
                            title = "Power Cells",
                            value = "$batteryLevel%",
                            percentage = batteryLevel / 100f,
                            badge = if (batteryCharging) "Charging" else "On Battery",
                            glowColor = if (batteryLevel < 25) NeonMagenta else NeonGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardMetricMeter(
                            title = "Adreno GPU",
                            value = "$gpuUsage% LOAD",
                            percentage = gpuUsage / 100f,
                            badge = "Vulkan",
                            glowColor = NeonPurple,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricMeter(
                            title = "JIT RAM Heap",
                            value = "$ramUsage MB",
                            percentage = ramUsage / 1024f,
                            badge = performanceProfile,
                            glowColor = NeonYellow,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // XMB Media/Music controller drawer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .background(DarkSurface.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                        .border(1.dp, GrayText.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isMusicPlaying) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                contentDescription = null,
                                tint = NeonMagenta,
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        if (isMusicPlaying) {
                                            rotationZ = System.currentTimeMillis().toFloat() / 20f % 360f
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "XMB BACKGROUND CHANGER & AUDIO",
                                    color = GrayText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isMusicPlaying) currentBgmTrack else "XMB Music: Paused",
                                    color = WhiteMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.toggleMusic() },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = NeonMagenta.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = if (isMusicPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = NeonMagenta
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Modern Shader Pack, Texture Pack and game config Dialog
    selectedGameForOptions?.let { game ->
        ModManagerDialog(
            game = game,
            viewModel = viewModel,
            onDismiss = { selectedGameForOptions = null }
        )
    }

    // Wallpaper customizer Dialog
    if (showWallpaperDialog) {
        WallpaperSelectorDialog(
            viewModel = viewModel,
            onDismiss = { showWallpaperDialog = false }
        )
    }

    // Custom ISO importer Dialog
    if (showImportDialog) {
        ImportIsoDialog(
            viewModel = viewModel,
            onDismiss = { showImportDialog = false }
        )
    }
}

/**
 * 3D-Card Tilt Game cover model
 */
@Composable
fun PspGameCover3D(
    game: PspGame,
    scale: Float,
    rotationY: Float,
    isGlowing: Boolean,
    onPlayClicked: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(150.dp)
            .scale(scale)
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = 14f * density
            }
            .pointerInput(game.id) {
                detectTapGestures(
                    onTap = { onPlayClicked() },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        // Core 3D box frame
        Box(
            modifier = Modifier
                .width(135.dp)
                .height(190.dp)
                .shadow(
                    elevation = if (isGlowing) 16.dp else 4.dp,
                    shape = RoundedCornerShape(10.dp),
                    clip = false,
                    ambientColor = if (isGlowing) NeonCyan else Color.Black,
                    spotColor = if (isGlowing) NeonCyan else Color.Black
                )
                .border(
                    width = if (isGlowing) 2.5.dp else 1.dp,
                    color = if (isGlowing) NeonCyan else GrayText.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(10.dp)
                )
                .clip(RoundedCornerShape(10.dp))
        ) {
            Image(
                painter = painterResource(id = getCoverDrawableId(game.coverResName)),
                contentDescription = game.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Category tag overlay
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = game.category.uppercase(),
                    color = NeonYellow,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }

            // Translucent play icon hover overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleFilled,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Title and meta
        Text(
            text = game.title,
            color = WhiteMain,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = game.id,
            color = NeonCyan,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Integrated Mod, Shader, Per-Game Settings Manager Dialog
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModManagerDialog(
    game: PspGame,
    viewModel: PspViewModel,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(0) } // 0: Game Info, 1: Mod Manager, 2: Graphics Profile
    val scope = rememberCoroutineScope()

    // Mod options
    val shaderPacks by viewModel.allShaders.collectAsState()
    val allTexturePacks by viewModel.allTexturePacks.collectAsState()
    val gameTexturePacks = allTexturePacks.filter { it.gameId == game.id }

    // Conflict notifications
    val conflictMap by viewModel.textureConflicts.collectAsState()
    val hasConflicts = conflictMap.containsKey(game.id)

    // Form inputs for Settings
    var graphicsApi by remember { mutableStateOf(game.graphicsApi) }
    var resolutionScale by remember { mutableStateOf(game.resolutionScale) }
    var fpsLimit by remember { mutableStateOf(game.fpsLimit) }
    var frameSkip by remember { mutableStateOf(game.frameSkip) }
    var selectedShaderPreset by remember { mutableStateOf(game.selectedShader) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(490.dp)
                .background(DarkSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header details
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = getCoverDrawableId(game.coverResName)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp, 70.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title.uppercase(),
                            color = WhiteMain,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Serial Mount: ${game.id}",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Size: %.2f GB".format(game.fileSize.toFloat() / (1024 * 1024 * 1024)),
                            color = GrayText,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = GrayText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Segmented Control tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkSurfaceVariant)
                ) {
                    val tabs = listOf("General", "Mods / Textures", "Emulator Engine")
                    tabs.forEachIndexed { i, title ->
                        val selected = activeTab == i
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (selected) NeonCyan else Color.Transparent)
                                .clickable {
                                    activeTab = i
                                    viewModel.triggerVibe(15)
                                }
                        ) {
                            Text(
                                text = title,
                                color = if (selected) DarkBackground else GrayText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tab Content Switcher
                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        0 -> { // General and Save States
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Category Genre", color = GrayText, fontSize = 13.sp)
                                    Text(game.category, color = NeonYellow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Play Time Tracked", color = GrayText, fontSize = 13.sp)
                                    val hr = game.playTime / 3600
                                    val min = (game.playTime % 3600) / 60
                                    val sec = game.playTime % 60
                                    Text("%02dh %02dm %02ds".format(hr, min, sec), color = WhiteMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Mount Storage Node", color = GrayText, fontSize = 13.sp)
                                    Text(game.filePath.takeLast(25), color = GrayText, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Text("SYSTEM ACTIONS", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.toggleFavorite(game)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (game.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = NeonMagenta,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (game.isFavorite) "Unfavorite" else "Favorite", fontSize = 11.sp)
                                    }

                                    Button(
                                        onClick = {
                                            viewModel.launchGame(game)
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("FAST EXECUTE", color = DarkBackground, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        1 -> { // Custom Mod Pack adding
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (hasConflicts) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(NeonMagenta.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                            .border(0.5.dp, NeonMagenta, RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Warning, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Conflict Alert: Multiple texture packs enabled for this ID. Deactivate overlays to avoid JIT rendering corruption.",
                                                color = NeonMagenta,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("TEXTURE/ZIP PACKS", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    TextButton(
                                        onClick = { viewModel.importZipTexturePack(game.id, "CC_SleekTextures_HighRes.zip") }
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Extract Pack", fontSize = 11.sp, color = NeonCyan)
                                    }
                                }

                                if (gameTexturePacks.isEmpty()) {
                                    Text(
                                        text = "No texture overlays installed for this ROM. Import ZIP packs under /Downloads.",
                                        color = GrayText,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                } else {
                                    Box(modifier = Modifier.height(100.dp).verticalScroll(rememberScrollState())) {
                                        Column {
                                            gameTexturePacks.forEach { pack ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(pack.name, color = WhiteMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        Text("Path: ${pack.zipPath.takeLast(20)}", color = GrayText, fontSize = 9.sp)
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Switch(
                                                            checked = pack.isEnabled,
                                                            onCheckedChange = { viewModel.toggleTexturePack(pack) },
                                                            colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan)
                                                        )
                                                        IconButton(onClick = { viewModel.deleteTexturePack(pack.id) }) {
                                                            Icon(Icons.Default.Delete, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text("SHADERS (SYSTEM-WIDE GLSL)", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                
                                Box(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                    Column {
                                        shaderPacks.forEach { shader ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(shader.name, color = WhiteMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    Text("Pipe: ${shader.shaderType} by ${shader.creator}", color = GrayText, fontSize = 9.sp)
                                                }
                                                Switch(
                                                    checked = shader.isEnabled,
                                                    onCheckedChange = { viewModel.toggleShaderPack(shader) },
                                                    colors = SwitchDefaults.colors(checkedThumbColor = NeonPurple)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> { // Per-Game settings configs
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text("GRAPHICS DRIVER CORE", color = GrayText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Vulkan", "OpenGL ES 3").forEach { api ->
                                        val selected = graphicsApi == api
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(if (selected) NeonCyan else DarkSurfaceVariant, RoundedCornerShape(8.dp))
                                                .clickable { graphicsApi = api }
                                                .padding(8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(api, color = if (selected) DarkBackground else WhiteMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Resolution Sizing: ${resolutionScale}x PSP", color = GrayText, fontSize = 12.sp)
                                    Slider(
                                        value = resolutionScale.toFloat(),
                                        onValueChange = { resolutionScale = it.toInt() },
                                        valueRange = 1f..10f,
                                        steps = 9,
                                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan),
                                        modifier = Modifier.width(150.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Simulated Throttle (FPS)", color = GrayText, fontSize = 12.sp)
                                    Row {
                                        listOf(30, 60, 120).forEach { bound ->
                                            val selected = fpsLimit == bound
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp)
                                                    .background(if (selected) NeonPurple else DarkSurfaceVariant, RoundedCornerShape(4.dp))
                                                    .clickable { fpsLimit = bound }
                                                    .padding(6.dp)
                                            ) {
                                                Text("${bound}Hz", color = if (selected) WhiteMain else GrayText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Skip Frames", color = GrayText, fontSize = 12.sp)
                                    Row {
                                        listOf(0, 1, 2, 3).forEach { skip ->
                                            val selected = frameSkip == skip
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp)
                                                    .background(if (selected) NeonYellow else DarkSurfaceVariant, RoundedCornerShape(4.dp))
                                                    .clickable { frameSkip = skip }
                                                    .padding(6.dp)
                                            ) {
                                                Text(skip.toString(), color = if (selected) DarkBackground else GrayText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Active Post Shader", color = GrayText, fontSize = 12.sp)
                                    Column {
                                        val shadersOpts = listOf("None", "CRT-Linside", "FXAA-Sleek", "Scanline-Retro", "Cartoon-Cel")
                                        var expandedShader by remember { mutableStateOf(false) }
                                        Box(
                                            modifier = Modifier
                                                .background(DarkSurfaceVariant, RoundedCornerShape(6.dp))
                                                .clickable { expandedShader = true }
                                                .padding(8.dp)
                                        ) {
                                            Text(selectedShaderPreset, color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            DropdownMenu(expanded = expandedShader, onDismissRequest = { expandedShader = false }) {
                                                shadersOpts.forEach { sh ->
                                                    DropdownMenuItem(
                                                        text = { Text(sh) },
                                                        onClick = {
                                                            selectedShaderPreset = sh
                                                            expandedShader = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        viewModel.updateGameSettings(
                                            gameId = game.id,
                                            api = graphicsApi,
                                            scale = resolutionScale,
                                            fpsL = fpsLimit,
                                            skip = frameSkip,
                                            shader = selectedShaderPreset
                                        )
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("SAVE ENGINE PROFILE", color = DarkBackground, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wallpaper Changer Dialogue Selector
 */
@Composable
fun WallpaperSelectorDialog(
    viewModel: PspViewModel,
    onDismiss: () -> Unit
) {
    val wallpapers = listOf("Classic XMB Wave", "Aurora Nebula Waves", "Carbon Retro Wallpaper")
    val selectedWallpaper by viewModel.homeWallpaper.collectAsState()
    val isMusicPlaying by viewModel.isMusicPlaying.collectAsState()
    val customPlaylists by viewModel.customPlaylists.collectAsState()
    val currentBgmTrack by viewModel.currentBgmTrack.collectAsState()
    val showNeonGlow by viewModel.showNeonGlow.collectAsState()

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface, RoundedCornerShape(16.dp))
                .border(1.5.dp, NeonMagenta.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("THEMING & AUDIO ENGINE", color = WhiteMain, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = GrayText)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("BACKGROUND WALLPAPER", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                wallpapers.forEach { wp ->
                    val isSel = selectedWallpaper == wp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                if (isSel) NeonCyan.copy(alpha = 0.1f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (isSel) NeonCyan else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { viewModel.selectWallpaper(wp) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(wp, color = if (isSel) NeonCyan else WhiteMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (isSel) Icon(Icons.Default.Check, contentDescription = null, tint = NeonCyan)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("XMB CONSOLE GLOWS", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable dynamic cyber card glow effects", color = GrayText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = showNeonGlow,
                        onCheckedChange = { viewModel.toggleNeonGlow() },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonPurple)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("XMB AUDIO PLAYLISTS", color = NeonMagenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                customPlaylists.forEach { track ->
                    val isPlaying = currentBgmTrack == track && isMusicPlaying
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.importBackgroundMusic(track)
                                if (!isMusicPlaying) viewModel.toggleMusic()
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(track, color = if (isPlaying) NeonMagenta else WhiteMain, fontSize = 12.sp)
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.VolumeUp else Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = if (isPlaying) NeonMagenta else GrayText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom ISO File importer dialog
 */
@Composable
fun ImportIsoDialog(
    viewModel: PspViewModel,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var filename by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Action") }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface, RoundedCornerShape(16.dp))
                .border(1.dp, NeonYellow.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MOUNT CUSTOM ROM/ISO", color = WhiteMain, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = GrayText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("NovaPSP scanner exposes files under your android directories cleanly. You can also mount files directly below:", color = GrayText, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Game Title (e.g. Wipeout Pulse)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhiteMain, unfocusedTextColor = WhiteMain),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = filename,
                    onValueChange = { filename = it },
                    label = { Text("Filename (e.g. WipeoutPulse.iso)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhiteMain, unfocusedTextColor = WhiteMain),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Action, RPG, Racing)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhiteMain, unfocusedTextColor = WhiteMain),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (title.isNotEmpty() && filename.isNotEmpty()) {
                            viewModel.importCustomIso(title, filename, category)
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("INDEX MOUNT ISO", color = DarkBackground, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Dynamic resolution drawable ID resolver (helper)
 */
@Composable
fun getCoverDrawableId(name: String): Int {
    val context = LocalContext.current
    return remember(name) {
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) id else android.R.drawable.ic_menu_gallery
    }
}
