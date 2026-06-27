package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.preferences.SettingsManager
import com.example.data.repository.AuditLogRepository
import com.example.data.repository.ParticipantRepository
import com.example.data.repository.RaffleRepository

class MiqraApplication : Application() {
    
    // Instantiated manually for 100% stable dependency injection without plugin complications
    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "miqra_database"
        )
        .fallbackToDestructiveMigration() // ensures smooth upgrades during development
        .build()
    }

    val settingsManager: SettingsManager by lazy {
        SettingsManager(this)
    }

    val raffleRepository: RaffleRepository by lazy {
        RaffleRepository(database.raffleDao())
    }

    val participantRepository: ParticipantRepository by lazy {
        ParticipantRepository(database.participantDao())
    }

    val auditLogRepository: AuditLogRepository by lazy {
        AuditLogRepository(database.auditLogDao())
    }

    override fun onCreate() {
        super.onCreate()
        com.example.data.repository.FirebaseSyncManager.initialize(this)
    }
}
