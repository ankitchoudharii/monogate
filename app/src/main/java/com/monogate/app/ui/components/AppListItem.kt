package com.monogate.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogate.app.data.AppRepository
import com.monogate.app.data.InstalledApp
import com.monogate.app.domain.UnlockTracker
import com.monogate.app.ui.theme.LocalMonoPalette
import com.monogate.app.ui.theme.TabularMonoStyle

private val MonochromeColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0f) }
)

@Composable
fun AppIconBadge(
    packageName: String,
    label: String,
    appRepository: AppRepository,
    monochrome: Boolean,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    var bitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        bitmap = appRepository.getAppIcon(packageName)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = label,
                modifier = Modifier
                    .size(size - 8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit,
                colorFilter = if (monochrome) MonochromeColorFilter else null
            )
        } else {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun AppListItem(
    app: InstalledApp,
    appRepository: AppRepository,
    isGated: Boolean,
    remainingUnlockMillis: Long,
    unlockMinutes: Int,
    monochromeIcons: Boolean,
    onToggleGated: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    val isUnlocked = isGated && remainingUnlockMillis > 0L

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isGated) palette.surfaceElevated else palette.surface)
            .border(
                width = 1.dp,
                color = if (isGated) palette.borderStrong else palette.border,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onToggleGated)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconBadge(
            packageName = app.packageName,
            label = app.label,
            appRepository = appRepository,
            monochrome = monochromeIcons
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = if (isGated) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            when {
                isUnlocked -> {
                    Text(
                        text = "OPEN • ${UnlockTracker.formatCountdown(remainingUnlockMillis)} LEFT",
                        style = TabularMonoStyle.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                isGated -> {
                    Text(
                        text = "GATED • ${unlockMinutes}M MATH LOCK",
                        style = TabularMonoStyle.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                else -> {
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isUnlocked) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(100.dp))
                    .clickable(onClick = onLockNow)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LOCK",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        MonochromeSwitch(
            checked = isGated,
            onCheckedChange = { onToggleGated() }
        )
    }
}

@Composable
fun MonochromeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.accent else palette.surface,
        animationSpec = tween(durationMillis = 160),
        label = "switchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) palette.accent else palette.borderStrong,
        animationSpec = tween(durationMillis = 160),
        label = "switchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.onAccent else palette.textSecondary,
        animationSpec = tween(durationMillis = 160),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 160),
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
