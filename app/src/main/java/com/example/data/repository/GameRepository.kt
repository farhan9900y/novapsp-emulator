package com.example.data.repository

import com.example.data.db.PspGameDao
import com.example.data.model.GameSaveState
import com.example.data.model.PspGame
import com.example.data.model.ShaderPack
import com.example.data.model.TexturePack
import kotlinx.coroutines.flow.Flow

class GameRepository(private val gameDao: PspGameDao) {

    val allGames: Flow<List<PspGame>> = gameDao.getAllGames()
    val allShaders: Flow<List<ShaderPack>> = gameDao.getAllShaders()
    val allTexturePacks: Flow<List<TexturePack>> = gameDao.getAllTexturePacks()

    fun getGameById(id: String): Flow<PspGame?> = gameDao.getGameById(id)

    suspend fun getGameByIdSync(id: String): PspGame? = gameDao.getGameByIdSync(id)

    suspend fun getGameCount(): Int = gameDao.getGameCount()

    suspend fun insertGame(game: PspGame) = gameDao.insertGame(game)

    suspend fun updateGame(game: PspGame) = gameDao.updateGame(game)

    suspend fun deleteGame(game: PspGame) = gameDao.deleteGame(game)

    suspend fun updatePlayTime(gameId: String, elapsedSeconds: Long, now: Long) =
        gameDao.updatePlayTime(gameId, elapsedSeconds, now)

    fun getSaveStatesForGame(gameId: String): Flow<List<GameSaveState>> =
        gameDao.getSaveStatesForGame(gameId)

    suspend fun insertSaveState(state: GameSaveState) = gameDao.insertSaveState(state)

    suspend fun deleteSaveState(id: Int) = gameDao.deleteSaveState(id)

    fun getTexturesForGame(gameId: String): Flow<List<TexturePack>> =
        gameDao.getTexturesForGame(gameId)

    suspend fun insertTexturePack(pack: TexturePack) = gameDao.insertTexturePack(pack)

    suspend fun setTextureEnabled(packId: String, enabled: Boolean) =
        gameDao.setTextureEnabled(packId, enabled)

    suspend fun deleteTexturePack(packId: String) = gameDao.deleteTexturePack(packId)

    suspend fun insertShaderPack(pack: ShaderPack) = gameDao.insertShaderPack(pack)

    suspend fun setShaderEnabled(shaderId: String, enabled: Boolean) =
        gameDao.setShaderEnabled(shaderId, enabled)

    suspend fun deleteShaderPack(shaderId: String) = gameDao.deleteShaderPack(shaderId)
}
