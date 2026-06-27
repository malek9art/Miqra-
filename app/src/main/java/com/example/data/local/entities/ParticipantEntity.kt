package com.example.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "participants",
    foreignKeys = [
        ForeignKey(
            entity = RaffleEntity::class,
            parentColumns = ["id"],
            childColumns = ["raffleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["raffleId"])]
)
data class ParticipantEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val raffleId: Long,
    val name: String,
    val phone: String,
    val email: String,
    val source: String, // Manual, CSV, Paste, Telegram, etc.
    val addedAt: Long = System.currentTimeMillis(),
    val isDisqualified: Boolean = false,
    val isWinner: Boolean = false,
    val winnerRank: Int? = null, // 1 for first winner, 2 for second, etc.
    val winningSeedHash: String? = null // Specific Verification proof for this participant winning
)
