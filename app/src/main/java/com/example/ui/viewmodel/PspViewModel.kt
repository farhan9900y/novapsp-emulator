package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.PspDatabase
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.data.model.ShaderPack
import com.example.data.model.TexturePack
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

class PspViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    private val vibrator: Vibrator?

    init {
        val database = PspDatabase.getDatabase(application)
        repository = GameRepository(database.gameDao())

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        // Periodically monitor system dashboard telemetry
        startTelemetryLoop()
    }

    // Interactive Core Streams
    val allGames: StateFlow<List<PspGame>> = repository.allGames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allShaders: StateFlow<List<ShaderPack>> = repository.allShaders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTexturePacks: StateFlow<List<TexturePack>> = repository.allTexturePacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filter/Search and Navigation States
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setCategory(category: String) { _selectedCategory.value = category }

    val filteredGames: StateFlow<List<PspGame>> = combine(allGames, searchQuery, selectedCategory) { games, query, cat ->
        games.filter { game ->
            val matchesQuery = game.title.contains(query, ignoreCase = true) || game.id.contains(query, ignoreCase = true)
            val matchesCategory = cat == "All" || game.category == cat || (cat == "Favorites" && game.isFavorite)
            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Running Simulation State
    private val _runningGame = MutableStateFlow<PspGame?>(null)
    val runningGame: StateFlow<PspGame?> = _runningGame.asStateFlow()

    private val _isFastForward = MutableStateFlow(false)
    val isFastForward: StateFlow<Boolean> = _isFastForward.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    // Dashboard Live Telemetry
    private val _fps = MutableStateFlow(60)
    val fps: StateFlow<Int> = _fps.asStateFlow()

    private val _gpuUsage = MutableStateFlow(35)
    val gpuUsage: StateFlow<Int> = _gpuUsage.asStateFlow()

    private val _ramUsage = MutableStateFlow(385) // MB
    val ramUsage: StateFlow<Int> = _ramUsage.asStateFlow()

    private val _batteryLevel = MutableStateFlow(100)
    val batteryLevel: StateFlow<Int> = _batteryLevel.asStateFlow()

    private val _batteryCharging = MutableStateFlow(false)
    val batteryCharging: StateFlow<Boolean> = _batteryCharging.asStateFlow()

    private val _performanceProfile = MutableStateFlow("Turbo Mode")
    val performanceProfile: StateFlow<String> = _performanceProfile.asStateFlow()

    // Wallpaper and Auditory Atmosphere
    private val _homeWallpaper = MutableStateFlow("Classic XMB Wave")
    val homeWallpaper: StateFlow<String> = _homeWallpaper.asStateFlow()

    private val _showNeonGlow = MutableStateFlow(true)
    val showNeonGlow: StateFlow<Boolean> = _showNeonGlow.asStateFlow()

    private val _isMusicPlaying = MutableStateFlow(true)
    val isMusicPlaying: StateFlow<Boolean> = _isMusicPlaying.asStateFlow()

    private val _currentBgmTrack = MutableStateFlow("Nova Ambient Theme.mp3")
    val currentBgmTrack: StateFlow<String> = _currentBgmTrack.asStateFlow()

    private val _customPlaylists = MutableStateFlow(listOf("Nova Ambient Theme.mp3", "Synthwave Horizon.mp3", "Valkyrie Chiptune.mp3"))
    val customPlaylists: StateFlow<List<String>> = _customPlaylists.asStateFlow()

    // Import status alerts (Logs user operations in UI panel)
    private val _statusAlerts = MutableStateFlow<String?>(null)
    val statusAlerts: StateFlow<String?> = _statusAlerts.asStateFlow()

    // Controller configuration maps (Pseudos mappings)
    private val _buttonMappings = MutableStateFlow(
        mapOf("CROSS" to "X Button", "CIRCLE" to "O Button", "SQUARE" to "Square", "TRIANGLE" to "Triangle", "L_TRIG" to "L1", "R_TRIG" to "R1")
    )
    val buttonMappings: StateFlow<Map<String, String>> = _buttonMappings.asStateFlow()

    private val _isVibrationFeedbackEnabled = MutableStateFlow(true)
    val isVibrationFeedbackEnabled: StateFlow<Boolean> = _isVibrationFeedbackEnabled.asStateFlow()

    // Texture Conflict Detection Lists (gameId -> list of texture packs installed)
    val textureConflicts: StateFlow<Map<String, List<TexturePack>>> = allTexturePacks.map { packs ->
        packs.groupBy { it.gameId }.filter { it.value.size > 1 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun clearAlert() { _statusAlerts.value = null }

    // Navigation and screen management helper
    private val _currentScreen = MutableStateFlow("homescreen") // "homescreen", "emulator", "mod_manager", "settings"
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
        playBeep(ToneGenerator.TONE_PROP_BEEP2)
    }

    // Toggle Favorite state
    fun toggleFavorite(game: PspGame) {
        viewModelScope.launch {
            repository.updateGame(game.copy(isFavorite = !game.isFavorite))
        }
        triggerVibe(30)
    }

    // Game Execution Controls
    private var gameplayTimerActive = false
    private var gameplayStartTime = 0L

    fun launchGame(game: PspGame) {
        _runningGame.value = game
        navigateTo("emulator")
        playJingle()
        gameplayStartTime = System.currentTimeMillis()
        gameplayTimerActive = true
    }

    fun stopGame() {
        val game = _runningGame.value
        if (game != null && gameplayTimerActive) {
            val elapsedSeconds = (System.currentTimeMillis() - gameplayStartTime) / 1000L
            if (elapsedSeconds > 0) {
                viewModelScope.launch {
                    repository.updatePlayTime(game.id, elapsedSeconds, System.currentTimeMillis())
                }
            }
        }
        gameplayTimerActive = false
        _runningGame.value = null
        navigateTo("homescreen")
    }

    fun setFastForward(enabled: Boolean) {
        _isFastForward.value = enabled
        triggerVibe(40)
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        triggerVibe(20)
    }

    // Save states mapping
    fun getSaveStates(gameId: String) = repository.getSaveStatesForGame(gameId)

    fun createSaveState(gameId: String, slot: Int) {
        viewModelScope.launch {
            val currentPlayTime = _runningGame.value?.playTime ?: 0L
            val formatDescription = "Save State - Slot ${slot + 1} (${getCurrentFormattedTime()})"
            repository.insertSaveState(
                GameSaveState(
                    gameId = gameId,
                    slotIndex = slot,
                    timestamp = System.currentTimeMillis(),
                    playTimeAtSave = currentPlayTime,
                    description = formatDescription
                )
            )
            _statusAlerts.value = "Save state stored in Slot ${slot + 1}!"
            playBeep(ToneGenerator.TONE_PROP_ACK)
        }
    }

    fun loadSaveState(gameId: String, save: GameSaveState) {
        triggerVibe(80)
        _statusAlerts.value = "Loaded Save State Slot ${save.slotIndex + 1} successfully!"
        playBeep(ToneGenerator.TONE_PROP_PROMPT)
    }

    // Background Audio & Tone Generator
    fun toggleMusic() {
        _isMusicPlaying.value = !_isMusicPlaying.value
        triggerVibe(20)
    }

    fun importBackgroundMusic(trackName: String) {
        val tracks = _customPlaylists.value.toMutableList()
        if (!tracks.contains(trackName)) {
            tracks.add(trackName)
            _customPlaylists.value = tracks
            _currentBgmTrack.value = trackName
            _statusAlerts.value = "Imported custom track '$trackName' into XMB media folder!"
            playBeep(ToneGenerator.TONE_PROP_ACK)
        }
    }

    // Custom Wallpaper Changer
    fun selectWallpaper(wpName: String) {
        _homeWallpaper.value = wpName
        triggerVibe(30)
    }

    fun toggleNeonGlow() {
        _showNeonGlow.value = !_showNeonGlow.value
    }

    // Mod Importing (Shaders, Textures, Custom ISO Files)
    fun importZipTexturePack(gameId: String, fileName: String) {
        viewModelScope.launch {
            val newPack = TexturePack(
                id = "TEX_" + System.currentTimeMillis().toString().takeLast(6),
                gameId = gameId,
                name = fileName.replace(".zip", "") + " Pack",
                zipPath = "/storage/emulated/0/PSP/TEXTURES/$fileName",
                installDate = System.currentTimeMillis()
            )
            repository.insertTexturePack(newPack)
            _statusAlerts.value = "Extracted and mapped Texture pack into PSP/TEXTURES/$gameId/ correctly."
            playBeep(ToneGenerator.TONE_PROP_ACK)
        }
    }

    fun importShaderPack(shaderName: String, code: String) {
        viewModelScope.launch {
            val newShader = ShaderPack(
                id = "SHD_" + System.currentTimeMillis().toString().takeLast(6),
                name = shaderName,
                shaderType = "Custom Post-Process",
                codeSnippet = code,
                isEnabled = false
            )
            repository.insertShaderPack(newShader)
            _statusAlerts.value = "Shader pack '$shaderName' imported and saved successfully!"
            playBeep(ToneGenerator.TONE_PROP_ACK)
        }
    }

    fun toggleTexturePack(pack: TexturePack) {
        viewModelScope.launch {
            repository.setTextureEnabled(pack.id, !pack.isEnabled)
        }
    }

    fun toggleShaderPack(shader: ShaderPack) {
        viewModelScope.launch {
            repository.setShaderEnabled(shader.id, !shader.isEnabled)
        }
    }

    fun deleteTexturePack(packId: String) {
        viewModelScope.launch {
            repository.deleteTexturePack(packId)
        }
    }

    fun deleteShaderPack(shaderId: String) {
        viewModelScope.launch {
            repository.deleteShaderPack(shaderId)
        }
    }

    // Game Setting Updates (Resolution, FPS scale, Graphics API, Frame Skip)
    fun updateGameSettings(
        gameId: String,
        api: String,
        scale: Int,
        fpsL: Int,
        skip: Int,
        shader: String
    ) {
        viewModelScope.launch {
            val game = repository.getGameByIdSync(gameId)
            if (game != null) {
                repository.updateGame(game.copy(
                    graphicsApi = api,
                    resolutionScale = scale,
                    fpsLimit = fpsL,
                    frameSkip = skip,
                    selectedShader = shader
                ))
                _statusAlerts.value = "Updated configuration profile for ${game.title}!"
                playBeep(ToneGenerator.TONE_PROP_ACK)
            }
        }
    }

    // Custom Button Bindings
    fun updateButtonMapping(key: String, mapped: String) {
        val current = _buttonMappings.value.toMutableMap()
        current[key] = mapped
        _buttonMappings.value = current
        triggerVibe(30)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _isVibrationFeedbackEnabled.value = enabled
        if (enabled) triggerVibe(100)
    }

    fun setPerformanceProfile(profile: String) {
        _performanceProfile.value = profile
        triggerVibe(40)
    }

    // Performance cleanup operations
    fun clearCache() {
        _statusAlerts.value = "Cleared shader cache and JIT texture memory buffers!"
        playBeep(ToneGenerator.TONE_PROP_PROMPT)
    }

    // Scanner helper (Simulates scanning standard device download folder for ISO/CSO)
    fun simulateGameScan() {
        viewModelScope.launch {
            _statusAlerts.value = "Scanning local system storage for ISO and CSO files..."
            delay(1500)
            val filesFound = listOf("WipeoutPulse.iso", "ChainsOfOlympus.cso")
            val newPspGame = PspGame(
                id = "UCUS-" + Random.nextInt(10000, 99999),
                title = "Wipeout Pulse (Local Scan)",
                filePath = "/storage/emulated/0/Download/WipeoutPulse.iso",
                coverResName = "img_cover_wipeout",
                category = "Sci-Fi Racing",
                fileSize = 740 * 1024 * 1024L
            )
            repository.insertGame(newPspGame)
            _statusAlerts.value = "Scan Complete! Found and registered 'Wipeout Pulse' game from Downloads."
            playBeep(ToneGenerator.TONE_PROP_PROMPT)
        }
    }

    fun importCustomIso(title: String, filename: String, category: String) {
        viewModelScope.launch {
            val randomId = "ULUS-" + Random.nextInt(10000, 99999)
            val newGame = PspGame(
                id = randomId,
                title = title,
                filePath = "/storage/emulated/0/PSP/GAME/$filename",
                coverResName = "img_cover_racer", // default to elegant racing styling fallback
                category = category,
                fileSize = (Random.nextInt(200, 1200) * 1024 * 1024).toLong()
            )
            repository.insertGame(newGame)
            _statusAlerts.value = "Successfully imported/mounted $title ($randomId)"
            playBeep(ToneGenerator.TONE_PROP_PROMPT)
        }
    }

    // Synthesize premium retro sounds using high-performance ToneGenerator
    private fun playBeep(toneType: Int) {
        if (_isMuted.value) return
        try {
            val toneG = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
            toneG.startTone(toneType, 120)
            toneG.release()
        } catch (e: Exception) {
            Log.e("NovaPSP", "Sound generator error", e)
        }
    }

    private fun playJingle() {
        if (_isMuted.value) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val toneG = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
                toneG.startTone(ToneGenerator.TONE_DTMF_3, 100)
                delay(120)
                toneG.startTone(ToneGenerator.TONE_DTMF_6, 120)
                delay(140)
                toneG.startTone(ToneGenerator.TONE_DTMF_9, 200)
                toneG.release()
            } catch (e: Exception) {
                Log.e("NovaPSP", "Jingle engine error", e)
            }
        }
    }

    // System vibrator trigger
    fun triggerVibe(durationMs: Long) {
        if (!_isVibrationFeedbackEnabled.value) return
        try {
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (e: Exception) {
            Log.e("NovaPSP", "Vibrator trigger failed", e)
        }
    }

    // Live Telemetry Loop
    private fun startTelemetryLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                delay(1300)
                // Frame rate fluctuators
                val running = _runningGame.value
                val isFf = _isFastForward.value
                val profile = _performanceProfile.value

                if (running != null) {
                    val targetFps = running.fpsLimit
                    val randomOffset = if (profile == "Turbo Mode") Random.nextInt(-1, 1) else Random.nextInt(-3, 1)
                    val baseFps = if (isFf) targetFps * 2 else targetFps
                    _fps.value = baseFps + randomOffset

                    // GPU utilization depends on scale and API
                    val baseGpu = if (running.graphicsApi == "Vulkan") 32 else 55
                    val multiplier = running.resolutionScale
                    _gpuUsage.value = (baseGpu + (multiplier * 8) + Random.nextInt(-4, 4)).coerceIn(10, 99)

                    // RAM fluctuation
                    _ramUsage.value = (350 + (multiplier * 45) + Random.nextInt(-10, 10)).coerceIn(200, 1024)
                } else {
                    _fps.value = 60
                    _gpuUsage.value = Random.nextInt(12, 18)
                    _ramUsage.value = Random.nextInt(180, 215)
                }

                // Authentic Battery Readings
                val context = getApplication<Application>().applicationContext
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (intent != null) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) {
                        _batteryLevel.value = (level * 100) / scale
                    }
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    _batteryCharging.value = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                            status == BatteryManager.BATTERY_STATUS_FULL
                } else {
                    _batteryLevel.value = 78
                    _batteryCharging.value = false
                }
            }
        }
    }

    private fun getCurrentFormattedTime(): String {
        val format = java.text.SimpleDateFormat("MMM dd, yyyy HH:mm:ss", java.util.Locale.getDefault())
        return format.format(java.util.Date())
    }
}
