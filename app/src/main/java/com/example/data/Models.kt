package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BLUE_PAY_PLAN_ID = "BLUE_PAY_VIP_30D"
const val BLUE_PAY_PLAN_NAME = "BLUE PAY VIP"
const val BLUE_PAY_PRICE_LKR = 50L
const val BLUE_PAY_DURATION_DAYS = 30L
const val BLUE_PAY_DURATION_MS = BLUE_PAY_DURATION_DAYS * 24L * 60L * 60L * 1000L
const val ADMIN_BOOTSTRAP_EMAIL = "lithum5020@gmail.com"

enum class SportCategory(val labelEn: String, val labelSi: String) {
    CRICKET("Cricket", "ක්‍රිකට්"),
    FOOTBALL("Football", "පාපන්දු"),
    BASKETBALL("Basketball", "බාස්කට්බෝල්"),
    TENNIS("Tennis", "ටෙනිස්"),
    VOLLEYBALL("Volleyball", "වොලිබෝල්"),
    OTHER("Other", "වෙනත්");

    companion object {
        fun safeParse(raw: String?): SportCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class MatchStatus {
    LIVE, UPCOMING, COMPLETED;

    companion object {
        fun safeParse(raw: String?): MatchStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class PaymentMethod(val labelEn: String, val labelSi: String) {
    CARD("Card Payment", "කාඩ් ගෙවීම"),
    EZ_CASH("eZ Cash", "eZ Cash"),
    RECEIPT_UPLOAD("Receipt Upload", "රිසිට්පත උඩුගත කිරීම");

    companion object {
        fun safeParse(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECEIPT_UPLOAD
    }
}

enum class PaymentStatus {
    PENDING, PROCESSING, SUCCESS, FAILED, CANCELLED, REJECTED, REFUNDED;

    companion object {
        fun safeParse(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class VipStatus {
    NONE, ACTIVE, EXPIRED, PENDING, SUSPENDED, CANCELLED;

    companion object {
        fun safeParse(raw: String?): VipStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val emailVerified: Boolean = false,
    val language: String = "en",
    val role: String = "USER",
    val accountStatus: String = "ACTIVE",
    val vipStatus: String = "NONE",
    val vipExpiresAtMs: Long = 0L,
    val notificationsEnabled: Boolean = true,
    val matchAlertsEnabled: Boolean = true,
    val vipAlertsEnabled: Boolean = true,
    val deletionRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleSi: String = "",
    val sport: String = "CRICKET",
    val teams: String = "",
    val league: String = "",
    val venue: String = "",
    val status: String = "UPCOMING",
    val scheduledAtLabel: String = "",
    val startEpochMs: Long = 0L,
    val thumbnailKey: String = "cricket",
    val streamUrl: String = "",
    val streamType: String = "SAMPLE_HLS",
    val featured: Boolean = false,
    val published: Boolean = true,
    val requiresVip: Boolean = true,
    val sampleStream: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val planId: String = BLUE_PAY_PLAN_ID,
    val amountLkr: Long = BLUE_PAY_PRICE_LKR,
    val currency: String = "LKR",
    val method: String = "RECEIPT_UPLOAD",
    val referenceCode: String = "",
    val status: String = "PENDING",
    val receiptFileName: String? = null,
    val receiptMimeType: String? = null,
    val receiptBase64: String? = null,
    val note: String? = null,
    val adminNote: String? = null,
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Membership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = BLUE_PAY_PLAN_ID,
    val planName: String = BLUE_PAY_PLAN_NAME,
    val amountLkr: Long = BLUE_PAY_PRICE_LKR,
    val currency: String = "LKR",
    val startAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val lastPaymentId: String = "",
    val status: String = "EXPIRED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        status == "ACTIVE" && expiresAtMs > nowMs

    fun remainingDays(nowMs: Long = System.currentTimeMillis()): Long {
        if (expiresAtMs <= nowMs) return 0L
        return ((expiresAtMs - nowMs) / (24L * 60L * 60L * 1000L)) + 1L
    }
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleSi: String = "",
    val body: String = "",
    val bodySi: String = "",
    val category: String = "SERVICE",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val matchId: String = "",
    val matchTitle: String = "",
    val sport: String = "CRICKET",
    val thumbnailKey: String = "cricket",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SERVICE",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
