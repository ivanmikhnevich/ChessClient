package com.example.chessclient.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Upsert suspend fun upsert(game: GameEntity)
    @Query("SELECT * FROM games WHERE gameId = :id") fun observe(id: String): Flow<GameEntity?>
    @Query("SELECT * FROM games WHERE gameId = :id") suspend fun get(id: String): GameEntity?
    @Query("SELECT * FROM games WHERE status != 'FINISHED' ORDER BY updatedAt DESC") fun activeGames(): Flow<List<GameEntity>>
    @Query("SELECT * FROM games ORDER BY updatedAt DESC LIMIT :limit") fun recentGames(limit: Int = 20): Flow<List<GameEntity>>
    @Query("DELETE FROM games WHERE gameId = :id") suspend fun delete(id: String)
}