package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalPolicySheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavy,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BLUE PAY Legal & Policies", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, "Close", tint = SecondaryGray)
                }
            }

            PolicyBlock(
                "30-Day VIP Membership Terms",
                "BLUE PAY VIP costs LKR 50.00 for a 30-day access period. Active members receive access to all authorized live streams included in the membership with zero extra per-match charges. Early renewals extend from the current expiration date."
            )
            PolicyBlock(
                "Payment & Verification Policy",
                "Card payments use approved hosted gateways (such as PayHere or WEBXPAY) — Blue Pay never collects or stores raw card numbers or CVV values inside the Android app. eZ Cash and manual receipt submissions remain PENDING until verified and approved by an administrator."
            )
            PolicyBlock(
                "Refund Policy",
                "Temporary streaming outages do not trigger extra charges. Duplicate verified transactions or erroneous charges qualify for review via support tickets in compliance with Sri Lankan consumer protection standards."
            )
            PolicyBlock(
                "Streaming Rights Policy",
                "BLUE PAY distributes only properly licensed and authorized sporting broadcasts. Re-streaming, scraping, or bypassing third-party DRM is strictly prohibited."
            )
            PolicyBlock(
                "Privacy Policy",
                "Account data (name, email, verification status, membership history, and support tickets) is protected by Firebase Authentication, App Check, and zero-trust Firestore Security Rules scoped strictly to your account and authorized administrators."
            )
        }
    }
}

@Composable
private fun PolicyBlock(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = NeonBlue)
        Text(body, style = MaterialTheme.typography.bodySmall, color = SecondaryGray)
    }
}
