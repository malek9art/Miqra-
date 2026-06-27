package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.entities.ParticipantEntity
import com.example.data.local.entities.RaffleEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import android.net.Uri
import kotlin.coroutines.resume

object FirebaseSyncManager {
    private const val TAG = "FirebaseSyncManager"
    private var isInitialized = false
    private var isAuthInProgress = false

    private val _syncStatus = MutableStateFlow<String>("غير متصل بسحابة Firebase ⚠️")
    val syncStatus: StateFlow<String> = _syncStatus

    private val _isOrganizerLoggedIn = MutableStateFlow<Boolean>(false)
    val isOrganizerLoggedIn: StateFlow<Boolean> = _isOrganizerLoggedIn

    fun initialize(context: Context) {
        if (isInitialized) return
        try {
            val projectId = try { BuildConfig.FIREBASE_PROJECT_ID } catch (e: Throwable) { "" }
            val apiKey = try { BuildConfig.FIREBASE_API_KEY } catch (e: Throwable) { "" }
            val appId = try { BuildConfig.FIREBASE_APPLICATION_ID } catch (e: Throwable) { "" }
            val bucket = try { BuildConfig.FIREBASE_STORAGE_BUCKET } catch (e: Throwable) { "" }

            // Check if configurations are default placeholders or empty
            if (projectId.isEmpty() || projectId.contains("my-firebase") || 
                apiKey.isEmpty() || apiKey.contains("example_api_key")) {
                _syncStatus.value = "Firebase غير مهيأ (يرجى إدخال البيانات في لوحة الأسرار) ⚠️"
                Log.w(TAG, "Firebase configuration is empty or default. Sync features will run locally.")
                return
            }

            val options = FirebaseOptions.Builder()
                .setProjectId(projectId)
                .setApiKey(apiKey)
                .setApplicationId(appId)
                .setStorageBucket(bucket)
                .build()

            FirebaseApp.initializeApp(context, options)
            isInitialized = true
            
            val auth = FirebaseAuth.getInstance()
            val currentUser = auth.currentUser
            if (currentUser != null && !currentUser.isAnonymous) {
                _isOrganizerLoggedIn.value = true
                _syncStatus.value = "تم تسجيل دخول المنظم بنجاح ومزامنة السحابة 🟢"
            } else {
                _syncStatus.value = "تم الإعداد، جاري تسجيل الدخول آمن... 🔐"
                authenticateAnonymously()
            }
        } catch (e: Exception) {
            _syncStatus.value = "فشل تهيئة سحابة Firebase: ${e.localizedMessage} ❌"
            Log.e(TAG, "Error initializing Firebase", e)
        }
    }

    fun signInOrganizer(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (!isInitialized) {
            onResult(false, "لم يتم تهيئة Firebase بعد")
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    _isOrganizerLoggedIn.value = true
                    _syncStatus.value = "متصل كمنظم ومزامنة السحابة 🟢"
                    onResult(true, null)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Sign in failed", e)
                    onResult(false, e.localizedMessage)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Sign in error", e)
            onResult(false, e.localizedMessage)
        }
    }

    fun signUpOrganizer(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        if (!isInitialized) {
            onResult(false, "لم يتم تهيئة Firebase بعد")
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    _isOrganizerLoggedIn.value = true
                    _syncStatus.value = "تم إنشاء حساب منظم جديد بنجاح ومزامنة السحابة 🟢"
                    onResult(true, null)
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Sign up failed", e)
                    onResult(false, e.localizedMessage)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Sign up error", e)
            onResult(false, e.localizedMessage)
        }
    }

    fun signOutOrganizer() {
        if (!isInitialized) return
        try {
            val auth = FirebaseAuth.getInstance()
            auth.signOut()
            _isOrganizerLoggedIn.value = false
            _syncStatus.value = "تم تسجيل خروج المنظم ⚠️"
            authenticateAnonymously()
        } catch (e: Exception) {
            Log.e(TAG, "Sign out error", e)
        }
    }

    fun isConfigured(): Boolean {
        return isInitialized && FirebaseAuth.getInstance().currentUser != null
    }

    fun authenticateAnonymously() {
        if (!isInitialized) return
        if (isAuthInProgress) return
        isAuthInProgress = true
        try {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser != null) {
                _syncStatus.value = "متصل سحابياً وآمن بالكامل 🟢"
                isAuthInProgress = false
                return
            }
            auth.signInAnonymously()
                .addOnSuccessListener {
                    _syncStatus.value = "متصل سحابياً وآمن بالكامل 🟢"
                    Log.i(TAG, "Firebase Auth Succeeded anonymously.")
                    isAuthInProgress = false
                }
                .addOnFailureListener { e ->
                    _syncStatus.value = "فشل الاتصال بـ Firebase Auth ⚠️"
                    Log.e(TAG, "Firebase Auth Failed", e)
                    isAuthInProgress = false
                }
        } catch (e: Exception) {
            _syncStatus.value = "خطأ في تسجيل الدخول: ${e.localizedMessage} ⚠️"
            Log.e(TAG, "Firebase Auth Error", e)
            isAuthInProgress = false
        }
    }

    // Upload / Sync Raffle
    fun syncRaffleToCloud(
        raffle: RaffleEntity, 
        storeName: String, 
        storeLogo: String, 
        storePhone: String, 
        storeEmail: String, 
        storeWebsite: String, 
        termsText: String, 
        agreementText: String
    ) {
        if (!isConfigured()) return
        try {
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("contests").document(raffle.id.toString())

            // Create share link based on public URL
            val shareLink = "https://aistudio-miqradraw.github.io/join.html?contestId=${raffle.id}"

            val data = hashMapOf(
                "id" to raffle.id.toString(),
                "title" to raffle.title,
                "prizeName" to raffle.prizeName,
                "prizeImageUrl" to (raffle.prizeImagePath ?: ""),
                "drawDateTime" to raffle.drawDateTime,
                "timeZoneId" to raffle.timeZoneId,
                "winnersCount" to raffle.winnersCount,
                "maxParticipants" to (raffle.maxParticipants ?: -1),
                "description" to raffle.description,
                "excludePreviousWinners" to raffle.excludePreviousWinners,
                "preventDoubleWinning" to raffle.preventDoubleWinning,
                "restrictByPhone" to raffle.restrictByPhone,
                "restrictByEmail" to raffle.restrictByEmail,
                "status" to raffle.status,
                "seedHash" to raffle.seedHash,
                "verificationHash" to raffle.verificationHash,
                "auditTrailHash" to raffle.auditTrailHash,
                "completedAt" to (raffle.completedAt ?: 0L),
                "publicShareLink" to shareLink,
                "slug" to "raffle_${raffle.id}",
                "organizerName" to storeName,
                "organizerLogoUrl" to storeLogo,
                "organizerPhone" to storePhone,
                "organizerEmail" to storeEmail,
                "organizerWebsite" to storeWebsite,
                "termsAndConditions" to termsText,
                "participationAgreement" to agreementText,
                "updatedAt" to System.currentTimeMillis()
            )

            docRef.set(data)
                .addOnSuccessListener {
                    Log.d(TAG, "Raffle synced to Firestore successfully.")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Raffle sync failed", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Raffle sync error", e)
        }
    }

    // Listen to registered participants from Web Landing Page in real-time
    fun listenToParticipants(raffleId: Long, onNewParticipant: (ParticipantEntity) -> Unit) {
        if (!isConfigured()) return
        try {
            val db = FirebaseFirestore.getInstance()
            db.collection("contests")
                .document(raffleId.toString())
                .collection("participants")
                .addSnapshotListener { snapshots, e ->
                    if (e != null) {
                        Log.e(TAG, "Listen failed", e)
                        return@addSnapshotListener
                    }

                    if (snapshots != null) {
                        for (docChange in snapshots.documentChanges) {
                            if (docChange.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                                val doc = docChange.document
                                val pId = doc.getString("id")?.toLongOrNull() ?: doc.id.toLongOrNull() ?: System.currentTimeMillis()
                                val name = doc.getString("name") ?: ""
                                val phone = doc.getString("phone") ?: ""
                                val email = doc.getString("email") ?: ""
                                val source = doc.getString("source") ?: "صفحة الهبوط"
                                val addedAt = doc.getLong("addedAt") ?: System.currentTimeMillis()
                                val isDisqualified = doc.getBoolean("isDisqualified") ?: false
                                val isWinner = doc.getBoolean("isWinner") ?: false
                                val winnerRank = doc.getLong("winnerRank")?.toInt()
                                val winningSeedHash = doc.getString("winningSeedHash")

                                val participant = ParticipantEntity(
                                    id = pId,
                                    raffleId = raffleId,
                                    name = name,
                                    phone = phone,
                                    email = email,
                                    source = source,
                                    addedAt = addedAt,
                                    isDisqualified = isDisqualified,
                                    isWinner = isWinner,
                                    winnerRank = winnerRank,
                                    winningSeedHash = winningSeedHash
                                )
                                onNewParticipant(participant)
                            }
                        }
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up listener", e)
        }
    }

    // Sync Local Participants back to Cloud (so manual additions appear in cloud, if needed)
    fun syncParticipantToCloud(participant: ParticipantEntity) {
        if (!isConfigured()) return
        try {
            val db = FirebaseFirestore.getInstance()
            val docRef = db.collection("contests")
                .document(participant.raffleId.toString())
                .collection("participants")
                .document(participant.id.toString())

            val data = hashMapOf(
                "id" to participant.id.toString(),
                "raffleId" to participant.raffleId.toString(),
                "name" to participant.name,
                "phone" to participant.phone,
                "email" to participant.email,
                "source" to participant.source,
                "addedAt" to participant.addedAt,
                "isDisqualified" to participant.isDisqualified,
                "isWinner" to participant.isWinner,
                "winnerRank" to (participant.winnerRank ?: -1),
                "winningSeedHash" to (participant.winningSeedHash ?: "")
            )

            docRef.set(data)
                .addOnSuccessListener {
                    Log.d(TAG, "Participant synced to Firestore successfully.")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Participant sync failed", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Participant sync error", e)
        }
    }

    // Sync Winners list specifically
    fun syncWinnersToCloud(raffleId: Long, winners: List<ParticipantEntity>) {
        if (!isConfigured()) return
        winners.forEach { winner ->
            syncParticipantToCloud(winner)
        }
    }

    // Delete Raffle from Firestore
    fun deleteRaffleFromCloud(raffleId: Long) {
        if (!isConfigured()) return
        try {
            val db = FirebaseFirestore.getInstance()
            db.collection("contests").document(raffleId.toString())
                .delete()
                .addOnSuccessListener {
                    Log.d(TAG, "Raffle deleted from cloud: $raffleId")
                }
        } catch (e: Exception) {
            Log.e(TAG, "Raffle deletion from cloud failed", e)
        }
    }

    // Upload an image file to Firebase Storage
    fun uploadImage(localPath: String, fileName: String, onUrlReady: (String) -> Unit) {
        if (!isConfigured()) return
        try {
            val file = File(localPath)
            if (!file.exists()) {
                Log.e(TAG, "Local file does not exist: $localPath")
                return
            }

            val storageRef = FirebaseStorage.getInstance().reference
            val imageRef = storageRef.child("images/$fileName")

            val fileUri = Uri.fromFile(file)
            imageRef.putFile(fileUri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        onUrlReady(uri.toString())
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Image upload failed", e)
                }
        } catch (e: Exception) {
            Log.e(TAG, "Image upload error", e)
        }
    }

    // Suspend-friendly version of uploadImage
    suspend fun uploadImageAsync(localPath: String, remotePath: String): String? = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        if (!isConfigured()) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }
        try {
            val file = File(localPath)
            if (!file.exists()) {
                Log.e(TAG, "Local file does not exist: $localPath")
                continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            val storageRef = FirebaseStorage.getInstance().reference
            val imageRef = storageRef.child(remotePath)

            val fileUri = Uri.fromFile(file)
            imageRef.putFile(fileUri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        if (continuation.isActive) {
                            continuation.resume(uri.toString())
                        }
                    }.addOnFailureListener { e ->
                        Log.e(TAG, "Failed to get download URL", e)
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Image upload failed", e)
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "Image upload error", e)
            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }
}
