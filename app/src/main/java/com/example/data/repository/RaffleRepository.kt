package com.example.data.repository

import com.example.data.local.dao.RaffleDao
import com.example.data.local.entities.RaffleEntity
import kotlinx.coroutines.flow.Flow

class RaffleRepository(private val raffleDao: RaffleDao) {
    val allRaffles: Flow<List<RaffleEntity>> = raffleDao.getAllRaffles()

    fun getRaffleById(id: Long): Flow<RaffleEntity?> = raffleDao.getRaffleById(id)

    suspend fun getRaffleByIdOneShot(id: Long): RaffleEntity? = raffleDao.getRaffleByIdOneShot(id)

    suspend fun insertRaffle(raffle: RaffleEntity): Long = raffleDao.insertRaffle(raffle)

    suspend fun updateRaffle(raffle: RaffleEntity) = raffleDao.updateRaffle(raffle)

    suspend fun deleteRaffle(id: Long) = raffleDao.deleteRaffleById(id)
}
