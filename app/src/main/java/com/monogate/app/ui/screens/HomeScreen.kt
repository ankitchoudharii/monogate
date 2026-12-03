package com.monogate.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogate.app.R
import com.monogate.app.data.AppRepository
import com.monogate.app.data.InstalledApp
import com.monogate.app.data.MonoGateState
import com.monogate.app.domain.UnlockTracker
import com.monogate.app.ui.components.AppListItem
import com.monogate.app.ui.components.PermissionBanner
import com.monogate.app.ui.theme.LocalMonoPalette
import com.monogate.app.ui.theme.TabularMonoStyle
import kotlinx.coroutines.delay

private enum class AppFilter {
    ALL,
    GATED,
    OPEN
}

@Composable
fun HomeScreen(
    state: MonoGateState,
    installedApps: List<InstalledApp>,
    isLoadingApps: Boolean,
    appRepository: AppRepository,
    hasUsageAccess: Boolean,
    hasOverlay: Boolean,
    hasNotification: Boolean,
    onToggleProtection: () -> Unit,
    onToggleAppGated: (String) -> Unit,
    onRevokeUnlock: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(AppFilter.ALL) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasAnyActiveUnlock = state.unlockExpiries.values.any { it > nowMillis }
    LaunchedEffect(hasAnyActiveUnlock, state.unlockExpiries) {
        nowMillis = System.currentTimeMillis()
        while (state.unlockExpiries.values.any { it > System.currentTimeMillis() }) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val coreReady = hasUsageAccess && hasOverlay
    val activeUnlocks = remember(state.gatedPackages, state.unlockExpiries, nowMillis, installedApps) {
        val labelMap = installedApps.associateBy({ it.packageName }, { it.label })
        state.unlockExpiries.entries
            .filter { (pkg, expiry) -> pkg in state.gatedPackages && expiry > nowMillis }
            .sortedBy { it.value }
            .map { (pkg, expiry) ->
                Triple(pkg, labelMap[pkg] ?: pkg, expiry - nowMillis)
            }
    }

    val filteredApps = remember(installedApps, state.gatedPackages, state.unlockExpiries, searchQuery, activeFilter, nowMillis) {
        val query = searchQuery.trim().lowercase()
        installedApps.filter { app ->
            val matchesQuery = query.isEmpty() ||
                app.label.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)

            if (!matchesQuery) return@filter false

            when (activeFilter) {
                AppFilter.ALL -> true
                AppFilter.GATED -> app.packageName in state.gatedPackages
                AppFilter.OPEN -> {
                    val expiry = state.unlockExpiries[app.packageName]
                    app.packageName in state.gatedPackages && UnlockTracker.isUnlocked(expiry, nowMillis)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_monogate_mark),
                        contentDescription = "MonoGate logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column {
                    Text(
                        text = "MONOGATE",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 2.5.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "MATH-GATED FOCUS SHIELD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statusLabel = when {
                    !coreReady -> "SETUP"
                    !state.protectionEnabled -> "PAUSED"
                    state.gatedPackages.isEmpty() -> "IDLE"
                    else -> "ACTIVE"
                }
                val isShieldLit = coreReady && state.protectionEnabled && state.gatedPackages.isNotEmpty()

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isShieldLit) palette.accent else palette.surface)
                        .border(
                            width = 1.dp,
                            color = if (isShieldLit) palette.accent else palette.borderStrong,
                            shape = RoundedCornerShape(100.dp)
                        )
                        .clickable(onClick = onToggleProtection)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isShieldLit) palette.onAccent else palette.textMuted)
                    )
                    Text(
                        text = statusLabel,
                        style = TabularMonoStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (isShieldLit) palette.onAccent else palette.textPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(1.dp, palette.border, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Settings",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Summary metrics strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricCell(
                label = "GATED",
                value = state.gatedPackages.size.toString().padStart(2, '0'),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(palette.border)
            )
            MetricCell(
                label = "UNLOCKED",
                value = activeUnlocks.size.toString().padStart(2, '0'),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(palette.border)
            )
            MetricCell(
                label = "ACCESS",
                value = "${state.unlockDurationMinutes}M",
                modifier = Modifier.weight(1f)
            )
        }

        // Active unlocks countdown strip
        if (activeUnlocks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeUnlocks, key = { it.first }) { (pkg, label, remaining) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.borderStrong, RoundedCornerShape(100.dp))
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = UnlockTracker.formatCountdown(remaining),
                            style = TabularMonoStyle.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(palette.accent)
                                .clickable { onRevokeUnlock(pkg) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Lock $label now",
                                tint = palette.onAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Search + filter bar
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search apps to gate...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = palette.textPrimary
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onRefreshApps),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh apps",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterPill(
                label = "ALL (${installedApps.size})",
                selected = activeFilter == AppFilter.ALL,
                onClick = { activeFilter = AppFilter.ALL }
            )
            FilterPill(
                label = "GATED (${state.gatedPackages.size})",
                selected = activeFilter == AppFilter.GATED,
                onClick = { activeFilter = AppFilter.GATED }
            )
            if (activeUnlocks.isNotEmpty() || activeFilter == AppFilter.OPEN) {
                FilterPill(
                    label = "OPEN (${activeUnlocks.size})",
                    selected = activeFilter == AppFilter.OPEN,
                    onClick = { activeFilter = AppFilter.OPEN }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main list
        if (isLoadingApps && installedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "SCANNING INSTALLED APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "permission_banner") {
                    PermissionBanner(
                        hasUsageAccess = hasUsageAccess,
                        hasOverlay = hasOverlay,
                        hasNotification = hasNotification,
                        onRequestUsageAccess = onRequestUsageAccess,
                        onRequestOverlay = onRequestOverlay,
                        onRequestNotification = onRequestNotification,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                if (filteredApps.isEmpty()) {
                    item(key = "empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (activeFilter) {
                                    AppFilter.GATED -> "No gated apps selected yet.\nSwitch to ALL to pick distracting apps."
                                    AppFilter.OPEN -> "No apps are currently unlocked."
                                    AppFilter.ALL -> "No matching apps found."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isGated = app.packageName in state.gatedPackages
                        val remaining = UnlockTracker.remainingMillis(
                            expiryMillis = state.unlockExpiries[app.packageName],
                            nowMillis = nowMillis
                        )
                        AppListItem(
                            app = app,
                            appRepository = appRepository,
                            isGated = isGated,
                            remainingUnlockMillis = remaining,
                            unlockMinutes = state.unlockDurationMinutes,
                            monochromeIcons = state.monochromeIcons,
                            onToggleGated = { onToggleAppGated(app.packageName) },
                            onLockNow = { onRevokeUnlock(app.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = TabularMonoStyle.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            color = palette.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.textSecondary
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMonoPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (selected) palette.accent else palette.surface)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.border,
                shape = RoundedCornerShape(100.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TabularMonoStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = if (selected) palette.onAccent else palette.textSecondary
        )
    }
}
