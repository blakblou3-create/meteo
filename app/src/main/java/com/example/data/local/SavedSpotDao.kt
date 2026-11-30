package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedSpotDao {
    @Query("SELECT * FROM saved_spots ORDER BY isCurrentLocation DESC, id ASC")
    fun observeAll(): Flow<List<SavedSpotEntity>>

    @Query("SELECT * FROM saved_spots ORDER BY isCurrentLocation DESC, id ASC")
    suspend fun getAll(): List<SavedSpotEntity>

    @Query("SELECT * FROM saved_spots WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedSpotEntity?

    @Query("SELECT * FROM saved_spots WHERE isCurrentLocation = 1 LIMIT 1")
    suspend fun getCurrentLocationSpot(): SavedSpotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(spot: SavedSpotEntity): Long

    @Update
    suspend fun update(spot: SavedSpotEntity)

    @Query("DELETE FROM saved_spots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM saved_spots")
    suspend fun count(): Int
}
