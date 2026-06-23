package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.data.model.ShaderPack
import com.example.data.model.TexturePack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [PspGame::class, GameSaveState::class, TexturePack::class, ShaderPack::class], version = 1, exportSchema = false)
abstract class PspDatabase : RoomDatabase() {
    abstract fun gameDao(): PspGameDao

    companion object {
        @Volatile
        private var INSTANCE: PspDatabase? = null

        fun getDatabase(context: Context): PspDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PspDatabase::class.java,
                    "novapsp_database"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Prepopulate in background
                        CoroutineScope(Dispatchers.IO).launch {
                            val dao = getDatabase(context).gameDao()
                            prepopulateData(dao)
                        }
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun prepopulateData(dao: PspGameDao) {
            val games = listOf(
                PspGame(
                    id = "ULUS-10243",
                    title = "Crisis Core: Final Fantasy VII",
                    filePath = "/storage/emulated/0/PSP/GAME/CrisisCore.iso",
                    coverResName = "img_cover_crisis",
                    category = "RPG",
                    isFavorite = true,
                    fileSize = 1024L * 1024L * 1030L // ~1.03 GB
                ),
                PspGame(
                    id = "UCUS-98653",
                    title = "Ridge Racer",
                    filePath = "/storage/emulated/0/PSP/GAME/RidgeRacer.cso",
                    coverResName = "img_cover_racer",
                    category = "Racing",
                    isFavorite = true,
                    fileSize = 1024L * 1024L * 560L // 560MB
                ),
                PspGame(
                    id = "UCUS-98700",
                    title = "Wipeout Pure",
                    filePath = "/storage/emulated/0/PSP/GAME/WipeoutPure.iso",
                    coverResName = "img_cover_wipeout",
                    category = "Sci-Fi Racing",
                    isFavorite = false,
                    fileSize = 1024L * 1024L * 380L // 380MB
                ),
                PspGame(
                    id = "ULUS-10086",
                    title = "God of War: Chains of Olympus",
                    filePath = "/storage/emulated/0/PSP/GAME/GodOfWar.iso",
                    coverResName = "img_cover_gow",
                    category = "Action-Adventure",
                    isFavorite = true,
                    fileSize = 1024L * 1024L * 1200L // 1.2GB
                )
            )
            dao.insertGames(games)

            // Seed default saves
            dao.insertSaveState(
                GameSaveState(
                    gameId = "ULUS-10243",
                    slotIndex = 0,
                    timestamp = System.currentTimeMillis() - 7200000,
                    playTimeAtSave = 3600L * 15L, // 15 hours
                    description = "Midgar Sector 8 - Save Slot 1"
                )
            )
            dao.insertSaveState(
                GameSaveState(
                    gameId = "UCUS-98653",
                    slotIndex = 0,
                    timestamp = System.currentTimeMillis() - 3600000,
                    playTimeAtSave = 3600L * 6L, // 6 hours
                    description = "Grand Prix Final Round"
                )
            )

            // Seed default texture packs
            dao.insertTexturePack(
                TexturePack(
                    id = "HD_CC_TEXTURES",
                    gameId = "ULUS-10243",
                    name = "Mako Edition Ultra HD Characters",
                    zipPath = "/storage/emulated/0/PSP/TEXTURES/CC_HD.zip",
                    installDate = System.currentTimeMillis() - 86400000,
                    isEnabled = true
                )
            )
            dao.insertTexturePack(
                TexturePack(
                    id = "RACER_4K_PACK",
                    gameId = "UCUS-98653",
                    name = "Ridge Racer 4K Neon Track Packs",
                    zipPath = "/storage/emulated/0/PSP/TEXTURES/RR_4K.zip",
                    installDate = System.currentTimeMillis(),
                    isEnabled = false
                )
            )

            // Seed presets
            dao.insertShaderPack(
                ShaderPack(
                    id = "CRT_SCANLINES",
                    name = "Retro CRT Scanlines",
                    shaderType = "CRT Shader",
                    codeSnippet = "// Retro CRT Scanline Fragment\nvoid main() {\n  vec2 uv = gl_FragCoord.xy / u_resolution;\n  vec3 color = texture2D(u_texture, uv).rgb;\n  float scanline = sin(uv.y * 800.0) * 0.15;\n  gl_FragColor = vec4(color - scanline, 1.0);\n}",
                    isEnabled = true,
                    creator = "RetroVibe"
                )
            )
            dao.insertShaderPack(
                ShaderPack(
                    id = "FXAA_SLEEK",
                    name = "Sleek FXAA Anti-Aliasing",
                    shaderType = "Anti-Aliasing",
                    codeSnippet = "// Fast Approximate Anti-Aliasing\nvoid main() {\n  gl_FragColor = texture2D(u_texture, uv_diff);\n}",
                    isEnabled = false,
                    creator = "NovaVulkan"
                )
            )
            dao.insertShaderPack(
                ShaderPack(
                    id = "BLOOM_NEON",
                    name = "Neon Hyper-Bloom Shader",
                    shaderType = "Post-Process",
                    codeSnippet = "// Custom Bloom shader for PSP\nvoid main() {\n  vec4 color = texture2D(u_texture, uv);\n  vec4 glow = max(color - 0.5, 0.0) * 2.0;\n  gl_FragColor = color + glow * 0.4;\n}",
                    isEnabled = false,
                    creator = "CyberGamer"
                )
            )
        }
    }
}
