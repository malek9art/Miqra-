package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.ParticipantEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParticipantDao {
    @Query("SELECT * FROM participants WHERE raffleId = :raffleId ORDER BY id ASC")
    fun getParticipantsForRaffle(raffleId: Long): Flow<List<ParticipantEntity>>

    @Query("SELECT * FROM participants WHERE raffleId = :raffleId ORDER BY id ASC")
    suspend fun getParticipantsForRaffleOneShot(raffleId: Long): List<ParticipantEntity>

    @Query("SELECT * FROM participants WHERE raffleId = :raffleId AND isWinner = 1 ORDER BY winnerRank ASC")
    fun getWinnersForRaffle(raffleId: Long): Flow<List<ParticipantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipant(participant: ParticipantEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticipants(participants: List<ParticipantEntity>)

    @Update
    suspend fun updateParticipant(participant: ParticipantEntity)

    @Delete
    suspend fun deleteParticipant(participant: ParticipantEntity)

    @Query("DELETE FROM participants WHERE raffleId = :raffleId")
    suspend fun clearParticipantsForRaffle(raffleId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM participants WHERE (phone = :phone AND :phone != '') OR (email = :email AND :email != '') AND isWinner = 1)")
    suspend fun hasParticipantWonPreviously(phone: String, email: String): Boolean

    @Query("SELECT * FROM participants WHERE isWinner = 1 ORDER BY id DESC LIMIT 10")
    fun getAllRecentWinners(): Flow<List<ParticipantEntity>>
}
