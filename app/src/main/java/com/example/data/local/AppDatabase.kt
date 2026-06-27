package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.ParticipantDao
import com.example.data.local.dao.RaffleDao
import com.example.data.local.entities.AuditLogEntity
import com.example.data.local.entities.ParticipantEntity
import com.example.data.local.entities.RaffleEntity

@Database(
    entities = [
        RaffleEntity::class,
        ParticipantEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun raffleDao(): RaffleDao
    abstract fun participantDao(): ParticipantDao
    abstract fun auditLogDao(): AuditLogDao
}
