package com.example.data.db

import androidx.room.*
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.data.model.ShaderPack
import com.example.data.model.TexturePack
import kotlinx.coroutines.flow.Flow

@Dao
interface PspGameDao {
    // Game queries
    @Query("SELECT * FROM psp_games ORDER BY lastPlayed DESC, title ASC")
    fun getAllGames(): Flow<List<PspGame>>

    @Query("SELECT * FROM psp_games WHERE id = :id LIMIT 1")
    fun getGameById(id: String): Flow<PspGame?>

    @Query("SELECT * FROM psp_games WHERE id = :id LIMIT 1")
    suspend fun getGameByIdSync(id: String): PspGame?

    @Query("SELECT COUNT(*) FROM psp_games")
    suspend fun getGameCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGame(game: PspGame)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGames(games: List<PspGame>)

    @Update
    suspend fun updateGame(game: PspGame)

    @Delete
    suspend fun deleteGame(game: PspGame)

    @Query("UPDATE psp_games SET playTime = playTime + :elapsedSeconds, lastPlayed = :now WHERE id = :gameId")
    suspend fun updatePlayTime(gameId: String, elapsedSeconds: Long, now: Long)

    // Save state queries
    @Query("SELECT * FROM save_states WHERE gameId = :gameId ORDER BY slotIndex ASC")
    fun getSaveStatesForGame(gameId: String): Flow<List<GameSaveState>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaveState(state: GameSaveState)

    @Query("DELETE FROM save_states WHERE id = :id")
    suspend fun deleteSaveState(id: Int)

    // Texture Pack queries
    @Query("SELECT * FROM texture_packs WHERE gameId = :gameId")
    fun getTexturesForGame(gameId: String): Flow<List<TexturePack>>

    @Query("SELECT * FROM texture_packs")
    fun getAllTexturePacks(): Flow<List<TexturePack>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTexturePack(pack: TexturePack)

    @Query("UPDATE texture_packs SET isEnabled = :enabled WHERE id = :packId")
    suspend fun setTextureEnabled(packId: String, enabled: Boolean)

    @Query("DELETE FROM texture_packs WHERE id = :packId")
    suspend fun deleteTexturePack(packId: String)

    // Shader queries
    @Query("SELECT * FROM shader_packs")
    fun getAllShaders(): Flow<List<ShaderPack>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShaderPack(pack: ShaderPack)

    @Query("UPDATE shader_packs SET isEnabled = :enabled WHERE id = :shaderId")
    suspend fun setShaderEnabled(shaderId: String, enabled: Boolean)

    @Query("DELETE FROM shader_packs WHERE id = :shaderId")
    suspend fun deleteShaderPack(shaderId: String)
}
