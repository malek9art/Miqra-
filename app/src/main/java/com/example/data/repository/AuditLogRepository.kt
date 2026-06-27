package com.example.data.repository

import com.example.data.local.dao.AuditLogDao
import com.example.data.local.entities.AuditLogEntity
import com.example.utils.HashUtils
import kotlinx.coroutines.flow.Flow

class AuditLogRepository(private val auditLogDao: AuditLogDao) {
    val allLogs: Flow<List<AuditLogEntity>> = auditLogDao.getAllLogs()

    fun getLogsForRaffle(raffleId: Long): Flow<List<AuditLogEntity>> = 
        auditLogDao.getLogsForRaffle(raffleId)

    suspend fun logAction(raffleId: Long?, action: String, details: String) {
        val timestamp = System.currentTimeMillis()
        val integrityPayload = "${raffleId ?: 0}_${action}_${details}_${timestamp}"
        val integrityHash = HashUtils.sha256(integrityPayload)
        
        val log = AuditLogEntity(
            raffleId = raffleId,
            action = action,
            details = details,
            timestamp = timestamp,
            integrityHash = integrityHash
        )
        auditLogDao.insertLog(log)
    }
}
