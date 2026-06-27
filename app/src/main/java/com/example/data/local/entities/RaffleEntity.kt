package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "raffles")
data class RaffleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prizeName: String,
    val prizeImagePath: String? = null,
    val drawDateTime: Long, // timestamp
    val timeZoneId: String,
    val winnersCount: Int = 1,
    val maxParticipants: Int? = null,
    val description: String,
    
    // Raffle Rules
    val excludePreviousWinners: Boolean = true,
    val preventDoubleWinning: Boolean = true,
    val restrictByPhone: Boolean = false,
    val restrictByEmail: Boolean = false,
    
    // Status: DRAFT, SCHEDULED, COMPLETED, REDRAW, CANCELLED
    val status: String = "SCHEDULED",
    
    // Transparency & Cryptographic Verifiability
    val seedHash: String = "",
    val verificationHash: String = "",
    val auditTrailHash: String = "",
    val completedAt: Long? = null
)
