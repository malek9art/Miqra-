package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.RaffleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RaffleDao {
    @Query("SELECT * FROM raffles ORDER BY drawDateTime DESC")
    fun getAllRaffles(): Flow<List<RaffleEntity>>

    @Query("SELECT * FROM raffles WHERE id = :id")
    fun getRaffleById(id: Long): Flow<RaffleEntity?>

    @Query("SELECT * FROM raffles WHERE id = :id")
    suspend fun getRaffleByIdOneShot(id: Long): RaffleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRaffle(raffle: RaffleEntity): Long

    @Update
    suspend fun updateRaffle(raffle: RaffleEntity)

    @Delete
    suspend fun deleteRaffle(raffle: RaffleEntity)

    @Query("DELETE FROM raffles WHERE id = :id")
    suspend fun deleteRaffleById(id: Long)
}
