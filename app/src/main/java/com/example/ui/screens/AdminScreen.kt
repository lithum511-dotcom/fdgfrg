package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminAuditLog
import com.example.data.MatchEvent
import com.example.data.Membership
import com.example.data.PaymentRecord
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.WarningAmber

private enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    PAYMENTS("Payments"),
    MATCHES("Matches"),
    USERS("Users"),
    TICKETS("Tickets"),
    AUDIT("Audit Logs")
}

@Composable
fun AdminScreen(
    usersState: UiState<List<UserProfile>>,
    paymentsState: UiState<List<PaymentRecord>>,
    membershipsState: UiState<List<Membership>>,
    matchesState: UiState<List<MatchEvent>>,
    ticketsState: UiState<List<SupportTicket>>,
    auditLogsState: UiState<List<AdminAuditLog>>,
    onApprovePayment: (PaymentRecord, String) -> Unit,
    onRejectPayment: (PaymentRecord, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onSaveMatch: (MatchEvent) -> Unit,
    onToggleMatchPublished: (MatchEvent) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onResolveTicket: (SupportTicket, String) -> Unit,
    onSeedSampleCatalog: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var activeSection by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var rejectingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var showCreateMatch by remember { mutableStateOf(false) }
    var resolvingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val memberships = (membershipsState as? UiState.Success)?.data.orEmpty()
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val audits = (auditLogsState as? UiState.Success)?.data.orEmpty()

    val now = System.currentTimeMillis()
    val activeVipCount = memberships.count { it.isCurrentlyActive(now) }
    val expiredVipCount = memberships.count { !it.isCurrentlyActive(now) }
    val pendingCount = payments.count { it.status == "PENDING" }
    val approvedPayments = payments.filter { it.status == "SUCCESS" }
    val rejectedCount = payments.count { it.status == "REJECTED" }
    val revenueLkr = approvedPayments.sumOf { it.amountLkr }
    val liveMatchesCount = matches.count { it.status == "LIVE" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PureWhite)
                }
                Column {
                    Text("Admin Control Center", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("Audited Operations", style = MaterialTheme.typography.labelSmall, color = VipGold)
                }
            }
            if (activeSection == AdminSection.MATCHES) {
                IconButton(onClick = { showCreateMatch = true }) {
                    Icon(Icons.Filled.Add, "Create match", tint = NeonBlue)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSection.entries) { sec ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = {
                        Text(
                            if (sec == AdminSection.PAYMENTS && pendingCount > 0) "${sec.label} ($pendingCount)"
                            else sec.label
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = PureWhite,
                        containerColor = DeepNavy,
                        labelColor = SecondaryGray
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSection) {
                AdminSection.OVERVIEW -> {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Revenue", "LKR $revenueLkr", SuccessEmerald, Modifier.weight(1f))
                            KpiCard("Active VIP", "$activeVipCount", VipGold, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Pending Receipts", "$pendingCount", WarningAmber, Modifier.weight(1f))
                            KpiCard("Total Users", "${users.size}", NeonBlue, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Live Matches", "$liveMatchesCount", LiveRed, Modifier.weight(1f))
                            KpiCard("Expired VIP", "$expiredVipCount", SecondaryGray, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Approved", "${approvedPayments.size}", SuccessEmerald, Modifier.weight(1f))
                            KpiCard("Rejected", "$rejectedCount", ErrorRose, Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onSeedSampleCatalog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Load Sample Authorized HLS Catalog", color = NeonBlue)
                        }
                    }
                }

                AdminSection.PAYMENTS -> {
                    items(payments, key = { it.id }) { pay ->
                        AdminPaymentCard(
                            payment = pay,
                            onApprove = { onApprovePayment(pay, "Verified by admin") },
                            onReject = { rejectingPayment = pay }
                        )
                    }
                }

                AdminSection.MATCHES -> {
                    item {
                        Button(
                            onClick = { showCreateMatch = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add New Match Event")
                        }
                    }
                    items(matches, key = { it.id }) { m ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(m.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("${m.sport} • ${m.status} • ${if (m.published) "Published" else "Hidden"}", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                }
                                Switch(
                                    checked = m.published,
                                    onCheckedChange = { onToggleMatchPublished(m) }
                                )
                                IconButton(onClick = { onDeleteMatch(m.id) }) {
                                    Icon(Icons.Filled.Delete, "Delete match", tint = ErrorRose)
                                }
                            }
                        }
                    }
                }

                AdminSection.USERS -> {
                    items(users, key = { it.userId }) { u ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text(u.email, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(u.vipStatus, if (u.vipStatus == "ACTIVE") SuccessEmerald else SecondaryGray)
                                        StatusPill(u.accountStatus, if (u.accountStatus == "SUSPENDED") ErrorRose else NeonBlue)
                                    }
                                }
                                TextButton(onClick = { onToggleUserStatus(u) }) {
                                    Text(
                                        if (u.accountStatus == "SUSPENDED") "Restore" else "Suspend",
                                        color = if (u.accountStatus == "SUSPENDED") SuccessEmerald else ErrorRose
                                    )
                                }
                            }
                        }
                    }
                }

                AdminSection.TICKETS -> {
                    items(tickets, key = { it.id }) { t ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t.subject, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    StatusPill(t.status, if (t.status == "RESOLVED") SuccessEmerald else WarningAmber)
                                }
                                Text(t.userEmail, style = MaterialTheme.typography.labelSmall, color = NeonBlue)
                                Text(t.message, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
                                if (t.status != "RESOLVED") {
                                    TextButton(onClick = { resolvingTicket = t }) {
                                        Text("Reply & Resolve", color = NeonBlue)
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSection.AUDIT -> {
                    items(audits, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(log.action, fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = VipGold)
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                                Text("By ${log.adminEmail}", style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingPayment?.let { pay ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingPayment = null },
            containerColor = ElevatedNavy,
            titleContentColor = PureWhite,
            title = { Text("Reject Receipt ${pay.referenceCode}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection Reason") },
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { onRejectPayment(pay, reason); rejectingPayment = null }) {
                    Text("Reject", color = ErrorRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingPayment = null }) { Text("Cancel", color = SecondaryGray) }
            }
        )
    }

    if (showCreateMatch) {
        CreateMatchDialog(
            onDismiss = { showCreateMatch = false },
            onSave = {
                onSaveMatch(it)
                showCreateMatch = false
            }
        )
    }

    resolvingTicket?.let { ticket ->
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resolvingTicket = null },
            containerColor = ElevatedNavy,
            titleContentColor = PureWhite,
            title = { Text("Resolve Ticket") },
            text = {
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("Admin Reply") },
                    minLines = 2,
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { onResolveTicket(ticket, reply); resolvingTicket = null }) {
                    Text("Resolve", color = SuccessEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { resolvingTicket = null }) { Text("Cancel", color = SecondaryGray) }
            }
        )
    }
}

@Composable
private fun KpiCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, borderColor = color.copy(alpha = 0.35f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        }
    }
}

@Composable
private fun AdminPaymentCard(
    payment: PaymentRecord,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val receiptBitmap = remember(payment.receiptBase64) {
        if (!payment.receiptBase64.isNullOrBlank() && payment.receiptMimeType?.startsWith("image") == true) {
            try {
                val bytes = Base64.decode(payment.receiptBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }
        } else null
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("LKR ${payment.amountLkr} • ${payment.method}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                StatusPill(
                    payment.status,
                    when (payment.status) {
                        "SUCCESS" -> SuccessEmerald
                        "PENDING" -> WarningAmber
                        else -> ErrorRose
                    }
                )
            }
            Text("${payment.userName} (${payment.userEmail})", style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
            Text("Ref: ${payment.referenceCode}", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = NeonBlue)
            if (receiptBitmap != null) {
                Image(
                    bitmap = receiptBitmap.asImageBitmap(),
                    contentDescription = "Uploaded receipt preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            if (payment.status == "PENDING") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Check, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Approve +30d")
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, null, tint = ErrorRose)
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", color = ErrorRose)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateMatchDialog(
    onDismiss: () -> Unit,
    onSave: (MatchEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var titleSi by remember { mutableStateOf("") }
    var teams by remember { mutableStateOf("") }
    var league by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var sport by remember { mutableStateOf("CRICKET") }
    var status by remember { mutableStateOf("LIVE") }
    var streamUrl by remember { mutableStateOf("") }
    var requiresVip by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedNavy,
        titleContentColor = PureWhite,
        title = { Text("Create Match Event") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Title (EN)") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(titleSi, { titleSi = it }, label = { Text("Title (SI)") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(teams, { teams = it }, label = { Text("Teams") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(league, { league = it }, label = { Text("League") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(venue, { venue = it }, label = { Text("Venue") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(sport, { sport = it.uppercase() }, label = { Text("Sport (CRICKET/FOOTBALL/BASKETBALL)") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(status, { status = it.uppercase() }, label = { Text("Status (LIVE/UPCOMING/COMPLETED)") }, colors = fieldColors(), singleLine = true)
                OutlinedTextField(streamUrl, { streamUrl = it }, label = { Text("Authorized HLS/DASH URL") }, colors = fieldColors(), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Requires VIP", color = PureWhite)
                    Switch(requiresVip, { requiresVip = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && teams.isNotBlank()) {
                        onSave(
                            MatchEvent(
                                title = title.trim(),
                                titleSi = titleSi.trim().ifBlank { title.trim() },
                                teams = teams.trim(),
                                league = league.trim(),
                                venue = venue.trim(),
                                sport = sport.takeIf { it in listOf("CRICKET", "FOOTBALL", "BASKETBALL", "TENNIS", "VOLLEYBALL", "OTHER") } ?: "OTHER",
                                status = status.takeIf { it in listOf("LIVE", "UPCOMING", "COMPLETED") } ?: "UPCOMING",
                                scheduledAtLabel = if (status == "LIVE") "LIVE NOW" else "Scheduled",
                                startEpochMs = System.currentTimeMillis(),
                                thumbnailKey = sport.lowercase(),
                                streamUrl = streamUrl.trim(),
                                streamType = "HLS",
                                featured = status == "LIVE",
                                published = true,
                                requiresVip = requiresVip,
                                sampleStream = false
                            )
                        )
                    }
                }
            ) { Text("Publish", color = NeonBlue) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SecondaryGray) }
        }
    )
}
