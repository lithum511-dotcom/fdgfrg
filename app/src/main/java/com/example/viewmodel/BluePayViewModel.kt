package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuditLog
import com.example.data.Announcement
import com.example.data.AppNotification
import com.example.data.BluePayAiRepository
import com.example.data.BluePayRepository
import com.example.data.MatchEvent
import com.example.data.Membership
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WatchHistoryEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "BluePayVM"

class BluePayViewModel(
    private val uid: String,
    private val repository: BluePayRepository,
    private val aiRepository: BluePayAiRepository = BluePayAiRepository()
) : ViewModel() {

    val isAdmin: Boolean = repository.isAdminUser()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(uid).asUiState("Failed to load profile")

    val membershipState: StateFlow<UiState<Membership?>> =
        repository.observeMembership(uid).asUiState("Failed to load membership")

    val matchesState: StateFlow<UiState<List<MatchEvent>>> =
        repository.observePublishedMatches(isAdmin).asUiState("Failed to load matches")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observePublishedAnnouncements(isAdmin).asUiState("Failed to load announcements")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observeUserPayments(uid).asUiState("Failed to load payments")

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryEntry>>> =
        repository.observeWatchHistory(uid).asUiState("Failed to load watch history")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(uid).asUiState("Failed to load notifications")

    val supportMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        repository.observeSupportMessages(uid).asUiState("Failed to load support chat")

    val userTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeUserTickets(uid).asUiState("Failed to load tickets")

    // Admin-only reactive streams (never subscribed unless isAdmin == true)
    val adminUsersState: StateFlow<UiState<List<UserProfile>>>? =
        if (isAdmin) repository.observeAllUsers().asUiState("Failed to load users") else null

    val adminPaymentsState: StateFlow<UiState<List<PaymentRecord>>>? =
        if (isAdmin) repository.observeAllPayments().asUiState("Failed to load all payments") else null

    val adminMembershipsState: StateFlow<UiState<List<Membership>>>? =
        if (isAdmin) repository.observeAllMemberships().asUiState("Failed to load memberships") else null

    val adminTicketsState: StateFlow<UiState<List<SupportTicket>>>? =
        if (isAdmin) repository.observeAllTickets().asUiState("Failed to load tickets") else null

    val adminAuditLogsState: StateFlow<UiState<List<AdminAuditLog>>>? =
        if (isAdmin) repository.observeAuditLogs().asUiState("Failed to load audit logs") else null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun isVipActive(): Boolean {
        val mem = (membershipState.value as? UiState.Success)?.data
        val profile = (profileState.value as? UiState.Success)?.data
        val now = System.currentTimeMillis()
        if (mem != null && mem.isCurrentlyActive(now)) return true
        return profile?.vipStatus == "ACTIVE" && (profile.vipExpiresAtMs > now)
    }

    fun hasPendingPayment(): Boolean {
        val payments = (paymentsState.value as? UiState.Success)?.data.orEmpty()
        return payments.any { it.status == "PENDING" || it.status == "PROCESSING" }
    }

    fun updateLanguage(lang: String) {
        viewModelScope.launch {
            repository.updateUserPreferences(language = lang)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update language" }
        }
    }

    fun updateNotificationPrefs(all: Boolean, matchAlerts: Boolean, vipAlerts: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(
                notificationsEnabled = all,
                matchAlertsEnabled = matchAlerts,
                vipAlertsEnabled = vipAlerts
            ).onSuccess {
                _toastMessage.value = "Notification preferences saved."
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not save preferences"
            }
        }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateUserPreferences(displayName = name.trim())
                .onSuccess { _toastMessage.value = "Profile name updated." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            repository.updateUserPreferences(deletionRequested = true)
                .onSuccess { _toastMessage.value = "Account deletion request submitted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Request failed." }
        }
    }

    fun submitPayment(
        method: PaymentMethod,
        referenceCode: String,
        receiptFileName: String? = null,
        receiptMimeType: String? = null,
        receiptBase64: String? = null,
        note: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.submitPaymentRequest(
                method = method,
                referenceCode = referenceCode,
                receiptFileName = receiptFileName,
                receiptMimeType = receiptMimeType,
                receiptBase64 = receiptBase64,
                note = note
            ).onSuccess {
                _toastMessage.value = "Submitted! Payment is awaiting verification."
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to submit payment."
            }
            _actionBusy.value = false
        }
    }

    fun cancelPayment(paymentId: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.cancelPendingPayment(paymentId)
                .onSuccess { _toastMessage.value = "Pending payment cancelled." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not cancel." }
            _actionBusy.value = false
        }
    }

    fun recordWatchProgress(match: MatchEvent, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveWatchHistory(match, positionMs, durationMs)
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun submitTicket(subject: String, message: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.createSupportTicket(subject, message)
                .onSuccess {
                    _toastMessage.value = "Support ticket created."
                    onDone()
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Failed to create ticket."
                }
            _actionBusy.value = false
        }
    }

    fun sendAiMessage(userText: String, language: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _aiLoading.value) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiError.value = null
            _aiStreamingText.value = ""

            val existingHistory = (supportMessagesState.value as? UiState.Success)?.data.orEmpty()
            repository.appendSupportMessage(sender = "USER", text = clean, language = language)

            val mem = (membershipState.value as? UiState.Success)?.data
            val payments = (paymentsState.value as? UiState.Success)?.data.orEmpty()
            val matches = (matchesState.value as? UiState.Success)?.data.orEmpty()
            val liveCount = matches.count { it.status == "LIVE" && it.published }
            val pendingPayments = payments.filter { it.status == "PENDING" }
            val liveContext = buildString {
                appendLine("VIP Status: ${if (isVipActive()) "ACTIVE" else mem?.status ?: "NONE"}")
                appendLine("Remaining Days: ${mem?.remainingDays() ?: 0}")
                appendLine("Total Payments Submitted: ${payments.size}")
                appendLine("Pending Payments: ${pendingPayments.joinToString { "${it.referenceCode} (${it.method}, LKR 50)" }.ifBlank { "None" }}")
                appendLine("Currently Live Authorized Matches: $liveCount")
                appendLine("App Language Preference: $language")
            }

            try {
                val reply = aiRepository.streamSupportReply(
                    userMessage = clean,
                    historyMessages = existingHistory,
                    liveContextSummary = liveContext,
                    onPartialText = { partial -> _aiStreamingText.value = partial }
                )
                if (reply.isNotBlank()) {
                    repository.appendSupportMessage(sender = "AI", text = reply, language = language)
                } else {
                    _aiError.value = "BLUE PAY AI returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI support timed out", e)
                _aiError.value = "Request timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI support failed", e)
                _aiError.value = e.localizedMessage ?: "Unable to reach BLUE PAY AI right now."
            } finally {
                _aiStreamingText.value = null
                _aiLoading.value = false
            }
        }
    }

    // --- Admin Actions ---

    fun adminApprovePayment(payment: PaymentRecord, note: String = "Verified") {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.approvePaymentAndActivateVip(payment, note)
                .onSuccess { _toastMessage.value = "Approved! 30-day VIP activated." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Approval failed." }
            _actionBusy.value = false
        }
    }

    fun adminRejectPayment(payment: PaymentRecord, reason: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.rejectPayment(payment, reason)
                .onSuccess { _toastMessage.value = "Payment rejected and user notified." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Rejection failed." }
            _actionBusy.value = false
        }
    }

    fun adminToggleUserStatus(user: UserProfile) {
        val next = if (user.accountStatus == "SUSPENDED") "ACTIVE" else "SUSPENDED"
        viewModelScope.launch {
            _actionBusy.value = true
            repository.setUserAccountStatus(user, next)
                .onSuccess { _toastMessage.value = "User set to $next." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Action failed." }
            _actionBusy.value = false
        }
    }

    fun adminSaveMatch(match: MatchEvent, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.saveMatchEvent(match)
                .onSuccess {
                    _toastMessage.value = "Match event saved."
                    onSuccess()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Save failed." }
            _actionBusy.value = false
        }
    }

    fun adminToggleMatchPublished(match: MatchEvent) {
        viewModelScope.launch {
            repository.toggleMatchPublished(match)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun adminDeleteMatch(matchId: String) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
                .onSuccess { _toastMessage.value = "Match removed." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun adminResolveTicket(ticket: SupportTicket, reply: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.resolveSupportTicket(ticket, reply)
                .onSuccess { _toastMessage.value = "Ticket resolved." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed." }
            _actionBusy.value = false
        }
    }

    fun adminSeedSampleCatalog() {
        viewModelScope.launch {
            _actionBusy.value = true
            repository.seedAuthorizedSampleCatalog()
                .onSuccess { _toastMessage.value = "Labeled sample catalog loaded." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to load catalog." }
            _actionBusy.value = false
        }
    }

    // Two-tier Flow error unwrapping preserving pure CancellationException
    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}
