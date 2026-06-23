package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.PspViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: PspViewModel,
    modifier: Modifier = Modifier
) {
    val buttonMappings by viewModel.buttonMappings.collectAsState()
    val isVibrationEnabled by viewModel.isVibrationFeedbackEnabled.collectAsState()
    val performanceProfile by viewModel.performanceProfile.collectAsState()
    val currentAlert by viewModel.statusAlerts.collectAsState()

    var editingKey by remember { mutableStateOf<String?>(null) }
    var showRemapDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface),
                title = { 
                    Text("CONSOLE SETTINGS", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp) 
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateTo("homescreen") }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            
            // SYSTEM PERFORMANCE PROFILES
            Text(
                text = "PERFORMANCE CORES",
                color = NeonCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val profiles = listOf("Turbo Mode", "Eco Saver", "JIT Balanced")
                profiles.forEach { prof ->
                    val isSelected = performanceProfile == prof
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) NeonCyan else DarkSurface)
                            .border(1.dp, if (isSelected) NeonCyan else Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .clickable { viewModel.setPerformanceProfile(prof) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = prof,
                            color = if (isSelected) DarkBackground else WhiteMain,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ADVANCED CACHE MANAGER
            Text(
                text = "JIT CACHE TUNING & OPTIMIZATION",
                color = NeonYellow,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Android systems often accumulate fragmented shader caches and JIT JNI translation tables. Purging increases physical memory available to Nova emulators.",
                    color = GrayText,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.clearCache() },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonYellow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = DarkBackground)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CLEAR SHADER & TEXTURE CACHE", color = DarkBackground, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // BLUETOOTH CONTROLLER re-binding
            Text(
                text = "BLUETOOTH KEYPAD CONTROLLER DIRECT MAPPING",
                color = NeonPurple,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Select any primary keypad overlay bind below to remap physical inputs detected over Bluetooth layouts:",
                    color = GrayText,
                    fontSize = 11.sp
                )
                
                buttonMappings.forEach { (key, map) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBackground, RoundedCornerShape(8.dp))
                            .border(0.5.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                            .clickable {
                                editingKey = key
                                showRemapDialog = true
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Overlay Pin $key",
                            color = NeonPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = map,
                                color = WhiteMain,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.Edit, contentDescription = null, tint = GrayText, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // HAPTIC FEEDBACKS
            Text(
                text = "HAPTIC FEEDBACK SYSTEM",
                color = NeonMagenta,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.0f)) {
                    Text("Controller Taps Vibration", color = WhiteMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Provide brief vibrator haptic shock indicators on touch tapping.", color = GrayText, fontSize = 11.sp)
                }
                Switch(
                    checked = isVibrationEnabled,
                    onCheckedChange = { viewModel.setVibrationEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = NeonMagenta)
                )
            }

            Spacer(modifier = Modifier.height(42.dp))
        }
    }

    // Remapper dialogue
    if (showRemapDialog && editingKey != null) {
        AlertDialog(
            onDismissRequest = { showRemapDialog = false },
            title = { Text("Remap Key: $editingKey") },
            text = { Text("Select physical key binding structure to register on input:") },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val alternateBinds = listOf("Button 1", "Button 2", "Trigger L", "Left Joy Click", "Button Y")
                    alternateBinds.forEach { bindOpt ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkSurfaceVariant, RoundedCornerShape(4.dp))
                                .clickable {
                                    viewModel.updateButtonMapping(editingKey!!, bindOpt)
                                    showRemapDialog = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(bindOpt, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        )
    }
}
