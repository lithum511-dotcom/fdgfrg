package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BLUE_PAY_PRICE_LKR
import com.example.data.Membership
import com.example.data.PaymentMethod
import com.example.data.PaymentRecord
import com.example.data.UiState
import com.example.ui.components.AppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.WarningAmber
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun VipAndPaymentScreen(
    strings: AppStrings,
    membershipState: UiState<Membership?>,
    paymentsState: UiState<List<PaymentRecord>>,
    isVipActive: Boolean,
    isBusy: Boolean,
    onSubmitPayment: (
        method: PaymentMethod,
        referenceCode: String,
        receiptFileName: String?,
        receiptMimeType: String?,
        receiptBase64: String?,
        note: String?
    ) -> Unit,
    onCancelPayment: (String) -> Unit
) {
    val context = LocalContext.current
    val membership = (membershipState as? UiState.Success)?.data
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

    var selectedMethod by remember { mutableStateOf(PaymentMethod.RECEIPT_UPLOAD) }
    var refInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var receiptName by remember { mutableStateOf<String?>(null) }
    var receiptMime by remember { mutableStateOf<String?>(null) }
    var receiptBase64 by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker for image receipts
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = encodeReceiptImage(context, uri)
            if (encoded != null) {
                receiptBase64 = encoded
                receiptMime = "image/jpeg"
                receiptName = "receipt_${System.currentTimeMillis()}.jpg"
                localError = null
            } else {
                localError = "Could not process selected image. Try a smaller JPG/PNG."
            }
        }
    }

    // Document picker for PDF receipts
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } catch (_: Exception) {
                null
            }
            if (bytes != null && bytes.size <= 480_000) {
                receiptBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                receiptMime = context.contentResolver.getType(uri) ?: "application/pdf"
                receiptName = "receipt_${System.currentTimeMillis()}.pdf"
                localError = null
            } else {
                localError = "PDF must be under 480 KB for secure submission."
            }
        }
    }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero VIP Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = if (isVipActive) SuccessEmerald.copy(alpha = 0.6f) else VipGold.copy(alpha = 0.55f),
                backgroundBrush = Brush.linearGradient(
                    listOf(RoyalBlue.copy(alpha = 0.72f), DeepNavy, CardNavy)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, null, tint = VipGold, modifier = Modifier.size(26.dp))
                            Text(
                                text = "BLUE PAY VIP",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = PureWhite
                            )
                        }
                        StatusPill(
                            text = if (isVipActive) "ACTIVE" else "30 DAYS",
                            color = if (isVipActive) SuccessEmerald else VipGold
                        )
                    }

                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "LKR $BLUE_PAY_PRICE_LKR.00",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 34.sp,
                            color = PureWhite
                        )
                        Text(
                            text = "/ 30 DAYS",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonBlue,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Text(
                        text = strings.brandSlogan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray
                    )

                    if (isVipActive && membership != null && membership.expiresAtMs > 0L) {
                        Surface(
                            color = SuccessEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Expires ${dateFmt.format(Date(membership.expiresAtMs))} (${membership.remainingDays()} ${strings.daysRemaining}). Renewing early extends from your current expiry date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Comparison Table
        item {
            SectionHeader(title = "FREE vs BLUE PAY VIP")
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompareRow("Browse match schedules", free = true, vip = true)
                    HorizontalDivider(color = SoftDivider)
                    CompareRow("Event info & announcements", free = true, vip = true)
                    HorizontalDivider(color = SoftDivider)
                    CompareRow("All authorized live sports", free = false, vip = true)
                    HorizontalDivider(color = SoftDivider)
                    CompareRow("No extra fee per match", free = false, vip = true)
                    HorizontalDivider(color = SoftDivider)
                    CompareRow("Priority AI & ticket support", free = false, vip = true)
                }
            }
        }

        // Payment Center
        item {
            SectionHeader(title = strings.paymentCenterTitle)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethodTab(
                    label = strings.cardPayment,
                    icon = Icons.Filled.CreditCard,
                    selected = selectedMethod == PaymentMethod.CARD,
                    onClick = { selectedMethod = PaymentMethod.CARD; localError = null },
                    modifier = Modifier.weight(1f).testTag("method_card")
                )
                PaymentMethodTab(
                    label = strings.ezCash,
                    icon = Icons.Filled.PhoneAndroid,
                    selected = selectedMethod == PaymentMethod.EZ_CASH,
                    onClick = { selectedMethod = PaymentMethod.EZ_CASH; localError = null },
                    modifier = Modifier.weight(1f).testTag("method_ezcash")
                )
                PaymentMethodTab(
                    label = strings.receiptUpload,
                    icon = Icons.Filled.ReceiptLong,
                    selected = selectedMethod == PaymentMethod.RECEIPT_UPLOAD,
                    onClick = { selectedMethod = PaymentMethod.RECEIPT_UPLOAD; localError = null },
                    modifier = Modifier.weight(1f).testTag("method_receipt")
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GlassBorderBlueCompat) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (selectedMethod) {
                        PaymentMethod.CARD -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Security, null, tint = NeonBlue)
                                Text(
                                    "Visa / Mastercard Hosted Gateway",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite
                                )
                            }
                            Text(
                                "Blue Pay never collects or stores raw card numbers or CVV inside the app. Once your merchant account (PayHere / WEBXPAY) confirms checkout, enter the transaction reference below to track server verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                            Surface(
                                color = WarningAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Info, null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                    Text(
                                        "Live merchant checkout requires PayHere/WEBXPAY server credentials. Submitted references enter PENDING review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite
                                    )
                                }
                            }
                        }

                        PaymentMethod.EZ_CASH -> {
                            Text(
                                "eZ Cash Payment Instructions",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                "Dial #111# or open your eZ Cash app and send LKR 50.00 to the official Blue Pay merchant account configured by your operator. Enter your eZ Cash transaction reference below. If merchant API access is unavailable, attach a screenshot receipt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }

                        PaymentMethod.RECEIPT_UPLOAD -> {
                            Text(
                                "Bank / Wallet Receipt Verification",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                "Upload a clear JPG, PNG, or PDF proof of payment for LKR 50.00. VIP access activates only after administrator approval.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, NeonBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("pick_receipt_image")
                                ) {
                                    Icon(Icons.Filled.UploadFile, null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("JPG / PNG", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        pdfPickerLauncher.launch(arrayOf("application/pdf"))
                                    },
                                    border = BorderStroke(1.dp, SoftDivider),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("pick_receipt_pdf")
                                ) {
                                    Icon(Icons.Filled.AttachFile, null, tint = SecondaryGray, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PDF", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (receiptName != null) {
                                Surface(
                                    color = SuccessEmerald.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Attached: $receiptName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = refInput,
                        onValueChange = { refInput = it; localError = null },
                        label = { Text("Transaction Reference (e.g. BP-2026-8812)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("payment_reference_input")
                    )

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Optional Note (Bank / Sender Name)") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (localError != null) {
                        Text(localError!!, color = ErrorRose, style = MaterialTheme.typography.bodySmall)
                    }

                    if (isBusy) {
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonBlue, modifier = Modifier.size(28.dp))
                        }
                    } else {
                        PrimaryGradientButton(
                            text = "${strings.submitPayment} • LKR 50",
                            onClick = {
                                if (refInput.trim().length < 4) {
                                    localError = "Enter a valid transaction reference (min 4 characters)."
                                    return@PrimaryGradientButton
                                }
                                if (selectedMethod == PaymentMethod.RECEIPT_UPLOAD && receiptBase64 == null) {
                                    localError = "Please attach a receipt image (JPG/PNG) or PDF before submitting."
                                    return@PrimaryGradientButton
                                }
                                onSubmitPayment(
                                    selectedMethod,
                                    refInput.trim(),
                                    receiptName,
                                    receiptMime,
                                    receiptBase64,
                                    noteInput.trim().ifBlank { null }
                                )
                                refInput = ""
                                noteInput = ""
                                receiptName = null
                                receiptMime = null
                                receiptBase64 = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "submit_payment_button"
                        )
                    }
                }
            }
        }

        // Payment History
        item {
            SectionHeader(title = "${strings.paymentHistory} (${payments.size})")
        }
        if (payments.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                    Text(
                        text = "No payments submitted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(payments, key = { it.id }) { pay ->
                val statusColor = when (pay.status) {
                    "SUCCESS" -> SuccessEmerald
                    "PENDING", "PROCESSING" -> WarningAmber
                    "REJECTED", "FAILED" -> ErrorRose
                    else -> SecondaryGray
                }
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LKR ${pay.amountLkr}.00 • ${PaymentMethod.safeParse(pay.method).labelEn}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            StatusPill(pay.status, statusColor)
                        }
                        Text(
                            text = "Ref: ${pay.referenceCode}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = NeonBlue
                        )
                        if (!pay.adminNote.isNullOrBlank()) {
                            Text(
                                text = "Reviewer note: ${pay.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pay.status == "REJECTED") ErrorRose else SecondaryGray
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pay.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryGray
                            )
                            if (pay.status == "PENDING") {
                                TextButton(onClick = { onCancelPayment(pay.id) }) {
                                    Text("Cancel Request", color = ErrorRose, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val GlassBorderBlueCompat = ElectricBlue.copy(alpha = 0.32f)

@Composable
private fun CompareRow(feature: String, free: Boolean, vip: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(feature, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.weight(1f))
        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (free) Icons.Filled.CheckCircle else Icons.Filled.Close,
                contentDescription = null,
                tint = if (free) SecondaryGray else SoftDivider,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (vip) Icons.Filled.CheckCircle else Icons.Filled.Close,
                contentDescription = null,
                tint = if (vip) SuccessEmerald else LiveRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PaymentMethodTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ElectricBlue.copy(alpha = 0.24f) else DeepNavy)
            .border(1.dp, if (selected) NeonBlue else SoftDivider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = if (selected) NeonBlue else SecondaryGray, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PureWhite else SecondaryGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DeepNavy,
    unfocusedContainerColor = DeepNavy,
    focusedBorderColor = NeonBlue,
    unfocusedBorderColor = SoftDivider,
    focusedTextColor = PureWhite,
    unfocusedTextColor = PureWhite,
    focusedLabelColor = NeonBlue,
    unfocusedLabelColor = SecondaryGray
)

private fun encodeReceiptImage(context: Context, uri: Uri): String? {
    return try {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val maxDim = 960
        val scale = max(raw.width, raw.height).toFloat() / maxDim
        val resized = if (scale > 1f) {
            Bitmap.createScaledBitmap(
                raw,
                (raw.width / scale).toInt().coerceAtLeast(1),
                (raw.height / scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 72, out)
        val bytes = out.toByteArray()
        if (bytes.size > 480_000) return null
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}
