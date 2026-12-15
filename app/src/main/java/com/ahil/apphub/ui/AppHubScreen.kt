package com.ahil.apphub.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.DownloadState
import com.ahil.apphub.data.InstallStatus
import com.ahil.apphub.data.installStatusFor
import com.ahil.apphub.ui.theme.HubColors
import kotlin.math.roundToInt

private enum class CatalogFilter {
    ALL,
    UPDATES,
    INSTALLED,
}

@Composable
fun AppHubScreen(viewModel: AppHubViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedFilter by remember { mutableStateOf(CatalogFilter.ALL) }
    var selectedAppPackage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Scaffold(
        containerColor = HubColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(HubColors.Background)) {
                AstraTopBar(
                    isRefreshing = state.isLoading,
                    isOffline = state.cacheWarning != null,
                    onRefresh = viewModel::loadCatalog,
                )
                AnimatedVisibility(
                    visible = state.cacheWarning != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    state.cacheWarning?.let { warning ->
                        SlimCacheWarningPill(
                            message = warning,
                            onDismiss = viewModel::dismissCacheWarning,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = HubColors.HairlineDivider,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val storeUpdate = state.storeUpdate
            if (storeUpdate != null) {
                PinnedSelfUpdateCard(
                    update = storeUpdate,
                    installedVersionName = state.selfInstalled?.versionName,
                    download = state.downloads[storeUpdate.packageName],
                    onUpdate = { viewModel.onInstallRequested(storeUpdate) },
                    onCancel = { viewModel.cancelDownload(storeUpdate.packageName) },
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val error = state.error
                when {
                    state.isLoading && state.apps.isEmpty() -> CatalogLoading()
                    error != null && state.apps.isEmpty() -> CatalogError(
                        message = error,
                        onRetry = viewModel::loadCatalog,
                    )
                    state.apps.isEmpty() -> CatalogEmpty(onRefresh = viewModel::loadCatalog)
                    else -> CatalogList(
                        state = state,
                        selectedFilter = selectedFilter,
                        onSelectFilter = { selectedFilter = it },
                        onUpdateAll = viewModel::updateAll,
                        onSelectApp = { selectedAppPackage = it.packageName },
                        onInstall = viewModel::onInstallRequested,
                        onCancel = { app -> viewModel.cancelDownload(app.packageName) },
                        onOpen = viewModel::openApp,
                        onRetryLoad = viewModel::loadCatalog,
                    )
                }
            }
        }
    }

    val selectedApp = selectedAppPackage?.let { pkg ->
        state.apps.firstOrNull { it.packageName == pkg }
    }
    if (selectedApp != null) {
        AppDetailsSheet(
            app = selectedApp,
            status = installStatusFor(selectedApp, state.installedApps[selectedApp.packageName]),
            download = state.downloads[selectedApp.packageName],
            onDismiss = { selectedAppPackage = null },
            onInstall = { viewModel.onInstallRequested(selectedApp) },
            onCancel = { viewModel.cancelDownload(selectedApp.packageName) },
            onOpen = { viewModel.openApp(selectedApp) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AstraTopBar(
    isRefreshing: Boolean,
    isOffline: Boolean,
    onRefresh: () -> Unit,
) {
    val spin = if (isRefreshing) {
        val spinTransition = rememberInfiniteTransition(label = "refresh-spin")
        val angle by spinTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "refresh-angle",
        )
        angle
    } else {
        0f
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = HubColors.Background,
            titleContentColor = HubColors.TextPrimary,
            actionIconContentColor = HubColors.TextPrimary,
        ),
        title = {
            Column(verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isOffline) HubColors.Warning else HubColors.SuccessTint),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PRIVATE CATALOG",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = HubColors.TextMuted,
                    )
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "ASTRA",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = HubColors.TextPrimary,
                )
            }
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh catalog",
                    tint = if (isRefreshing) HubColors.PrimaryAccent else HubColors.TextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (isRefreshing) spin else 0f),
                )
            }
            Spacer(Modifier.width(4.dp))
        },
    )
}

@Composable
private fun SlimCacheWarningPill(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(12.dp),
        color = HubColors.Warning.copy(alpha = 0.10f),
        border = BorderStroke(0.5.dp, HubColors.Warning.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = HubColors.Warning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss offline warning",
                    tint = HubColors.Warning,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun PinnedSelfUpdateCard(
    update: CatalogApp,
    installedVersionName: String?,
    download: DownloadState?,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
) {
    val view = LocalView.current
    val inProgress = download as? DownloadState.InProgress
    val failed = download as? DownloadState.Failed

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp),
        shape = RoundedCornerShape(16.dp),
        color = HubColors.PrimaryAccent.copy(alpha = 0.10f),
        border = BorderStroke(0.5.dp, HubColors.PrimaryAccent.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(
                    packageName = update.packageName,
                    name = update.name,
                    iconUrl = update.iconUrl,
                    repo = update.repo,
                    size = 44.dp,
                    cornerRadius = 12.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ASTRA v${update.versionName} available",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HubColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (installedVersionName != null) {
                            "v$installedVersionName → v${update.versionName}"
                        } else {
                            "New store release ready"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = HubColors.PrimaryAccent,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (inProgress != null) onCancel() else onUpdate()
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            inProgress != null -> HubColors.SurfaceElevated
                            failed != null -> HubColors.Danger
                            else -> HubColors.PrimaryAccent
                        },
                        contentColor = if (inProgress != null) HubColors.TextPrimary else Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                ) {
                    if (inProgress != null) {
                        CircularProgressIndicator(
                            progress = { inProgress.progress },
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp,
                            color = HubColors.PrimaryAccent,
                            trackColor = HubColors.HairlineDivider,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${(inProgress.progress * 100).roundToInt()}%",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cancel download",
                            tint = HubColors.TextSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                    } else {
                        Text(
                            text = if (failed != null) "Retry" else "Update ASTRA",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (inProgress != null) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { inProgress.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = HubColors.PrimaryAccent,
                    trackColor = HubColors.SurfaceElevated,
                )
            }

            if (failed != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = failed.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = HubColors.Danger,
                )
            }
        }
    }
}

@Composable
private fun CatalogList(
    state: AppHubUiState,
    selectedFilter: CatalogFilter,
    onSelectFilter: (CatalogFilter) -> Unit,
    onUpdateAll: (List<CatalogApp>) -> Unit,
    onSelectApp: (CatalogApp) -> Unit,
    onInstall: (CatalogApp) -> Unit,
    onCancel: (CatalogApp) -> Unit,
    onOpen: (CatalogApp) -> Unit,
    onRetryLoad: () -> Unit,
) {
    val updatableApps = remember(state.apps, state.installedApps) {
        state.apps.filter { app ->
            installStatusFor(app, state.installedApps[app.packageName]) is InstallStatus.UpdateAvailable
        }
    }
    val installedCount = remember(state.apps, state.installedApps) {
        state.apps.count { app ->
            state.installedApps[app.packageName] != null
        }
    }
    val filteredApps = remember(state.apps, state.installedApps, selectedFilter) {
        when (selectedFilter) {
            CatalogFilter.ALL -> state.apps
            CatalogFilter.UPDATES -> state.apps.filter { app ->
                installStatusFor(app, state.installedApps[app.packageName]) is InstallStatus.UpdateAvailable
            }
            CatalogFilter.INSTALLED -> state.apps.filter { app ->
                state.installedApps[app.packageName] != null
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "filter-bar") {
            FilterAndBatchBar(
                selectedFilter = selectedFilter,
                updatesCount = updatableApps.size,
                installedCount = installedCount,
                onSelectFilter = onSelectFilter,
                onUpdateAll = { onUpdateAll(updatableApps) },
            )
        }

        val error = state.error
        if (error != null) {
            item(key = "inline-error") {
                InlineErrorBanner(message = error, onRetry = onRetryLoad)
            }
        }

        if (filteredApps.isEmpty()) {
            item(key = "filter-empty") {
                FilterEmptyState(
                    filter = selectedFilter,
                    onShowAll = { onSelectFilter(CatalogFilter.ALL) },
                )
            }
        } else {
            items(items = filteredApps, key = { it.packageName }) { app ->
                AppCard(
                    app = app,
                    status = installStatusFor(app, state.installedApps[app.packageName]),
                    download = state.downloads[app.packageName],
                    onClick = { onSelectApp(app) },
                    onInstall = { onInstall(app) },
                    onCancel = { onCancel(app) },
                    onOpen = { onOpen(app) },
                )
            }
        }
    }
}

@Composable
private fun FilterAndBatchBar(
    selectedFilter: CatalogFilter,
    updatesCount: Int,
    installedCount: Int,
    onSelectFilter: (CatalogFilter) -> Unit,
    onUpdateAll: () -> Unit,
) {
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterPill(
                label = "All",
                selected = selectedFilter == CatalogFilter.ALL,
                onClick = { onSelectFilter(CatalogFilter.ALL) },
            )
            FilterPill(
                label = if (updatesCount > 0) "Updates ($updatesCount)" else "Updates",
                selected = selectedFilter == CatalogFilter.UPDATES,
                accentDot = updatesCount > 0,
                onClick = { onSelectFilter(CatalogFilter.UPDATES) },
            )
            FilterPill(
                label = if (installedCount > 0) "Installed ($installedCount)" else "Installed",
                selected = selectedFilter == CatalogFilter.INSTALLED,
                onClick = { onSelectFilter(CatalogFilter.INSTALLED) },
            )
        }

        if (updatesCount > 1) {
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onUpdateAll()
                    },
                shape = RoundedCornerShape(16.dp),
                color = HubColors.PrimaryAccent,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Update All",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accentDot: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = if (selected) HubColors.TextPrimary else HubColors.Surface
    val textColor = if (selected) HubColors.Background else HubColors.TextSecondary
    val borderColor = if (selected) HubColors.TextPrimary else HubColors.HairlineDivider

    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (accentDot && !selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(HubColors.PrimaryAccent),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
        )
    }
}

@Composable
private fun FilterEmptyState(
    filter: CatalogFilter,
    onShowAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = HubColors.Surface,
        border = BorderStroke(0.5.dp, HubColors.HairlineDivider),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = when (filter) {
                    CatalogFilter.UPDATES -> "Everything is up to date"
                    CatalogFilter.INSTALLED -> "No catalog apps installed"
                    CatalogFilter.ALL -> "No apps available"
                },
                style = MaterialTheme.typography.titleMedium,
                color = HubColors.TextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (filter) {
                    CatalogFilter.UPDATES -> "All installed apps are on their latest release."
                    CatalogFilter.INSTALLED -> "Install an app from the catalog to see it here."
                    CatalogFilter.ALL -> "Pull or tap refresh to check again."
                },
                style = MaterialTheme.typography.bodySmall,
                color = HubColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Show all apps",
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onShowAll)
                    .background(HubColors.SurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                color = HubColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun CatalogLoading() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp,
            color = HubColors.PrimaryAccent,
            trackColor = HubColors.HairlineDivider,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Loading catalog…",
            style = MaterialTheme.typography.bodyMedium,
            color = HubColors.TextSecondary,
        )
    }
}

@Composable
private fun CatalogError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Catalog unavailable",
            style = MaterialTheme.typography.titleLarge,
            color = HubColors.TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = HubColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.height(40.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HubColors.PrimaryAccent,
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            Text("Try Again", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CatalogEmpty(onRefresh: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "No apps in catalog",
            style = MaterialTheme.typography.titleLarge,
            color = HubColors.TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "The catalog returned an empty list.",
            style = MaterialTheme.typography.bodySmall,
            color = HubColors.TextSecondary,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onRefresh,
            modifier = Modifier.height(40.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HubColors.PrimaryAccent,
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            Text("Refresh", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InlineErrorBanner(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = HubColors.Danger.copy(alpha = 0.08f),
        border = BorderStroke(0.5.dp, HubColors.Danger.copy(alpha = 0.3f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = HubColors.Danger,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Retry",
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRetry)
                    .background(HubColors.Danger.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = HubColors.Danger,
            )
        }
    }
}
