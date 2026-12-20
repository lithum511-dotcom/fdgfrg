package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.MatchEvent
import com.example.data.SportCategory
import com.example.data.UiState
import com.example.ui.components.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryGray
import com.example.ui.theme.SoftDivider

@Composable
fun LiveScreen(
    strings: AppStrings,
    matchesState: UiState<List<MatchEvent>>,
    isAdmin: Boolean,
    onWatchMatch: (MatchEvent) -> Unit,
    onSeedSampleCatalog: () -> Unit
) {
    val all = (matchesState as? UiState.Success)?.data.orEmpty()
    val live = all.filter { it.status == "LIVE" && it.published }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = "${strings.liveNow} (${live.size})", accent = LiveRed)
        }
        when (matchesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonBlue)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.LiveTv,
                        title = "Stream catalog unavailable",
                        subtitle = matchesState.message
                    )
                }
            }
            is UiState.Success -> {
                if (live.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.LiveTv,
                            title = strings.noLiveMatches,
                            subtitle = "Check upcoming matches in Sports or ask BLUE PAY AI for the schedule.",
                            actionLabel = if (isAdmin) "Load Sample HLS Catalog" else null,
                            onAction = if (isAdmin) onSeedSampleCatalog else null
                        )
                    }
                } else {
                    items(live, key = { it.id }) { match ->
                        MatchRowCard(
                            match = match,
                            strings = strings,
                            onClick = { onWatchMatch(match) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SportsScreen(
    strings: AppStrings,
    matchesState: UiState<List<MatchEvent>>,
    initialSport: SportCategory?,
    isVipActive: Boolean,
    onWatchMatch: (MatchEvent) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var selectedSport by remember(initialSport) { mutableStateOf(initialSport) }

    val all = (matchesState as? UiState.Success)?.data.orEmpty().filter { it.published }
    val filtered = remember(all, query, selectedStatus, selectedSport, isVipActive) {
        all.filter { m ->
            val sportOk = selectedSport == null || m.sport.equals(selectedSport!!.name, ignoreCase = true)
            val statusOk = when (selectedStatus) {
                "LIVE" -> m.status == "LIVE"
                "UPCOMING" -> m.status == "UPCOMING"
                "COMPLETED" -> m.status == "COMPLETED"
                "AVAILABLE" -> !m.requiresVip || isVipActive
                else -> true
            }
            val q = query.trim().lowercase()
            val queryOk = q.isEmpty() ||
                m.title.lowercase().contains(q) ||
                m.titleSi.lowercase().contains(q) ||
                m.teams.lowercase().contains(q) ||
                m.sport.lowercase().contains(q) ||
                m.league.lowercase().contains(q)
            sportOk && statusOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(title = strings.navSports)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchPlaceholder, color = SecondaryGray) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = NeonBlue) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, "Clear search", tint = SecondaryGray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DeepNavy,
                    unfocusedContainerColor = DeepNavy,
                    focusedBorderColor = NeonBlue,
                    unfocusedBorderColor = SoftDivider,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sports_search_input")
            )

            // Status filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf(
                    "ALL" to strings.filterAll,
                    "LIVE" to strings.filterLive,
                    "UPCOMING" to strings.filterUpcoming,
                    "COMPLETED" to strings.filterCompleted,
                    "AVAILABLE" to strings.filterAvailable
                )
                items(options) { (key, label) ->
                    FilterChip(
                        selected = selectedStatus == key,
                        onClick = { selectedStatus = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = PureWhite,
                            containerColor = DeepNavy,
                            labelColor = SecondaryGray
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedStatus == key,
                            borderColor = SoftDivider,
                            selectedBorderColor = NeonBlue
                        )
                    )
                }
            }

            // Sport category filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedSport == null,
                        onClick = { selectedSport = null },
                        label = { Text(strings.filterAll) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonBlue.copy(alpha = 0.25f),
                            selectedLabelColor = NeonBlue,
                            containerColor = DeepNavy,
                            labelColor = SecondaryGray
                        )
                    )
                }
                items(SportCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedSport == cat,
                        onClick = { selectedSport = if (selectedSport == cat) null else cat },
                        label = { Text(if (strings.langCode == "si") cat.labelSi else cat.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonBlue.copy(alpha = 0.25f),
                            selectedLabelColor = NeonBlue,
                            containerColor = DeepNavy,
                            labelColor = SecondaryGray
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = strings.noMatchesFound,
                        subtitle = "Try clearing filters or searching another sport."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { match ->
                    MatchRowCard(
                        match = match,
                        strings = strings,
                        onClick = { onWatchMatch(match) }
                    )
                }
            }
        }
    }
}
