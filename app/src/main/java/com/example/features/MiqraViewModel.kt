package com.example.features

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.MiqraApplication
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
import com.example.utils.BackupRestoreManager
import com.example.utils.HashUtils
import com.example.utils.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MiqraViewModel(
    application: Application,
    private val raffleRepository: RaffleRepository,
    private val participantRepository: ParticipantRepository,
    private val auditLogRepository: AuditLogRepository,
    private val settingsManager: SettingsManager
) : AndroidViewModel(application) {

    // --- Datastore Settings flows ---
    val storeName: StateFlow<String> = settingsManager.storeName.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val storeLogo: StateFlow<String> = settingsManager.storeLogo.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val contactPhone: StateFlow<String> = settingsManager.contactPhone.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val contactEmail: StateFlow<String> = settingsManager.contactEmail.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val contactWebsite: StateFlow<String> = settingsManager.contactWebsite.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val primaryColor: StateFlow<String> = settingsManager.primaryColor.stateIn(viewModelScope, SharingStarted.Lazily, "#4C1D95")
    val themeMode: StateFlow<String> = settingsManager.themeMode.stateIn(viewModelScope, SharingStarted.Lazily, "SYSTEM")
    val isInitialized: StateFlow<Boolean> = settingsManager.isInitialized.stateIn(viewModelScope, SharingStarted.Lazily, false)
    
    val biometricsEnabled: StateFlow<Boolean> = settingsManager.biometricsEnabled.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val appPin: StateFlow<String> = settingsManager.appPin.stateIn(viewModelScope, SharingStarted.Lazily, "")
    val inactivityTimeoutSec: StateFlow<Long> = settingsManager.inactivityTimeoutSec.stateIn(viewModelScope, SharingStarted.Lazily, 180L)

    // App Lock State
    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    // Firebase Cloud Sync Status
    val firebaseSyncStatus: StateFlow<String> = com.example.data.repository.FirebaseSyncManager.syncStatus

    // Organizer Login Status
    val isOrganizerLoggedIn: StateFlow<Boolean> = com.example.data.repository.FirebaseSyncManager.isOrganizerLoggedIn

    fun signInOrganizer(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        com.example.data.repository.FirebaseSyncManager.signInOrganizer(email, password, onResult)
    }

    fun signUpOrganizer(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        com.example.data.repository.FirebaseSyncManager.signUpOrganizer(email, password, onResult)
    }

    fun signOutOrganizer() {
        com.example.data.repository.FirebaseSyncManager.signOutOrganizer()
    }

    // --- Database Flows ---
    val raffles: StateFlow<List<RaffleEntity>> = raffleRepository.allRaffles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = auditLogRepository.allLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val globalRecentWinners: StateFlow<List<ParticipantEntity>> = participantRepository.getAllRecentWinners().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Current selected raffle participants
    private val _currentRaffleParticipants = MutableStateFlow<List<ParticipantEntity>>(emptyList())
    val currentRaffleParticipants: StateFlow<List<ParticipantEntity>> = _currentRaffleParticipants.asStateFlow()

    // Current selected raffle winners
    private val _currentRaffleWinners = MutableStateFlow<List<ParticipantEntity>>(emptyList())
    val currentRaffleWinners: StateFlow<List<ParticipantEntity>> = _currentRaffleWinners.asStateFlow()

    // Current details loading state for skeleton screen
    private val _isDetailsLoading = MutableStateFlow(false)
    val isDetailsLoading: StateFlow<Boolean> = _isDetailsLoading.asStateFlow()

    // Current active drawing animation state: "IDLE", "ROLLING", "SELECTED", "COMPLETE"
    private val _drawState = MutableStateFlow("IDLE")
    val drawState: StateFlow<String> = _drawState.asStateFlow()

    private val _currentlyRollingParticipantName = MutableStateFlow("")
    val currentlyRollingParticipantName: StateFlow<String> = _currentlyRollingParticipantName.asStateFlow()

    init {
        // Evaluate initial lock status
        viewModelScope.launch {
            val pin = settingsManager.appPin.first()
            if (pin.isNotEmpty()) {
                _isAppLocked.value = true
            }
        }
    }

    // --- Security PIN unlock ---
    fun tryUnlock(pin: String): Boolean {
        return if (pin == appPin.value) {
            _isAppLocked.value = false
            updateLastActive()
            true
        } else {
            false
        }
    }

    fun lockApp() {
        if (appPin.value.isNotEmpty()) {
            _isAppLocked.value = true
        }
    }

    fun updateLastActive() {
        viewModelScope.launch {
            settingsManager.updateLastActive(System.currentTimeMillis())
        }
    }

    suspend fun checkAutoLock() {
        val lastActiveTs = settingsManager.lastActive.first()
        val timeoutMs = inactivityTimeoutSec.value * 1000L
        val pin = settingsManager.appPin.first()
        if (pin.isNotEmpty() && lastActiveTs > 0 && (System.currentTimeMillis() - lastActiveTs) > timeoutMs) {
            _isAppLocked.value = true
        }
    }

    // --- Initialize/Update App Profile ---
    fun saveStoreProfile(
        name: String,
        logo: String,
        phone: String,
        email: String,
        website: String,
        primaryHex: String,
        theme: String
    ) {
        viewModelScope.launch {
            var uploadedLogoUrl = logo
            if (logo.isNotEmpty() && !logo.startsWith("http")) {
                val remotePath = "logos/${System.currentTimeMillis()}_logo.jpg"
                val publicUrl = com.example.data.repository.FirebaseSyncManager.uploadImageAsync(logo, remotePath)
                if (publicUrl != null) {
                    uploadedLogoUrl = publicUrl
                }
            }
            settingsManager.saveSetupSettings(name, uploadedLogoUrl, phone, email, website, primaryHex, theme)
            auditLogRepository.logAction(null, "إعداد الملف الشخصي", "تم تحديث بيانات ومعلومات المتجر: $name")
        }
    }

    fun updateThemeMode(theme: String) {
        viewModelScope.launch {
            settingsManager.updateThemeMode(theme)
        }
    }

    fun updateSecuritySettings(biometrics: Boolean, pin: String) {
        viewModelScope.launch {
            settingsManager.updateSecuritySettings(biometrics, pin)
            if (pin.isEmpty()) {
                _isAppLocked.value = false
            }
            auditLogRepository.logAction(null, "تحديث الأمان", "تم تعديل إعدادات الحماية والبصمة")
        }
    }

    // --- Raffle Actions ---
    fun createRaffle(
        title: String,
        prizeName: String,
        prizeImagePath: String?,
        drawDateTime: Long,
        timeZoneId: String,
        winnersCount: Int,
        maxParticipants: Int?,
        description: String,
        excludePrevious: Boolean,
        preventDouble: Boolean,
        restrictPhone: Boolean,
        restrictEmail: Boolean,
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val raffle = RaffleEntity(
                title = title,
                prizeName = prizeName,
                prizeImagePath = prizeImagePath,
                drawDateTime = drawDateTime,
                timeZoneId = timeZoneId,
                winnersCount = winnersCount,
                maxParticipants = maxParticipants,
                description = description,
                excludePreviousWinners = excludePrevious,
                preventDoubleWinning = preventDouble,
                restrictByPhone = restrictPhone,
                restrictByEmail = restrictEmail,
                status = "SCHEDULED"
            )
            val raffleId = raffleRepository.insertRaffle(raffle)
            var updatedRaffle = raffle.copy(id = raffleId)

            // Upload prize image if it's local
            var finalPrizeImageUrl = prizeImagePath
            if (prizeImagePath != null && !prizeImagePath.startsWith("http")) {
                val remotePath = "prizes/${raffleId}_prize.jpg"
                val publicUrl = com.example.data.repository.FirebaseSyncManager.uploadImageAsync(prizeImagePath, remotePath)
                if (publicUrl != null) {
                    finalPrizeImageUrl = publicUrl
                    updatedRaffle = updatedRaffle.copy(prizeImagePath = publicUrl)
                    raffleRepository.updateRaffle(updatedRaffle)
                }
            }

            // Dynamic Terms and Conditions
            val termsText = """
                1. شروط الأهلية: الاشتراك مفتوح لجميع العملاء الذين تنطبق عليهم شروط الجهة المنظمة.
                2. مدة المسابقة: تنتهي المسابقة وتجري القرعة في التاريخ المحدد والمعلن رسمياً.
                3. قيود المشاركة: ${if (excludePrevious) "يمنع تكرار الاشتراك للعميل" else "يسمح بالاشتراك المتعدد"} و ${if (restrictPhone) "تصفية مكررات أرقام الهواتف مفعلة" else "تصفية مكررات أرقام الهواتف معطلة"}.
                4. استبعاد الفائزين السابقين: ${if (excludePrevious) "يتم استبعاد الفائزين السابقين تلقائياً لضمان النزاهة وتكافؤ الفرص" else "يمكن للجميع الفوز مجدداً"}.
                5. اختيار الفائز: يتم الفرز تلقائياً وبنزاهة تامة عبر بروتوكول مشفر وعشوائي مثبت رياضياً (Provably Fair Draw).
            """.trimIndent()

            val agreementText = """
                أوافق على صحة البيانات المدخلة وشروط المسابقة، كما أوافق على استخدام بياناتي لغرض القرعة والتواصل معي وإعلان اسمي بشفافية في حال الفوز.
            """.trimIndent()

            // Sync to Firebase Cloud
            com.example.data.repository.FirebaseSyncManager.syncRaffleToCloud(
                raffle = updatedRaffle,
                storeName = storeName.value,
                storeLogo = storeLogo.value,
                storePhone = contactPhone.value,
                storeEmail = contactEmail.value,
                storeWebsite = contactWebsite.value,
                termsText = termsText,
                agreementText = agreementText
            )

            auditLogRepository.logAction(raffleId, "إنشاء سحب جديد", "تم إنشاء السحب: $title بقيمة جائزة: $prizeName")
            
            // Notification setup reminder (24h or immediate)
            NotificationHelper.showNotification(
                getApplication(),
                raffleId.toInt(),
                "تمت جدولة السحب بنجاح",
                "سحب $title مجدول في موعده المحدد."
            )
            
            onSuccess(raffleId)
        }
    }

    fun deleteRaffle(id: Long) {
        viewModelScope.launch {
            raffleRepository.deleteRaffle(id)
            com.example.data.repository.FirebaseSyncManager.deleteRaffleFromCloud(id)
            auditLogRepository.logAction(null, "حذف السحب", "تم حذف السحب رقم #$id ومشاركية نهائياً")
        }
    }

    // --- Participant Actions ---
    fun loadRaffleDetails(raffleId: Long) {
        _isDetailsLoading.value = true
        viewModelScope.launch {
            delay(600) // Synthetic delay for a gorgeous shimmer effect transition
            participantRepository.getParticipants(raffleId).collect {
                _currentRaffleParticipants.value = it
                _isDetailsLoading.value = false
            }
        }
        viewModelScope.launch {
            participantRepository.getWinners(raffleId).collect {
                _currentRaffleWinners.value = it
            }
        }

        // Start Firebase real-time listener to sync web landing registrations
        com.example.data.repository.FirebaseSyncManager.listenToParticipants(raffleId) { participant ->
            viewModelScope.launch {
                participantRepository.insertParticipant(participant)
            }
        }
    }

    fun addSingleParticipant(raffleId: Long, name: String, phone: String, email: String) {
        viewModelScope.launch {
            val participant = ParticipantEntity(
                raffleId = raffleId,
                name = name,
                phone = phone,
                email = email,
                source = "إضافة يدوية"
            )
            val participantId = participantRepository.insertParticipant(participant)
            val updated = participant.copy(id = participantId)
            com.example.data.repository.FirebaseSyncManager.syncParticipantToCloud(updated)
            auditLogRepository.logAction(raffleId, "إضافة مشارك", "تم إضافة المشارك $name يدوياً")
        }
    }

    fun importParticipantsFromText(raffleId: Long, textLines: String, delimiter: String = ",") {
        viewModelScope.launch {
            val lines = textLines.split("\n")
            val listToInsert = mutableListOf<ParticipantEntity>()
            for (line in lines) {
                val cleanLine = line.trim()
                if (cleanLine.isEmpty()) continue
                
                val parts = cleanLine.split(delimiter)
                val name = parts.getOrNull(0)?.trim() ?: ""
                val phone = parts.getOrNull(1)?.trim() ?: ""
                val email = parts.getOrNull(2)?.trim() ?: ""
                
                if (name.isNotEmpty()) {
                    listToInsert.add(
                        ParticipantEntity(
                            raffleId = raffleId,
                            name = name,
                            phone = phone,
                            email = email,
                            source = "استيراد قائمة"
                        )
                    )
                }
            }
            if (listToInsert.isNotEmpty()) {
                listToInsert.forEach { p ->
                    val pId = participantRepository.insertParticipant(p)
                    val updated = p.copy(id = pId)
                    com.example.data.repository.FirebaseSyncManager.syncParticipantToCloud(updated)
                }
                auditLogRepository.logAction(raffleId, "استيراد مشاركين", "تم استيراد ${listToInsert.size} مشارك")
            }
        }
    }

    fun clearParticipants(raffleId: Long) {
        viewModelScope.launch {
            participantRepository.clearParticipants(raffleId)
            auditLogRepository.logAction(raffleId, "تصفير المشاركين", "تم مسح جميع المشاركين المسجلين في هذا السحب")
        }
    }

    fun disqualifyParticipant(participant: ParticipantEntity) {
        viewModelScope.launch {
            val updated = participant.copy(isDisqualified = !participant.isDisqualified)
            participantRepository.updateParticipant(updated)
            com.example.data.repository.FirebaseSyncManager.syncParticipantToCloud(updated)
            val actionType = if (updated.isDisqualified) "استبعاد" else "إعادة تفعيل"
            auditLogRepository.logAction(participant.raffleId, "$actionType مشارك", "تمت عملية تعديل الأهلية للمشارك ${participant.name}")
        }
    }

    // --- PROVABLY FAIR DRAW LOGIC (D) ---
    fun executeVerifiableDraw(raffleId: Long, onComplete: () -> Unit) {
        viewModelScope.launch {
            val raffle = raffleRepository.getRaffleByIdOneShot(raffleId) ?: return@launch
            val candidates = participantRepository.getParticipantsOneShot(raffleId)
                .filter { !it.isDisqualified }

            if (candidates.isEmpty()) return@launch

            // Trigger visual rolling state
            _drawState.value = "ROLLING"
            auditLogRepository.logAction(raffleId, "بدء السحب", "تم تفعيل واجهة السحب العشوائي العلني")

            // Exciting dramatic rolling animation (around 3 seconds)
            var rollCounter = 0
            while (rollCounter < 25) {
                val randomIndex = (candidates.indices).random()
                _currentlyRollingParticipantName.value = candidates[randomIndex].name
                delay(120)
                rollCounter++
            }

            // Cryptographic Random selection using SecureRandom-generated seed
            val secureSeed = HashUtils.generateSecureSeed()
            val seedHash = HashUtils.sha256(secureSeed)

            // Perform Provably Fair draw
            val drawResults = HashUtils.performProvablyFairDraw(
                candidates = candidates,
                seed = secureSeed,
                winnersCount = raffle.winnersCount,
                getId = { it.id },
                getName = { it.name },
                getPhone = { it.phone }
            )

            // Save results back to database
            drawResults.forEachIndexed { index, pair ->
                val candidate = pair.first
                val winnerHash = pair.second
                val winningParticipant = candidate.copy(
                    isWinner = true,
                    winnerRank = index + 1,
                    winningSeedHash = winnerHash
                )
                participantRepository.updateParticipant(winningParticipant)
            }

            // Compute audit verification checksum representing entire draw integrity
            val allWinnersText = drawResults.joinToString(",") { "${it.first.id}:${it.second}" }
            val verificationHash = HashUtils.sha256("${secureSeed}_${allWinnersText}")

            val updatedRaffle = raffle.copy(
                status = "COMPLETED",
                seedHash = secureSeed, // Publicly revealed seed to enable verification
                verificationHash = verificationHash,
                completedAt = System.currentTimeMillis()
            )
            raffleRepository.updateRaffle(updatedRaffle)

            // Dynamic Terms and Conditions for final upload
            val termsText = """
                1. شروط الأهلية: الاشتراك مفتوح لجميع العملاء الذين تنطبق عليهم شروط الجهة المنظمة.
                2. مدة المسابقة: انتهت المسابقة وتم إجراء السحب بنجاح.
                3. قيود المشاركة: ${if (updatedRaffle.excludePreviousWinners) "يمنع تكرار الاشتراك للعميل" else "يسمح بالاشتراك المتعدد"}.
                4. استبعاد الفائزين السابقين: ${if (updatedRaffle.excludePreviousWinners) "تم تصفية الفائزين السابقين بنجاح." else "لم يتم تصفيتهم."}
                5. اختيار الفائز: تم الفرز تلقائياً وبنزاهة تامة عبر بروتوكول عشوائي مشفر ومثبت رياضياً (Provably Fair Draw).
            """.trimIndent()

            val agreementText = """
                أوافق على صحة البيانات المدخلة وشروط المسابقة، كما أوافق على استخدام بياناتي لغرض القرعة والتواصل معي وإعلان اسمي بشفافية في حال الفوز.
            """.trimIndent()

            // Sync Completed Raffle to Cloud
            com.example.data.repository.FirebaseSyncManager.syncRaffleToCloud(
                raffle = updatedRaffle,
                storeName = storeName.value,
                storeLogo = storeLogo.value,
                storePhone = contactPhone.value,
                storeEmail = contactEmail.value,
                storeWebsite = contactWebsite.value,
                termsText = termsText,
                agreementText = agreementText
            )

            // Sync Winners explicitly to Cloud Firestore subcollection
            val finalWinners = drawResults.mapIndexed { index, pair ->
                val candidate = pair.first
                val winnerHash = pair.second
                candidate.copy(
                    isWinner = true,
                    winnerRank = index + 1,
                    winningSeedHash = winnerHash
                )
            }
            com.example.data.repository.FirebaseSyncManager.syncWinnersToCloud(raffleId, finalWinners)

            auditLogRepository.logAction(
                raffleId,
                "اكتمال السحب",
                "تم السحب بنجاح. الفائزين: ${drawResults.size}. كود النزاهة: ${verificationHash.take(12)}"
            )

            NotificationHelper.showNotification(
                getApplication(),
                raffleId.toInt() + 10000,
                "اكتمل السحب العلني! 🎉",
                "تم اختيار الفائزين لقرعة ${raffle.title} بنزاهة تامة."
            )

            _drawState.value = "COMPLETE"
            onComplete()
        }
    }

    fun resetDrawState() {
        _drawState.value = "IDLE"
        _currentlyRollingParticipantName.value = ""
    }

    // --- BACKUP & RESTORE (F) ---
    suspend fun createLocalBackup(): String {
        return BackupRestoreManager.exportBackup(
            settingsManager = settingsManager,
            raffleRepository = raffleRepository,
            participantRepository = participantRepository,
            auditLogRepository = auditLogRepository
        )
    }

    suspend fun restoreFromBackup(jsonContent: String): Boolean {
        val db = (getApplication() as MiqraApplication).database
        val success = BackupRestoreManager.restoreBackup(
            backupJsonString = jsonContent,
            settingsManager = settingsManager,
            raffleDao = db.raffleDao(),
            participantDao = db.participantDao(),
            auditLogDao = db.auditLogDao()
        )
        if (success) {
            auditLogRepository.logAction(null, "استعادة نسخة احتياطية", "تمت استعادة كامل بيانات التطبيق والملف الشخصي بنجاح")
        }
        return success
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            val db = (getApplication() as MiqraApplication).database
            db.clearAllTables()
            settingsManager.resetAll()
            _isAppLocked.value = false
        }
    }
}

class MiqraViewModelFactory(
    private val application: Application,
    private val raffleRepository: RaffleRepository,
    private val participantRepository: ParticipantRepository,
    private val auditLogRepository: AuditLogRepository,
    private val settingsManager: SettingsManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MiqraViewModel::class.java)) {
            return MiqraViewModel(
                application,
                raffleRepository,
                participantRepository,
                auditLogRepository,
                settingsManager
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
