package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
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
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VipGold
import com.example.ui.theme.WarningAmber

enum class BluePayTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    LIVE("live", Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
    SPORTS("sports", Icons.Filled.SportsCricket, Icons.Outlined.SportsCricket),
    VIP("vip", Icons.Filled.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    PROFILE("profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun BluePayBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Image(
        painter = painterResource(id = R.drawable.img_blue_pay_icon),
        contentDescription = "Blue Pay Logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, NeonBlue.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    )
}

@Composable
fun BluePayWordmark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 32.dp,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BluePayBrandMark(size = iconSize)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "BLUE",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 18.sp else 21.sp,
                letterSpacing = 1.2.sp,
                color = PureWhite
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "PAY",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 18.sp else 21.sp,
                letterSpacing = 1.2.sp,
                color = NeonBlue
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    borderColor: Color = GlassBorderBlue,
    backgroundBrush: Brush = Brush.linearGradient(
        colors = listOf(ElevatedNavy.copy(alpha = 0.85f), CardNavy.copy(alpha = 0.92f))
    ),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(backgroundBrush)
        .border(1.dp, borderColor, shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun LiveBadge(
    modifier: Modifier = Modifier,
    label: String = "LIVE"
) {
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LiveRed.copy(alpha = 0.92f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = alpha))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VipStatusBadge(status: String, modifier: Modifier = Modifier) {
    val (label, color) = when (status) {
        "ACTIVE" -> "VIP ACTIVE" to SuccessEmerald
        "PENDING" -> "PENDING" to WarningAmber
        "EXPIRED" -> "EXPIRED" to LiveRed
        "SUSPENDED" -> "SUSPENDED" to LiveRed
        else -> "FREE" to SecondaryGray
    }
    StatusPill(text = label, color = color, modifier = modifier)
}

@Composable
fun MatchThumbnail(
    thumbnailKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (thumbnailKey.startsWith("http://") || thumbnailKey.startsWith("https://")) {
        AsyncImage(
            model = thumbnailKey,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(id = R.drawable.img_hero_cricket),
            error = painterResource(id = R.drawable.img_hero_cricket),
            modifier = modifier
        )
    } else {
        val resId = when (thumbnailKey.lowercase()) {
            "football" -> R.drawable.img_sport_football
            "basketball" -> R.drawable.img_sport_basketball
            else -> R.drawable.img_hero_cricket
        }
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun PrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(ElectricBlue, NeonBlue))
    } else {
        Brush.horizontalGradient(listOf(SoftDivider, SoftDivider))
    }
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) PureWhite else SecondaryGray,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) PureWhite else SecondaryGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BluePayBottomBar(
    currentTab: BluePayTab,
    strings: AppStrings,
    onTabSelected: (BluePayTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = DeepNavy.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SoftDivider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BluePayTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val label = when (tab) {
                    BluePayTab.HOME -> strings.navHome
                    BluePayTab.LIVE -> strings.navLive
                    BluePayTab.SPORTS -> strings.navSports
                    BluePayTab.VIP -> strings.navVip
                    BluePayTab.PROFILE -> strings.navProfile
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 6.dp)
                        .testTag("nav_${tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) ElectricBlue.copy(alpha = 0.22f) else Color.Transparent
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = if (selected) NeonBlue else SecondaryGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) PureWhite else SecondaryGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingAiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = ElectricBlue,
        contentColor = PureWhite,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
        modifier = modifier
            .size(56.dp)
            .border(1.5.dp, NeonBlue.copy(alpha = 0.7f), CircleShape)
            .testTag("ai_support_fab")
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "BLUE PAY AI Support",
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = SoftDivider
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(RoyalBlue.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonBlue,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SecondaryGray,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryGradientButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(0.75f)
                )
            }
        }
    }
}

@Composable
fun OfflineErrorScreen(
    strings: AppStrings,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ElevatedNavy)
                    .border(1.dp, GlassBorderBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = NeonBlue,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = strings.offlineTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.offlineBody,
                style = MaterialTheme.typography.bodyLarge,
                color = SecondaryGray,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("offline_retry_button")
            ) {
                Text(strings.retry, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun VipCrownTag(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(VipGold.copy(alpha = 0.16f))
            .border(1.dp, VipGold.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = null,
            tint = VipGold,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "VIP",
            style = MaterialTheme.typography.labelSmall,
            color = VipGold
        )
    }
}
