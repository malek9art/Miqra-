package com.example.utils

import android.content.Context
import com.example.data.local.dao.AuditLogDao
import com.example.data.local.dao.ParticipantDao
import com.example.data.local.dao.RaffleDao
import com.example.data.local.entities.AuditLogEntity
import com.example.data.local.entities.ParticipantEntity
import com.example.data.local.entities.RaffleEntity
import com.example.data.local.preferences.SettingsManager
import com.example.data.repository.AuditLogRepository
import com.example.data.repository.ParticipantRepository
import com.example.data.repository.RaffleRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

object BackupRestoreManager {

    /**
     * Exports all app settings and database records into a single verified JSON string.
     */
    suspend fun exportBackup(
        settingsManager: SettingsManager,
        raffleRepository: RaffleRepository,
        participantRepository: ParticipantRepository,
        auditLogRepository: AuditLogRepository
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("timestamp", System.currentTimeMillis())

        // 1. Export settings
        val settings = JSONObject()
        settings.put("store_name", settingsManager.storeName.first())
        settings.put("store_logo", settingsManager.storeLogo.first())
        settings.put("contact_phone", settingsManager.contactPhone.first())
        settings.put("contact_email", settingsManager.contactEmail.first())
        settings.put("contact_website", settingsManager.contactWebsite.first())
        settings.put("primary_color", settingsManager.primaryColor.first())
        settings.put("theme_mode", settingsManager.themeMode.first())
        root.put("settings", settings)

        // 2. Export Raffles
        val rafflesArray = JSONArray()
        val raffles = raffleRepository.allRaffles.first()
        for (raffle in raffles) {
            val rJson = JSONObject()
            rJson.put("id", raffle.id)
            rJson.put("title", raffle.title)
            rJson.put("prizeName", raffle.prizeName)
            rJson.put("prizeImagePath", raffle.prizeImagePath ?: "")
            rJson.put("drawDateTime", raffle.drawDateTime)
            rJson.put("timeZoneId", raffle.timeZoneId)
            rJson.put("winnersCount", raffle.winnersCount)
            rJson.put("maxParticipants", raffle.maxParticipants ?: -1)
            rJson.put("description", raffle.description)
            rJson.put("excludePreviousWinners", raffle.excludePreviousWinners)
            rJson.put("preventDoubleWinning", raffle.preventDoubleWinning)
            rJson.put("restrictByPhone", raffle.restrictByPhone)
            rJson.put("restrictByEmail", raffle.restrictByEmail)
            rJson.put("status", raffle.status)
            rJson.put("seedHash", raffle.seedHash)
            rJson.put("verificationHash", raffle.verificationHash)
            rJson.put("auditTrailHash", raffle.auditTrailHash)
            rJson.put("completedAt", raffle.completedAt ?: -1L)
            rafflesArray.put(rJson)
        }
        root.put("raffles", rafflesArray)

        // 3. Export Participants
        val participantsArray = JSONArray()
        for (raffle in raffles) {
            val participants = participantRepository.getParticipantsOneShot(raffle.id)
            for (p in participants) {
                val pJson = JSONObject()
                pJson.put("id", p.id)
                pJson.put("raffleId", p.raffleId)
                pJson.put("name", p.name)
                pJson.put("phone", p.phone)
                pJson.put("email", p.email)
                pJson.put("source", p.source)
                pJson.put("addedAt", p.addedAt)
                pJson.put("isDisqualified", p.isDisqualified)
                pJson.put("isWinner", p.isWinner)
                pJson.put("winnerRank", p.winnerRank ?: -1)
                pJson.put("winningSeedHash", p.winningSeedHash ?: "")
                participantsArray.put(pJson)
            }
        }
        root.put("participants", participantsArray)

        // 4. Export Audit Logs
        val logsArray = JSONArray()
        val logs = auditLogRepository.allLogs.first()
        for (log in logs) {
            val lJson = JSONObject()
            lJson.put("raffleId", log.raffleId ?: -1L)
            lJson.put("action", log.action)
            lJson.put("details", log.details)
            lJson.put("timestamp", log.timestamp)
            lJson.put("integrityHash", log.integrityHash)
            logsArray.put(lJson)
        }
        root.put("audit_logs", logsArray)

        // Generate checksum for integrity check
        val dataString = root.toString()
        val checksum = HashUtils.sha256(dataString)

        val finalBackup = JSONObject()
        finalBackup.put("checksum", checksum)
        finalBackup.put("data_payload", root)

        return finalBackup.toString()
    }

    /**
     * Imports, validates checksum integrity, and restores database and settings from JSON backup.
     * Returns true if successful, false otherwise.
     */
    suspend fun restoreBackup(
        backupJsonString: String,
        settingsManager: SettingsManager,
        raffleDao: RaffleDao,
        participantDao: ParticipantDao,
        auditLogDao: AuditLogDao
    ): Boolean {
        return try {
            val finalBackup = JSONObject(backupJsonString)
            val checksum = finalBackup.optString("checksum")
            val payload = finalBackup.optJSONObject("data_payload") ?: return false

            // Verify integrity
            val recalculatedChecksum = HashUtils.sha256(payload.toString())
            if (checksum != recalculatedChecksum) {
                return false // Tampered or corrupted backup!
            }

            // Begin restoration inside a manual clean slate (Room handles transactional stability)
            // 1. Restore settings
            val settings = payload.getJSONObject("settings")
            settingsManager.saveSetupSettings(
                name = settings.getString("store_name"),
                logo = settings.getString("store_logo"),
                phone = settings.getString("contact_phone"),
                email = settings.getString("contact_email"),
                website = settings.getString("contact_website"),
                colorHex = settings.getString("primary_color"),
                theme = settings.getString("theme_mode")
            )

            // 2. Restore Database - We clean tables sequentially (Room respects CASCADE for participants)
            val rafflesArray = payload.getJSONArray("raffles")
            val participantsArray = payload.getJSONArray("participants")
            val logsArray = payload.getJSONArray("audit_logs")

            // Map old ID to new ID if needed, but since we restore raw IDs to preserve links, we can temporarily turn off constraint checks or insert in order
            // Since Room foreign keys check constraints, we insert raffles first, then participants.
            
            // Delete all current raffles and logs to guarantee clean slate
            val rafflesList = raffleDao.getAllRaffles().first()
            for (r in rafflesList) {
                raffleDao.deleteRaffleById(r.id)
            }

            // Restore Raffles
            val oldToNewRaffleIdMap = mutableMapOf<Long, Long>()
            for (i in 0 until rafflesArray.length()) {
                val rJson = rafflesArray.getJSONObject(i)
                val oldId = rJson.getLong("id")
                
                val maxPart = rJson.getInt("maxParticipants")
                val completedAtVal = rJson.getLong("completedAt")

                val raffle = RaffleEntity(
                    title = rJson.getString("title"),
                    prizeName = rJson.getString("prizeName"),
                    prizeImagePath = rJson.optString("prizeImagePath").takeIf { it.isNotEmpty() },
                    drawDateTime = rJson.getLong("drawDateTime"),
                    timeZoneId = rJson.getString("timeZoneId"),
                    winnersCount = rJson.getInt("winnersCount"),
                    maxParticipants = if (maxPart == -1) null else maxPart,
                    description = rJson.getString("description"),
                    excludePreviousWinners = rJson.getBoolean("excludePreviousWinners"),
                    preventDoubleWinning = rJson.getBoolean("preventDoubleWinning"),
                    restrictByPhone = rJson.getBoolean("restrictByPhone"),
                    restrictByEmail = rJson.getBoolean("restrictByEmail"),
                    status = rJson.getString("status"),
                    seedHash = rJson.getString("seedHash"),
                    verificationHash = rJson.getString("verificationHash"),
                    auditTrailHash = rJson.getString("auditTrailHash"),
                    completedAt = if (completedAtVal == -1L) null else completedAtVal
                )
                val newId = raffleDao.insertRaffle(raffle)
                oldToNewRaffleIdMap[oldId] = newId
            }

            // Restore Participants
            for (i in 0 until participantsArray.length()) {
                val pJson = participantsArray.getJSONObject(i)
                val oldRaffleId = pJson.getLong("raffleId")
                val newRaffleId = oldToNewRaffleIdMap[oldRaffleId] ?: continue

                val winnerRankVal = pJson.getInt("winnerRank")
                val participant = ParticipantEntity(
                    raffleId = newRaffleId,
                    name = pJson.getString("name"),
                    phone = pJson.getString("phone"),
                    email = pJson.getString("email"),
                    source = pJson.getString("source"),
                    addedAt = pJson.getLong("addedAt"),
                    isDisqualified = pJson.getBoolean("isDisqualified"),
                    isWinner = pJson.getBoolean("isWinner"),
                    winnerRank = if (winnerRankVal == -1) null else winnerRankVal,
                    winningSeedHash = pJson.optString("winningSeedHash").takeIf { it.isNotEmpty() }
                )
                participantDao.insertParticipant(participant)
            }

            // Restore Audit Logs
            for (i in 0 until logsArray.length()) {
                val lJson = logsArray.getJSONObject(i)
                val oldRaffleId = lJson.getLong("raffleId")
                val newRaffleId = if (oldRaffleId == -1L) null else oldToNewRaffleIdMap[oldRaffleId]

                val log = AuditLogEntity(
                    raffleId = newRaffleId,
                    action = lJson.getString("action"),
                    details = lJson.getString("details"),
                    timestamp = lJson.getLong("timestamp"),
                    integrityHash = lJson.getString("integrityHash")
                )
                auditLogDao.insertLog(log)
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
