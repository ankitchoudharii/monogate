package com.monogate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogate.app.data.MonoGateState
import com.monogate.app.data.ThemeMode
import com.monogate.app.domain.MathDifficulty
import com.monogate.app.domain.MathOperation
import com.monogate.app.domain.MathProblemGenerator
import com.monogate.app.ui.theme.LocalMonoPalette
import com.monogate.app.ui.theme.TabularMonoStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: MonoGateState,
    hasUsageAccess: Boolean,
    hasOverlay: Boolean,
    isBatteryUnrestricted: Boolean,
    onDismiss: () -> Unit,
    onSetProtectionEnabled: (Boolean) -> Unit,
    onSetFloatingTimerEnabled: (Boolean) -> Unit,
    onSetUnlockMinutes: (Int) -> Unit,
    onSetDifficulty: (MathDifficulty) -> Unit,
    onToggleOperation: (MathOperation) -> Unit,
    onSetProblemsPerUnlock: (Int) -> Unit,
    onSetQuestionTimeoutSeconds: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetMonochromeIcons: (Boolean) -> Unit,
    onTestMathGate: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    val palette = LocalMonoPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(palette.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Gate Behavior",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.accent)
                        .clickable {
                            onDismiss()
                            onTestMathGate()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = palette.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "TEST POP-UP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.onAccent
                        )
                    }
                }
            }

            // Master protection row
            SettingToggleRow(
                title = "Background Shield",
                subtitle = if (state.protectionEnabled) "Active when apps are gated" else "Paused — gated apps stay open",
                checked = state.protectionEnabled,
                onCheckedChange = onSetProtectionEnabled
            )

            SettingToggleRow(
                title = "Floating Session Timer",
                subtitle = "Shows live countdown pill over unlocked apps",
                checked = state.floatingTimerEnabled,
                onCheckedChange = onSetFloatingTimerEnabled
            )

            HorizontalDivider(color = palette.border)

            // Unlock Duration
            SectionLabel("UNLOCK DURATION")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 15, 20, 30).forEach { minutes ->
                    OptionChip(
                        label = "${minutes}M",
                        selected = state.unlockDurationMinutes == minutes,
                        onClick = { onSetUnlockMinutes(minutes) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Difficulty (5 levels across 2 clean rows)
            SectionLabel("MATH DIFFICULTY")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        MathDifficulty.LIGHT,
                        MathDifficulty.SIMPLE,
                        MathDifficulty.FOCUS
                    ).forEach { diff ->
                        OptionChip(
                            label = diff.label.uppercase(),
                            selected = state.difficulty == diff,
                            onClick = { onSetDifficulty(diff) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        MathDifficulty.HARD,
                        MathDifficulty.EXTREME
                    ).forEach { diff ->
                        OptionChip(
                            label = diff.label.uppercase(),
                            selected = state.difficulty == diff,
                            onClick = { onSetDifficulty(diff) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Text(
                text = "${state.difficulty.description} • e.g. ${state.difficulty.sampleExpression}",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = palette.textSecondary
            )

            // Question Auto-Refresh
            SectionLabel("QUESTION AUTO-REFRESH")
            val timeoutOptions = listOf(
                0 to "AUTO",
                15 to "15S",
                20 to "20S",
                30 to "30S",
                -1 to "OFF"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                timeoutOptions.forEach { (seconds, label) ->
                    OptionChip(
                        label = label,
                        selected = state.questionTimeoutSeconds == seconds,
                        onClick = { onSetQuestionTimeoutSeconds(seconds) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            val resolvedTimeout = MathProblemGenerator.resolveTimeoutSeconds(
                difficulty = state.difficulty,
                configuredSeconds = state.questionTimeoutSeconds
            )
            Text(
                text = if (resolvedTimeout != null) {
                    "Auto-generates a new question if unsolved after ${resolvedTimeout}s"
                } else {
                    "Question stays fixed until solved or manually refreshed"
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = palette.textSecondary
            )

            // Operations
            SectionLabel("OPERATIONS")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MathOperation.entries.forEach { op ->
                    val selected = op in state.allowedOperations
                    OptionChip(
                        label = op.symbol,
                        selected = selected,
                        onClick = { onToggleOperation(op) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Problems per unlock
            SectionLabel("PROBLEMS PER UNLOCK")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 2, 3).forEach { count ->
                    OptionChip(
                        label = "$count",
                        selected = state.problemsPerUnlock == count,
                        onClick = { onSetProblemsPerUnlock(count) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(color = palette.border)

            // Appearance
            SectionLabel("MONOCHROME THEME")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    OptionChip(
                        label = when (mode) {
                            ThemeMode.SYSTEM -> "AUTO"
                            ThemeMode.DARK -> "DARK"
                            ThemeMode.LIGHT -> "LIGHT"
                        },
                        selected = state.themeMode == mode,
                        onClick = { onSetThemeMode(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SettingToggleRow(
                title = "Grayscale App Icons",
                subtitle = "Render app icons in cohesive monochrome",
                checked = state.monochromeIcons,
                onCheckedChange = onSetMonochromeIcons
            )

            HorizontalDivider(color = palette.border)

            // System health
            SectionLabel("SYSTEM PERMISSIONS")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealthRow(
                    title = "Usage Access",
                    status = if (hasUsageAccess) "GRANTED" else "MISSING",
                    ok = hasUsageAccess,
                    onClick = onOpenUsageAccess
                )
                HealthRow(
                    title = "Display Over Other Apps",
                    status = if (hasOverlay) "GRANTED" else "MISSING",
                    ok = hasOverlay,
                    onClick = onOpenOverlay
                )
                HealthRow(
                    title = "Battery Optimization",
                    status = if (isBatteryUnrestricted) "UNRESTRICTED" else "OPTIMIZED",
                    ok = isBatteryUnrestricted,
                    onClick = onOpenBatterySettings
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalMonoPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.border,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TabularMonoStyle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (selected) palette.onAccent else palette.textPrimary
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMonoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = palette.textSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        MonochromeSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun HealthRow(
    title: String,
    status: String,
    ok: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMonoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )
        Text(
            text = status,
            style = TabularMonoStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (ok) palette.textSecondary else palette.textPrimary
        )
    }
}
