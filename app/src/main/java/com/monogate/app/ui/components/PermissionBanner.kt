package com.monogate.app.ui.components

import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogate.app.ui.theme.LocalMonoPalette

@Composable
fun PermissionBanner(
    hasUsageAccess: Boolean,
    hasOverlay: Boolean,
    hasNotification: Boolean,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotification
    if (hasUsageAccess && hasOverlay && !needsNotification) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.borderStrong, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "PERMISSIONS REQUIRED",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textPrimary
            )
        }

        Text(
            text = "Grant access below so MonoGate can detect distracting apps and display the math pop-up over them.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary
        )

        PermissionStepRow(
            title = "Usage Access",
            subtitle = "Detects when a gated app is opened",
            granted = hasUsageAccess,
            onAction = onRequestUsageAccess
        )

        PermissionStepRow(
            title = "Display Over Other Apps",
            subtitle = "Shows the math challenge pop-up",
            granted = hasOverlay,
            onAction = onRequestOverlay
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionStepRow(
                title = "Notifications",
                subtitle = "Keeps the background shield running",
                granted = hasNotification,
                onAction = onRequestNotification
            )
        }
    }
}

@Composable
private fun PermissionStepRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val palette = LocalMonoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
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

        if (granted) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Granted",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "READY",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textPrimary
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(palette.accent)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ALLOW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.onAccent
                )
            }
        }
    }
}
