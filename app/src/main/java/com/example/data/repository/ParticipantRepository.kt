package com.example.data.repository

import com.example.data.local.dao.ParticipantDao
import com.example.data.local.entities.ParticipantEntity
import kotlinx.coroutines.flow.Flow

class ParticipantRepository(private val participantDao: ParticipantDao) {
    fun getParticipants(raffleId: Long): Flow<List<ParticipantEntity>> = 
        participantDao.getParticipantsForRaffle(raffleId)

    suspend fun getParticipantsOneShot(raffleId: Long): List<ParticipantEntity> = 
        participantDao.getParticipantsForRaffleOneShot(raffleId)

    fun getWinners(raffleId: Long): Flow<List<ParticipantEntity>> = 
        participantDao.getWinnersForRaffle(raffleId)

    suspend fun insertParticipant(participant: ParticipantEntity): Long = 
        participantDao.insertParticipant(participant)

    suspend fun insertParticipants(participants: List<ParticipantEntity>) = 
        participantDao.insertParticipants(participants)

    suspend fun updateParticipant(participant: ParticipantEntity) = 
        participantDao.updateParticipant(participant)

    suspend fun deleteParticipant(participant: ParticipantEntity) = 
        participantDao.deleteParticipant(participant)

    suspend fun clearParticipants(raffleId: Long) = 
        participantDao.clearParticipantsForRaffle(raffleId)

    suspend fun hasParticipantWonPreviously(phone: String, email: String): Boolean = 
        participantDao.hasParticipantWonPreviously(phone, email)

    fun getAllRecentWinners(): Flow<List<ParticipantEntity>> =
        participantDao.getAllRecentWinners()
}
