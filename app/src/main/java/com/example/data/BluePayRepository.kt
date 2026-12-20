package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BluePayRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("User must sign in with Google first.")

    private fun requireUserId(): String = requireUser().uid

    fun isAdminUser(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && u.isEmailVerified
    }

    suspend fun ensureUserProfile(preferredLanguage: String = "en"): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val user = requireUser()
            val ref = db.collection("users").document(user.uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Blue Pay Member")
                    .take(100)
                    .ifBlank { "Blue Pay Member" }
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to displayName,
                    "email" to (user.email ?: "").take(160),
                    "photoUrl" to user.photoUrl?.toString()?.take(600),
                    "emailVerified" to user.isEmailVerified,
                    "language" to if (preferredLanguage == "si") "si" else "en",
                    "role" to "USER",
                    "accountStatus" to "ACTIVE",
                    "vipStatus" to "NONE",
                    "vipExpiresAtMs" to 0L,
                    "notificationsEnabled" to true,
                    "matchAlertsEnabled" to true,
                    "vipAlertsEnabled" to true,
                    "deletionRequested" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observeMembership(uid: String): Flow<Membership?> = flow {
        if (uid.isBlank()) return@flow
        val path = "memberships/$uid"
        emitAll(
            db.collection("memberships").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(Membership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, uid); throw error }
        )
    }

    fun observePublishedMatches(isAdmin: Boolean): Flow<List<MatchEvent>> = flow {
        val uid = requireUserId()
        val path = "matches"
        val query = if (isAdmin) {
            db.collection("matches")
        } else {
            db.collection("matches").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(MatchEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<MatchEvent> { statusRank(it.status) }.thenBy { it.startEpochMs })
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observePublishedAnnouncements(isAdmin: Boolean): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        val query = if (isAdmin) {
            db.collection("announcements")
        } else {
            db.collection("announcements").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeUserPayments(uid: String): Flow<List<PaymentRecord>> = flow {
        if (uid.isBlank()) return@flow
        val path = "payments"
        emitAll(
            db.collection("payments")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeWatchHistory(uid: String): Flow<List<WatchHistoryEntry>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/watchHistory"
        emitAll(
            db.collection("users").document(uid).collection("watchHistory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeSupportMessages(uid: String): Flow<List<SupportMessage>> = flow {
        if (uid.isBlank()) return@flow
        val path = "users/$uid/supportChats"
        emitAll(
            db.collection("users").document(uid).collection("supportChats")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    fun observeUserTickets(uid: String): Flow<List<SupportTicket>> = flow {
        if (uid.isBlank()) return@flow
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, uid); throw error }
        )
    }

    // --- Admin Streams ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "users", uid); throw error }
        )
    }

    fun observeAllPayments(): Flow<List<PaymentRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("payments").snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "payments", uid); throw error }
        )
    }

    fun observeAllMemberships(): Flow<List<Membership>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("memberships").snapshots()
                .map { snap ->
                    snap.toObjects(Membership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "memberships", uid); throw error }
        )
    }

    fun observeAllTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("supportTickets").snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "supportTickets", uid); throw error }
        )
    }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminAuditLogs").snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, "adminAuditLogs", uid); throw error }
        )
    }

    // --- User Mutations ---

    suspend fun updateUserPreferences(
        language: String? = null,
        notificationsEnabled: Boolean? = null,
        matchAlertsEnabled: Boolean? = null,
        vipAlertsEnabled: Boolean? = null,
        displayName: String? = null,
        deletionRequested: Boolean? = null
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            language?.let { updates["language"] = if (it == "si") "si" else "en" }
            notificationsEnabled?.let { updates["notificationsEnabled"] = it }
            matchAlertsEnabled?.let { updates["matchAlertsEnabled"] = it }
            vipAlertsEnabled?.let { updates["vipAlertsEnabled"] = it }
            displayName?.takeIf { it.isNotBlank() }?.let { updates["displayName"] = it.take(100) }
            deletionRequested?.let { updates["deletionRequested"] = it }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitPaymentRequest(
        method: PaymentMethod,
        referenceCode: String,
        receiptFileName: String? = null,
        receiptMimeType: String? = null,
        receiptBase64: String? = null,
        note: String? = null
    ): Result<String> {
        var docPath = "payments"
        return try {
            val user = requireUser()
            val cleanRef = referenceCode.trim().take(80)
            require(cleanRef.length >= 4) { "Reference code must be at least 4 characters." }
            val safeBase64 = receiptBase64?.take(690_000)

            val payRef = db.collection("payments").document()
            docPath = payRef.path
            val payload = mapOf(
                "userId" to user.uid,
                "userName" to (user.displayName ?: "Member").take(100),
                "userEmail" to (user.email ?: "").take(160),
                "planId" to BLUE_PAY_PLAN_ID,
                "amountLkr" to BLUE_PAY_PRICE_LKR,
                "currency" to "LKR",
                "method" to method.name,
                "referenceCode" to cleanRef,
                "status" to "PENDING",
                "receiptFileName" to receiptFileName?.take(160),
                "receiptMimeType" to receiptMimeType?.take(80),
                "receiptBase64" to safeBase64,
                "note" to note?.trim()?.take(400)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val notifRef = db.collection("users").document(user.uid).collection("notifications").document()
            val notifPayload = mapOf(
                "userId" to user.uid,
                "title" to "Payment Submitted • LKR 50",
                "body" to "Ref $cleanRef via ${method.labelEn} is awaiting admin verification.",
                "type" to "PAYMENT_PENDING",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(payRef, payload)
            batch.set(notifRef, notifPayload)
            batch.commit().await()
            Result.success(payRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingPayment(paymentId: String): Result<Unit> {
        var docPath = "payments/$paymentId"
        return try {
            requireUserId()
            val ref = db.collection("payments").document(paymentId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWatchHistory(match: MatchEvent, positionMs: Long, durationMs: Long): Result<Unit> {
        var docPath = "users/unauthenticated/watchHistory/${match.id}"
        return try {
            val uid = requireUserId()
            val safeId = match.id.ifBlank { return Result.success(Unit) }
            val ref = db.collection("users").document(uid).collection("watchHistory").document(safeId)
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "matchId" to safeId,
                "matchTitle" to match.title.take(160),
                "sport" to match.sport.take(40),
                "thumbnailKey" to match.thumbnailKey.take(500),
                "positionMs" to positionMs.coerceAtLeast(0L),
                "durationMs" to durationMs.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/unauthenticated/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notificationId)
            docPath = ref.path
            ref.update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendSupportMessage(sender: String, text: String, language: String): Result<Unit> {
        var docPath = "users/unauthenticated/supportChats"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("supportChats").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "sender" to if (sender == "AI") "AI" else "USER",
                "text" to text.trim().take(4000),
                "language" to if (language == "si") "si" else "en",
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(subject: String, message: String): Result<Unit> {
        var docPath = "supportTickets"
        return try {
            val user = requireUser()
            val ref = db.collection("supportTickets").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to user.uid,
                "userEmail" to (user.email ?: "").take(160),
                "subject" to subject.trim().take(120),
                "message" to message.trim().take(1500),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Mutations (All Audited) ---

    suspend fun approvePaymentAndActivateVip(
        payment: PaymentRecord,
        adminNote: String = "Verified and approved"
    ): Result<Unit> {
        var docPath = "payments/${payment.id}"
        return try {
            val admin = requireUser()
            val nowMs = System.currentTimeMillis()
            val payRef = db.collection("payments").document(payment.id)
            val memRef = db.collection("memberships").document(payment.userId)
            val userRef = db.collection("users").document(payment.userId)
            val notifRef = userRef.collection("notifications").document()
            val auditRef = db.collection("adminAuditLogs").document()

            val existingMemSnap = memRef.get().await()
            val existingExpiresMs = existingMemSnap.getLong("expiresAtMs") ?: 0L
            // Early renewal extends from existing expiration if membership is still active
            val baseStartMs = if (existingExpiresMs > nowMs) existingExpiresMs else nowMs
            val newExpiresMs = baseStartMs + BLUE_PAY_DURATION_MS

            val batch = db.batch()
            batch.update(
                payRef,
                mapOf(
                    "status" to "SUCCESS",
                    "adminNote" to adminNote.take(400),
                    "reviewedBy" to (admin.email ?: admin.uid).take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingMemSnap.exists()) {
                batch.update(
                    memRef,
                    mapOf(
                        "planId" to BLUE_PAY_PLAN_ID,
                        "planName" to BLUE_PAY_PLAN_NAME,
                        "amountLkr" to BLUE_PAY_PRICE_LKR,
                        "currency" to "LKR",
                        "startAtMs" to nowMs,
                        "expiresAtMs" to newExpiresMs,
                        "lastPaymentId" to payment.id,
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    memRef,
                    mapOf(
                        "userId" to payment.userId,
                        "planId" to BLUE_PAY_PLAN_ID,
                        "planName" to BLUE_PAY_PLAN_NAME,
                        "amountLkr" to BLUE_PAY_PRICE_LKR,
                        "currency" to "LKR",
                        "startAtMs" to nowMs,
                        "expiresAtMs" to newExpiresMs,
                        "lastPaymentId" to payment.id,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "vipStatus" to "ACTIVE",
                    "vipExpiresAtMs" to newExpiresMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to payment.userId,
                    "title" to "BLUE PAY VIP Activated!",
                    "body" to "Your LKR 50 payment (${payment.referenceCode}) is verified. Enjoy 30 days of unlimited sports.",
                    "type" to "VIP_ACTIVE",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                auditMap(
                    admin = admin,
                    action = "APPROVE_PAYMENT_VIP",
                    targetCollection = "payments",
                    targetId = payment.id,
                    details = "Approved LKR 50 ref ${payment.referenceCode} for ${payment.userEmail}; VIP +30d"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectPayment(payment: PaymentRecord, reason: String): Result<Unit> {
        var docPath = "payments/${payment.id}"
        return try {
            val admin = requireUser()
            val cleanReason = reason.trim().ifBlank { "Receipt could not be verified." }.take(400)
            val payRef = db.collection("payments").document(payment.id)
            val notifRef = db.collection("users").document(payment.userId).collection("notifications").document()
            val auditRef = db.collection("adminAuditLogs").document()

            val batch = db.batch()
            batch.update(
                payRef,
                mapOf(
                    "status" to "REJECTED",
                    "adminNote" to cleanReason,
                    "reviewedBy" to (admin.email ?: admin.uid).take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to payment.userId,
                    "title" to "Payment Verification Failed",
                    "body" to "Ref ${payment.referenceCode}: $cleanReason",
                    "type" to "PAYMENT_REJECTED",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                auditMap(
                    admin = admin,
                    action = "REJECT_PAYMENT",
                    targetCollection = "payments",
                    targetId = payment.id,
                    details = "Rejected ref ${payment.referenceCode}: $cleanReason"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setUserAccountStatus(targetUser: UserProfile, status: String): Result<Unit> {
        var docPath = "users/${targetUser.userId}"
        return try {
            val admin = requireUser()
            val safeStatus = if (status == "SUSPENDED") "SUSPENDED" else "ACTIVE"
            val userRef = db.collection("users").document(targetUser.userId)
            val auditRef = db.collection("adminAuditLogs").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "accountStatus" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                auditMap(
                    admin = admin,
                    action = if (safeStatus == "SUSPENDED") "SUSPEND_USER" else "RESTORE_USER",
                    targetCollection = "users",
                    targetId = targetUser.userId,
                    details = "Set account status to $safeStatus for ${targetUser.email}"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMatchEvent(match: MatchEvent): Result<Unit> {
        val docId = match.id.ifBlank { "match_${UUID.randomUUID().toString().take(12)}" }
        val docPath = "matches/$docId"
        return try {
            val admin = requireUser()
            val ref = db.collection("matches").document(docId)
            val auditRef = db.collection("adminAuditLogs").document()
            val existing = ref.get().await()
            val batch = db.batch()
            if (existing.exists()) {
                batch.update(
                    ref,
                    mapOf(
                        "title" to match.title.trim().take(140),
                        "titleSi" to match.titleSi.trim().ifBlank { match.title }.take(180),
                        "sport" to match.sport,
                        "teams" to match.teams.trim().take(140),
                        "league" to match.league.trim().take(100),
                        "venue" to match.venue.trim().take(120),
                        "status" to match.status,
                        "scheduledAtLabel" to match.scheduledAtLabel.trim().take(80),
                        "startEpochMs" to match.startEpochMs.coerceAtLeast(0L),
                        "thumbnailKey" to match.thumbnailKey.trim().take(500),
                        "streamUrl" to match.streamUrl.trim().take(800),
                        "streamType" to match.streamType,
                        "featured" to match.featured,
                        "published" to match.published,
                        "requiresVip" to match.requiresVip,
                        "sampleStream" to match.sampleStream,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    ref,
                    mapOf(
                        "title" to match.title.trim().take(140),
                        "titleSi" to match.titleSi.trim().ifBlank { match.title }.take(180),
                        "sport" to match.sport,
                        "teams" to match.teams.trim().take(140),
                        "league" to match.league.trim().take(100),
                        "venue" to match.venue.trim().take(120),
                        "status" to match.status,
                        "scheduledAtLabel" to match.scheduledAtLabel.trim().take(80),
                        "startEpochMs" to match.startEpochMs.coerceAtLeast(0L),
                        "thumbnailKey" to match.thumbnailKey.trim().take(500),
                        "streamUrl" to match.streamUrl.trim().take(800),
                        "streamType" to match.streamType,
                        "featured" to match.featured,
                        "published" to match.published,
                        "requiresVip" to match.requiresVip,
                        "sampleStream" to match.sampleStream,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                auditRef,
                auditMap(
                    admin = admin,
                    action = if (existing.exists()) "UPDATE_MATCH" else "CREATE_MATCH",
                    targetCollection = "matches",
                    targetId = docId,
                    details = "Saved match '${match.title}' (${match.status})"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMatchPublished(match: MatchEvent): Result<Unit> =
        saveMatchEvent(match.copy(published = !match.published))

    suspend fun deleteMatch(matchId: String): Result<Unit> {
        val docPath = "matches/$matchId"
        return try {
            val admin = requireUser()
            val batch = db.batch()
            batch.delete(db.collection("matches").document(matchId))
            batch.set(
                db.collection("adminAuditLogs").document(),
                auditMap(admin, "DELETE_MATCH", "matches", matchId, "Deleted match $matchId")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveSupportTicket(ticket: SupportTicket, reply: String): Result<Unit> {
        val docPath = "supportTickets/${ticket.id}"
        return try {
            val admin = requireUser()
            val batch = db.batch()
            batch.update(
                db.collection("supportTickets").document(ticket.id),
                mapOf(
                    "status" to "RESOLVED",
                    "adminReply" to reply.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminAuditLogs").document(),
                auditMap(admin, "RESOLVE_TICKET", "supportTickets", ticket.id, "Resolved ticket: ${ticket.subject}")
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Admin-only action that seeds clearly labeled development sample events
     * using public authorized HLS test streams (Mux/Akamai) so playback can be verified.
     */
    suspend fun seedAuthorizedSampleCatalog(): Result<Unit> {
        return try {
            val admin = requireUser()
            val now = System.currentTimeMillis()
            val samples = listOf(
                Triple(
                    "sample_cricket_live",
                    MatchEvent(
                        title = "Demo Cricket Broadcast • Test Feed",
                        titleSi = "නිදර්ශන ක්‍රිකට් විකාශය • පරීක්ෂණ ප්‍රවාහය",
                        sport = "CRICKET",
                        teams = "Blue XI vs Navy XI (Sample)",
                        league = "Blue Pay Demo Cup",
                        venue = "Colombo Arena (Test)",
                        status = "LIVE",
                        scheduledAtLabel = "LIVE NOW • SAMPLE",
                        startEpochMs = now - 1_800_000L,
                        thumbnailKey = "cricket",
                        streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                        streamType = "SAMPLE_HLS",
                        featured = true,
                        published = true,
                        requiresVip = false,
                        sampleStream = true
                    ),
                    "Sample HLS live preview"
                ),
                Triple(
                    "sample_football_live",
                    MatchEvent(
                        title = "Demo Football Match • VIP Test Feed",
                        titleSi = "නිදර්ශන පාපන්දු තරඟය • VIP පරීක්ෂණ",
                        sport = "FOOTBALL",
                        teams = "Metro FC vs Harbor SC (Sample)",
                        league = "Champions Demo Series",
                        venue = "National Stadium (Test)",
                        status = "LIVE",
                        scheduledAtLabel = "LIVE • VIP ONLY",
                        startEpochMs = now - 900_000L,
                        thumbnailKey = "football",
                        streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                        streamType = "SAMPLE_HLS",
                        featured = false,
                        published = true,
                        requiresVip = true,
                        sampleStream = true
                    ),
                    "Sample HLS VIP stream"
                ),
                Triple(
                    "sample_basketball_upcoming",
                    MatchEvent(
                        title = "Demo Basketball Finals • Upcoming",
                        titleSi = "නිදර්ශන බාස්කට්බෝල් අවසන් තරඟය",
                        sport = "BASKETBALL",
                        teams = "Islanders vs Royals (Sample)",
                        league = "Blue Pay Hoops Demo",
                        venue = "Sugathadasa Indoor (Test)",
                        status = "UPCOMING",
                        scheduledAtLabel = "Tomorrow • 19:30 IST",
                        startEpochMs = now + 86_400_000L,
                        thumbnailKey = "basketball",
                        streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                        streamType = "SAMPLE_HLS",
                        featured = false,
                        published = true,
                        requiresVip = true,
                        sampleStream = true
                    ),
                    "Sample upcoming basketball"
                )
            )

            val batch = db.batch()
            samples.forEach { (id, m, _) ->
                batch.set(
                    db.collection("matches").document(id),
                    mapOf(
                        "title" to m.title,
                        "titleSi" to m.titleSi,
                        "sport" to m.sport,
                        "teams" to m.teams,
                        "league" to m.league,
                        "venue" to m.venue,
                        "status" to m.status,
                        "scheduledAtLabel" to m.scheduledAtLabel,
                        "startEpochMs" to m.startEpochMs,
                        "thumbnailKey" to m.thumbnailKey,
                        "streamUrl" to m.streamUrl,
                        "streamType" to m.streamType,
                        "featured" to m.featured,
                        "published" to m.published,
                        "requiresVip" to m.requiresVip,
                        "sampleStream" to m.sampleStream,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("announcements").document("ann_vip_launch"),
                mapOf(
                    "title" to "One Membership. 30 Days. Unlimited Sports.",
                    "titleSi" to "එක් සාමාජිකත්වයක්. දින 30ක්. අසීමිත ක්‍රීඩා.",
                    "body" to "Unlock all authorized live streams for LKR 50.00 / 30 days via Card, eZ Cash, or Receipt Upload.",
                    "bodySi" to "රු. 50.00 කට දින 30කට සියලුම අවසරලත් සජීවී විකාශන නරඹන්න. කාඩ්, eZ Cash හෝ රිසිට්පතක් මගින් ගෙවන්න.",
                    "category" to "VIP",
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminAuditLogs").document(),
                auditMap(
                    admin,
                    "SEED_SAMPLE_CATALOG",
                    "matches",
                    "batch_sample",
                    "Seeded 3 labeled sample HLS test streams and 1 announcement"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matches/sample")
            Result.failure(e)
        }
    }

    private fun auditMap(
        admin: FirebaseUser,
        action: String,
        targetCollection: String,
        targetId: String,
        details: String
    ): Map<String, Any> = mapOf(
        "adminUid" to admin.uid,
        "adminEmail" to (admin.email ?: "").take(160),
        "action" to action.take(80),
        "targetCollection" to targetCollection.take(80),
        "targetId" to targetId.take(128),
        "details" to details.take(600),
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun statusRank(status: String): Int = when (status) {
        "LIVE" -> 0
        "UPCOMING" -> 1
        else -> 2
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
