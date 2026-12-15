package com.ahil.apphub.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.DownloadState
import com.ahil.apphub.data.InstallStatus
import com.ahil.apphub.ui.image.AppIconLoader
import com.ahil.apphub.ui.theme.HubColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AppCard(
    app: CatalogApp,
    status: InstallStatus,
    download: DownloadState?,
    onClick: () -> Unit,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        color = HubColors.Surface,
        border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(
                    packageName = app.packageName,
                    name = app.name,
                    iconUrl = app.iconUrl,
                    repo = app.repo,
                    size = 52.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = HubColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (app.tagline.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = app.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = HubColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    VersionPill(app = app, status = status)
                }
                Spacer(Modifier.width(12.dp))
                TactileActionButton(
                    status = status,
                    download = download,
                    onInstall = onInstall,
                    onCancel = onCancel,
                    onOpen = onOpen,
                )
            }

            val failed = download as? DownloadState.Failed
            if (failed != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = failed.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = HubColors.Danger,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun AppIcon(
    packageName: String,
    name: String,
    iconUrl: String?,
    repo: String,
    size: Dp = 52.dp,
    cornerRadius: Dp = 14.dp,
) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }

    val localBitmap = remember(packageName, sizePx) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
        }.getOrNull()
    }

    val remoteBitmap by produceState<ImageBitmap?>(
        initialValue = AppIconLoader.getCached(packageName),
        key1 = packageName,
        key2 = iconUrl,
        key3 = repo,
    ) {
        if (localBitmap != null || value != null) return@produceState
        value = AppIconLoader.loadRemoteIcon(packageName, iconUrl, repo)
    }

    val bitmap = localBitmap ?: remoteBitmap
    val shape = RoundedCornerShape(cornerRadius)
    if (bitmap != null) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), shape),
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = "$name icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    } else {
        AppMonogram(name = name, size = size, cornerRadius = cornerRadius)
    }
}

@Composable
private fun AppMonogram(
    name: String,
    size: Dp = 52.dp,
    cornerRadius: Dp = 14.dp,
) {
    val initials = remember(name) {
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.take(1) }
            .uppercase(Locale.US)
    }
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(HubColors.SurfaceElevated, HubColors.Surface),
                ),
            )
            .border(0.5.dp, HubColors.HairlineDivider, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.ifBlank { "?" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = HubColors.PrimaryAccent,
        )
    }
}

@Composable
private fun VersionPill(app: CatalogApp, status: InstallStatus) {
    val isUpdate = status is InstallStatus.UpdateAvailable
    val text = when (status) {
        is InstallStatus.UpdateAvailable -> "v${status.installedVersionName} → v${app.versionName}"
        is InstallStatus.UpToDate -> "v${status.installedVersionName}"
        is InstallStatus.NotInstalled -> "v${app.versionName}"
    }
    val bgColor = if (isUpdate) HubColors.PrimaryAccent.copy(alpha = 0.14f) else HubColors.SurfaceElevated
    val borderColor = if (isUpdate) HubColors.PrimaryAccent.copy(alpha = 0.35f) else HubColors.HairlineDivider
    val textColor = if (isUpdate) HubColors.PrimaryAccent else HubColors.TextSecondary

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .border(0.5.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun TactileActionButton(
    status: InstallStatus,
    download: DownloadState?,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
) {
    val view = LocalView.current
    val inProgress = download as? DownloadState.InProgress
    val failed = download as? DownloadState.Failed
    val openable = status is InstallStatus.UpToDate && failed == null && inProgress == null

    val shape = RoundedCornerShape(18.dp)

    when {
        inProgress != null -> {
            val pct = (inProgress.progress * 100).roundToInt().coerceIn(0, 100)
            Surface(
                modifier = Modifier
                    .height(36.dp)
                    .defaultMinSize(minWidth = 76.dp)
                    .clip(shape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCancel()
                    },
                shape = shape,
                color = HubColors.SurfaceElevated,
                border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(
                        progress = { inProgress.progress },
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = HubColors.PrimaryAccent,
                        trackColor = HubColors.HairlineDivider,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = HubColors.TextPrimary,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel download",
                        tint = HubColors.TextSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        openable -> {
            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onOpen()
                },
                modifier = Modifier
                    .height(36.dp)
                    .defaultMinSize(minWidth = 76.dp),
                shape = shape,
                border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HubColors.TonalButton,
                    contentColor = HubColors.TextPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            ) {
                Text(
                    text = "Open",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        else -> {
            val isUpdate = status is InstallStatus.UpdateAvailable
            val label = when {
                failed != null -> "Retry"
                isUpdate -> "Update"
                else -> "Install"
            }
            val containerColor = when {
                failed != null -> HubColors.Danger
                isUpdate -> HubColors.PrimaryAccent
                else -> HubColors.TextPrimary
            }
            val contentColor = when {
                failed != null -> Color.White
                isUpdate -> Color.White
                else -> HubColors.Background
            }
            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onInstall()
                },
                modifier = Modifier
                    .height(36.dp)
                    .defaultMinSize(minWidth = 76.dp),
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.US, "%.0f KB", kb)
    } else {
        String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }
}
