package de.yanneckreiss.mlkittutorial.topup.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TopUpDao {
    @Query("SELECT * FROM top_ups ORDER BY timestamp DESC")
    fun getAll(): Flow<List<TopUp>>

    @Insert
    suspend fun insert(topUp: TopUp): Long

    @Query("DELETE FROM top_ups WHERE id = :id")
    suspend fun deleteById(id: Int)
}
