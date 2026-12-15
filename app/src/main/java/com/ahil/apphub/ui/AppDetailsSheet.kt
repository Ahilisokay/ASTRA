package com.ahil.apphub.ui

import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.DownloadState
import com.ahil.apphub.data.InstallStatus
import com.ahil.apphub.ui.theme.HubColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsSheet(
    app: CatalogApp,
    status: InstallStatus,
    download: DownloadState?,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HubColors.Surface,
        contentColor = HubColors.TextPrimary,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = HubColors.HairlineDivider)
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    packageName = app.packageName,
                    name = app.name,
                    iconUrl = app.iconUrl,
                    repo = app.repo,
                    size = 64.dp,
                    cornerRadius = 16.dp,
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = HubColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (app.tagline.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = app.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = HubColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.packageName,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = HubColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // GitHub repo badge + version tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app.repo.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/${app.repo}/releases/latest"),
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = HubColors.SurfaceElevated,
                        border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
                    ) {
                        Text(
                            text = "GitHub · ${app.repo}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = HubColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(thickness = 0.5.dp, color = HubColors.HairlineDivider)
            Spacer(Modifier.height(16.dp))

            // Installed vs Latest version comparison
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val installedText = when (status) {
                    is InstallStatus.UpToDate -> "v${status.installedVersionName}"
                    is InstallStatus.UpdateAvailable -> "v${status.installedVersionName}"
                    is InstallStatus.NotInstalled -> "Not installed"
                }
                VersionTagCard(
                    label = "INSTALLED",
                    value = installedText,
                    highlight = status is InstallStatus.UpToDate,
                    highlightColor = HubColors.SuccessTint,
                    modifier = Modifier.weight(1f),
                )
                VersionTagCard(
                    label = "LATEST",
                    value = "v${app.versionName}",
                    highlight = status is InstallStatus.UpdateAvailable,
                    highlightColor = HubColors.PrimaryAccent,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Release info / notes section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = HubColors.Background,
                border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "RELEASE NOTES",
                        style = MaterialTheme.typography.labelSmall,
                        color = HubColors.TextMuted,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (app.repo.isNotBlank()) {
                            "Release v${app.versionName} (build ${app.versionCode}) resolved from GitHub Releases. Tap the GitHub badge above to view full changelog and assets."
                        } else {
                            "Release v${app.versionName} (build ${app.versionCode})."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = HubColors.TextSecondary,
                    )
                }
            }

            val inProgress = download as? DownloadState.InProgress
            val failed = download as? DownloadState.Failed

            if (inProgress != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Downloading APK…",
                        style = MaterialTheme.typography.labelMedium,
                        color = HubColors.PrimaryAccent,
                    )
                    Text(
                        text = if (inProgress.totalBytes > 0) {
                            "${formatBytes(inProgress.bytesDownloaded)} / ${formatBytes(inProgress.totalBytes)}"
                        } else {
                            formatBytes(inProgress.bytesDownloaded)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = HubColors.TextSecondary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { inProgress.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = HubColors.PrimaryAccent,
                    trackColor = HubColors.SurfaceElevated,
                )
            }

            if (failed != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = failed.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = HubColors.Danger,
                )
            }

            Spacer(Modifier.height(20.dp))

            // Full-width primary action button
            val openable = status is InstallStatus.UpToDate && failed == null && inProgress == null
            val isUpdate = status is InstallStatus.UpdateAvailable
            val buttonLabel = when {
                inProgress != null -> "Cancel · ${(inProgress.progress * 100).roundToInt()}%"
                openable -> "Open ${app.name}"
                failed != null -> "Retry Download"
                isUpdate -> "Update to v${app.versionName}"
                else -> "Install v${app.versionName}"
            }
            val containerColor = when {
                inProgress != null -> HubColors.SurfaceElevated
                openable -> HubColors.TonalButton
                failed != null -> HubColors.Danger
                isUpdate -> HubColors.PrimaryAccent
                else -> HubColors.TextPrimary
            }
            val contentColor = when {
                inProgress != null -> HubColors.TextPrimary
                openable -> HubColors.TextPrimary
                failed != null -> Color.White
                isUpdate -> Color.White
                else -> HubColors.Background
            }

            Button(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    when {
                        inProgress != null -> onCancel()
                        openable -> onOpen()
                        else -> onInstall()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                border = if (openable || inProgress != null) {
                    BorderStroke(0.5.dp, HubColors.HairlineDivider)
                } else {
                    null
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = HubColors.SurfaceElevated,
                    disabledContentColor = HubColors.TextSecondary,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                if (inProgress != null) {
                    CircularProgressIndicator(
                        progress = { inProgress.progress },
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = HubColors.PrimaryAccent,
                        trackColor = HubColors.HairlineDivider,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = buttonLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun VersionTagCard(
    label: String,
    value: String,
    highlight: Boolean,
    highlightColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(HubColors.SurfaceElevated)
            .border(
                width = 0.5.dp,
                color = if (highlight) highlightColor.copy(alpha = 0.4f) else HubColors.HairlineDivider,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HubColors.TextMuted,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) highlightColor else HubColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
