package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "psp_games")
data class PspGame(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val coverResName: String, // e.g. "img_cover_crisis"
    val lastPlayed: Long = 0L,
    val playTime: Long = 0L, // in seconds
    val fileSize: Long = 1024L * 1024L * 800L, // default e.g. 800MB
    val fpsLimit: Int = 60,
    val resolutionScale: Int = 2, // 2x PSP, 3x, etc.
    val graphicsApi: String = "Vulkan",
    val frameSkip: Int = 0,
    val selectedShader: String = "None",
    val isFavorite: Boolean = false,
    val category: String = "Action"
)

@Entity(tableName = "save_states")
data class GameSaveState(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameId: String,
    val slotIndex: Int,
    val timestamp: Long,
    val playTimeAtSave: Long,
    val description: String
)

@Entity(tableName = "texture_packs")
data class TexturePack(
    @PrimaryKey val id: String,
    val gameId: String,
    val name: String,
    val zipPath: String,
    val installDate: Long,
    val isEnabled: Boolean = true,
    val fileSizeRaw: Long = 15 * 1024 * 1024 // e.g. 15MB
)

@Entity(tableName = "shader_packs")
data class ShaderPack(
    @PrimaryKey val id: String,
    val name: String,
    val shaderType: String, // post-process, custom color
    val codeSnippet: String,
    val isEnabled: Boolean = false,
    val creator: String = "NovaCommunity"
)
