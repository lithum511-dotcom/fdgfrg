package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Announcement
import com.example.data.MatchEvent
import com.example.data.Membership
import com.example.data.SportCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WatchHistoryEntry
import com.example.ui.components.AppStrings
import com.example.ui.components.BluePayWordmark
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.MatchThumbnail
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.VipCrownTag
import com.example.ui.components.VipStatusBadge
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    membershipState: UiState<Membership?>,
    matchesState: UiState<List<MatchEvent>>,
    announcementsState: UiState<List<Announcement>>,
    watchHistoryState: UiState<List<WatchHistoryEntry>>,
    unreadNotifications: Int,
    isAdmin: Boolean,
    isVipActive: Boolean,
    hasPendingPayment: Boolean,
    onWatchMatch: (MatchEvent) -> Unit,
    onSportSelected: (SportCategory) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSeedSampleCatalog: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val membership = (membershipState as? UiState.Success)?.data
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val history = (watchHistoryState as? UiState.Success)?.data.orEmpty()

    val featured = matches.firstOrNull { it.featured && it.published }
        ?: matches.firstOrNull { it.status == "LIVE" && it.published }
        ?: matches.firstOrNull { it.published }
    val liveMatches = matches.filter { it.status == "LIVE" && it.published }
    val upcomingMatches = matches.filter { it.status == "UPCOMING" && it.published }

    val displayVipStatus = when {
        isVipActive -> "ACTIVE"
        hasPendingPayment -> "PENDING"
        membership?.status == "EXPIRED" -> "EXPIRED"
        else -> profile?.vipStatus ?: "NONE"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BluePayWordmark(iconSize = 30.dp, compact = true)
                    Text(
                        text = if (strings.langCode == "si") {
                            "ආයුබෝවන්, ${profile?.displayName?.substringBefore(" ") ?: "සාමාජිකයා"}"
                        } else {
                            "Welcome, ${profile?.displayName?.substringBefore(" ") ?: "Member"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryGray
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VipStatusBadge(status = displayVipStatus)
                    Box {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = PureWhite
                            )
                        }
                        if (unreadNotifications > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                            )
                        }
                    }
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = "User avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, NeonBlue, CircleShape)
                        )
                    }
                }
            }
        }

        // Hero Featured Event
        item {
            when (matchesState) {
                is UiState.Loading -> {
                    GlassCard(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = NeonBlue)
                        }
                    }
                }
                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Filled.LiveTv,
                        title = "Could not load broadcasts",
                        subtitle = matchesState.message
                    )
                }
                is UiState.Success -> {
                    if (featured != null) {
                        HeroMatchBanner(
                            match = featured,
                            strings = strings,
                            onWatch = { onWatchMatch(featured) }
                        )
                    } else {
                        EmptyStateCard(
                            icon = Icons.Filled.LiveTv,
                            title = strings.noLiveMatches,
                            subtitle = if (isAdmin) {
                                "As admin, you can add licensed streams or load labeled sample HLS test streams."
                            } else {
                                "Authorized live sporting events will appear here when scheduled."
                            },
                            actionLabel = if (isAdmin) "Load Sample HLS Catalog" else null,
                            onAction = if (isAdmin) onSeedSampleCatalog else null
                        )
                    }
                }
            }
        }

        // My VIP Membership Status Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (isVipActive) SuccessEmerald.copy(alpha = 0.45f) else ElectricBlue.copy(alpha = 0.5f),
                backgroundBrush = Brush.horizontalGradient(
                    listOf(RoyalBlue.copy(alpha = 0.42f), DeepNavy)
                ),
                onClick = onOpenVip
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = VipGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.myMembership,
                                style = MaterialTheme.typography.labelMedium,
                                color = VipGold
                            )
                        }
                        Text(
                            text = when (displayVipStatus) {
                                "ACTIVE" -> "${strings.activeVip} • ${membership?.remainingDays() ?: 30} ${strings.daysRemaining}"
                                "PENDING" -> strings.pendingVip
                                "EXPIRED" -> strings.expiredVip
                                else -> strings.priceLine
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.brandSlogan,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (isVipActive) SuccessEmerald else ElectricBlue,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isVipActive) "RENEW" else "JOIN VIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // LIVE NOW Section
        item {
            SectionHeader(title = strings.liveNow, accent = LiveRed)
        }
        item {
            if (liveMatches.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                    Text(
                        text = strings.noLiveMatches,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryGray,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(liveMatches, key = { it.id }) { match ->
                        HorizontalMatchCard(
                            match = match,
                            strings = strings,
                            onClick = { onWatchMatch(match) }
                        )
                    }
                }
            }
        }

        // POPULAR SPORTS Section
        item {
            SectionHeader(title = strings.popularSports)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SportCategory.entries) { category ->
                    SportChipCard(
                        category = category,
                        lang = strings.langCode,
                        onClick = { onSportSelected(category) }
                    )
                }
            }
        }

        // CONTINUE WATCHING
        if (history.isNotEmpty()) {
            item { SectionHeader(title = strings.continueWatching) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(history, key = { it.matchId }) { item ->
                        val linked = matches.firstOrNull { it.id == item.matchId }
                        GlassCard(
                            modifier = Modifier.width(190.dp),
                            onClick = { if (linked != null) onWatchMatch(linked) }
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                                MatchThumbnail(
                                    thumbnailKey = item.thumbnailKey,
                                    contentDescription = item.matchTitle,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MidnightNavy.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ElectricBlue.copy(alpha = 0.9f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null, tint = PureWhite)
                                    }
                                }
                            }
                            Text(
                                text = item.matchTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // UPCOMING EVENTS
        if (upcomingMatches.isNotEmpty()) {
            item { SectionHeader(title = strings.upcomingEvents) }
            items(upcomingMatches, key = { it.id }) { match ->
                MatchRowCard(
                    match = match,
                    strings = strings,
                    onClick = { onWatchMatch(match) }
                )
            }
        }

        // SPECIAL ANNOUNCEMENTS
        if (announcements.isNotEmpty()) {
            item { SectionHeader(title = strings.announcements) }
            items(announcements, key = { it.id }) { ann ->
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = SoftDivider) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ElectricBlue.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Campaign, null, tint = NeonBlue)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (strings.langCode == "si") ann.titleSi else ann.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = if (strings.langCode == "si") ann.bodySi else ann.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryGray
                            )
                        }
                    }
                }
            }
        }

        // Admin quick shortcut
        if (isAdmin) {
            item {
                PrimaryGradientButton(
                    text = strings.adminControlCenter,
                    onClick = onOpenAdmin,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "home_admin_button"
                )
            }
        }
    }
}

@Composable
private fun HeroMatchBanner(
    match: MatchEvent,
    strings: AppStrings,
    onWatch: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(shape)
            .border(1.dp, GlassBorderBlue, shape)
            .clickable(onClick = onWatch)
            .testTag("hero_watch_card")
    ) {
        MatchThumbnail(
            thumbnailKey = match.thumbnailKey,
            contentDescription = match.title,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightNavy.copy(alpha = 0.2f),
                            MidnightNavy.copy(alpha = 0.65f),
                            MidnightNavy.copy(alpha = 0.96f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (match.status == "LIVE") LiveBadge()
                    else StatusPill(match.status, NeonBlue)
                    if (match.requiresVip) VipCrownTag()
                    if (match.sampleStream) StatusPill("SAMPLE FEED", WarningAmber)
                }
                StatusPill(match.sport, PureWhite.copy(alpha = 0.9f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = match.league.ifBlank { match.sport },
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonBlue
                )
                Text(
                    text = if (strings.langCode == "si") match.titleSi else match.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = match.teams,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = match.scheduledAtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryGray
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PrimaryGradientButton(
                        text = strings.watchLive,
                        icon = Icons.Filled.PlayArrow,
                        onClick = onWatch,
                        modifier = Modifier.height(48.dp),
                        testTag = "hero_watch_button"
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, accent: Color = NeonBlue) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite
        )
    }
}

@Composable
fun HorizontalMatchCard(
    match: MatchEvent,
    strings: AppStrings,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.width(236.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
            MatchThumbnail(
                thumbnailKey = match.thumbnailKey,
                contentDescription = match.title,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (match.status == "LIVE") LiveBadge()
                if (match.requiresVip) VipCrownTag()
            }
            if (match.sampleStream) {
                StatusPill(
                    text = "SAMPLE",
                    color = WarningAmber,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (strings.langCode == "si") match.titleSi else match.title,
                style = MaterialTheme.typography.titleSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = match.teams,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = match.scheduledAtLabel,
                style = MaterialTheme.typography.labelSmall,
                color = NeonBlue
            )
        }
    }
}

@Composable
fun MatchRowCard(
    match: MatchEvent,
    strings: AppStrings,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = SoftDivider,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                MatchThumbnail(
                    thumbnailKey = match.thumbnailKey,
                    contentDescription = match.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (match.status == "LIVE") {
                    LiveBadge(modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(match.sport, style = MaterialTheme.typography.labelSmall, color = NeonBlue)
                    if (match.requiresVip) VipCrownTag()
                    if (match.sampleStream) StatusPill("SAMPLE", WarningAmber)
                }
                Text(
                    text = if (strings.langCode == "si") match.titleSi else match.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = match.teams,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Schedule, null, tint = SecondaryGray, modifier = Modifier.size(12.dp))
                    Text(match.scheduledAtLabel, style = MaterialTheme.typography.labelSmall, color = SecondaryGray)
                }
            }
        }
    }
}

@Composable
private fun SportChipCard(
    category: SportCategory,
    lang: String,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (category) {
        SportCategory.CRICKET -> Icons.Filled.SportsCricket
        SportCategory.FOOTBALL -> Icons.Filled.SportsSoccer
        SportCategory.BASKETBALL -> Icons.Filled.SportsBasketball
        SportCategory.TENNIS -> Icons.Filled.SportsTennis
        SportCategory.VOLLEYBALL -> Icons.Filled.SportsVolleyball
        SportCategory.OTHER -> Icons.Filled.LiveTv
    }
    GlassCard(
        modifier = Modifier.width(108.dp),
        borderColor = SoftDivider,
        backgroundBrush = Brush.verticalGradient(listOf(ElevatedNavy, CardNavy)),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = category.labelEn, tint = NeonBlue, modifier = Modifier.size(26.dp))
            Text(
                text = if (lang == "si") category.labelSi else category.labelEn,
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
