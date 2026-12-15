package com.ahil.apphub.ui

import android.app.Application
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.CatalogCache
import com.ahil.apphub.data.CatalogRepository
import com.ahil.apphub.data.DownloadState
import com.ahil.apphub.data.InstallStatus
import com.ahil.apphub.data.InstalledApp
import com.ahil.apphub.data.installStatusFor
import com.ahil.apphub.download.ApkDownloader
import com.ahil.apphub.install.ApkInstaller
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppHubUiState(
    val apps: List<CatalogApp> = emptyList(),
    val installedApps: Map<String, InstalledApp> = emptyMap(),
    val downloads: Map<String, DownloadState> = emptyMap(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val cacheWarning: String? = null,
    val message: String? = null,
    /** Catalog entry for this store itself (`com.ahil.apphub`), never shown as a normal card. */
    val selfEntry: CatalogApp? = null,
    /** What PackageManager reports for the running store build. */
    val selfInstalled: InstalledApp? = null,
) {
    /** Set only when the catalog advertises a newer build of the store than the one installed. */
    val storeUpdate: CatalogApp?
        get() {
            val entry = selfEntry ?: return null
            val installed = selfInstalled ?: return null
            return entry.takeIf { it.versionCode > installed.versionCode }
        }
}

class AppHubViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Application get() = getApplication()

    private val _state = MutableStateFlow(AppHubUiState())
    val state: StateFlow<AppHubUiState> = _state.asStateFlow()

    private var catalogJob: Job? = null

    private val downloadCoordinator = UpdateQueueCoordinator(
        scope = viewModelScope,
        findApp = { packageName ->
            val snapshot = _state.value
            snapshot.apps.firstOrNull { it.packageName == packageName }
                ?: snapshot.selfEntry?.takeIf { it.packageName == packageName }
        },
        isUpdateAvailable = { app ->
            installStatusFor(app, _state.value.installedApps[app.packageName]) is InstallStatus.UpdateAvailable
        },
        onDownloadStateChanged = ::setDownloadState,
        onMessage = { msg -> _state.update { it.copy(message = msg) } },
        canInstallPackages = { ApkInstaller.canInstallPackages(appContext) },
        requestInstallPermission = { ApkInstaller.openUnknownSourcesSettings(appContext) },
        downloadAndInstall = { app, onProgress ->
            val apkFile = ApkDownloader.download(appContext, app, onProgress)
            if (ApkInstaller.launchInstaller(appContext, apkFile)) {
                null
            } else {
                "Could not open the package installer."
            }
        },
    )

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { CatalogCache.load(appContext) }
            if (cached.isNotEmpty() && _state.value.apps.isEmpty() && _state.value.selfEntry == null) {
                val selfEntry = cached.firstOrNull { it.packageName == appContext.packageName }
                val apps = cached.filterNot { it.packageName == appContext.packageName }
                _state.update {
                    it.copy(
                        apps = apps,
                        selfEntry = selfEntry,
                    )
                }
                val installed = readInstalledApps(apps)
                val selfInstalled = readInstalledApp(appContext.packageName)
                _state.update {
                    it.copy(installedApps = installed, selfInstalled = selfInstalled)
                }
            }
        }
        loadCatalog()
    }

    fun loadCatalog() {
        if (catalogJob?.isActive == true) return
        catalogJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val catalog = CatalogRepository.loadCatalog()
                withContext(Dispatchers.IO) {
                    CatalogCache.save(appContext, catalog)
                }
                // The store's own entry drives the self-update banner instead of a card.
                val selfEntry = catalog.firstOrNull { it.packageName == appContext.packageName }
                val apps = catalog.filterNot { it.packageName == appContext.packageName }
                val installed = readInstalledApps(apps)
                val selfInstalled = readInstalledApp(appContext.packageName)
                _state.update {
                    it.copy(
                        apps = apps,
                        installedApps = installed,
                        selfEntry = selfEntry,
                        selfInstalled = selfInstalled,
                        isLoading = false,
                        error = null,
                        cacheWarning = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val current = _state.value
                val hasCached = current.apps.isNotEmpty() || current.selfEntry != null
                _state.update {
                    if (hasCached) {
                        it.copy(
                            isLoading = false,
                            error = null,
                            cacheWarning = "Showing cached catalog · ${e.message ?: "Offline"}",
                        )
                    } else {
                        it.copy(
                            isLoading = false,
                            error = e.message ?: "Unable to reach the catalog.",
                        )
                    }
                }
            }
        }
    }

    /** Called on every ON_RESUME: re-read install state and finish stashed installs. */
    fun onResumed() {
        refreshInstalledApps()
        downloadCoordinator.onResumed()
    }

    fun refreshInstalledApps() {
        val current = _state.value
        if (current.apps.isEmpty() && current.selfEntry == null) return
        viewModelScope.launch {
            val installed = readInstalledApps(current.apps)
            val selfInstalled = if (current.selfEntry != null) {
                readInstalledApp(appContext.packageName)
            } else {
                current.selfInstalled
            }
            _state.update {
                it.copy(installedApps = installed, selfInstalled = selfInstalled)
            }
        }
    }

    fun onInstallRequested(app: CatalogApp) {
        downloadCoordinator.requestInstall(app)
    }

    fun cancelDownload(packageName: String) {
        downloadCoordinator.cancelDownload(packageName)
    }

    fun updateAll(appsToUpdate: List<CatalogApp>) {
        downloadCoordinator.enqueueUpdates(appsToUpdate.map { it.packageName })
    }

    fun openApp(app: CatalogApp) {
        if (!ApkInstaller.openApp(appContext, app.packageName)) {
            _state.update { it.copy(message = "No launchable activity found for ${app.name}.") }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun dismissCacheWarning() {
        _state.update { it.copy(cacheWarning = null) }
    }

    private fun setDownloadState(packageName: String, downloadState: DownloadState?) {
        _state.update { current ->
            current.copy(
                downloads = if (downloadState == null) {
                    current.downloads - packageName
                } else {
                    current.downloads + (packageName to downloadState)
                },
            )
        }
    }

    private suspend fun readInstalledApps(apps: List<CatalogApp>): Map<String, InstalledApp> =
        withContext(Dispatchers.IO) {
            val installed = mutableMapOf<String, InstalledApp>()
            for (app in apps) {
                readInstalledAppBlocking(app.packageName)?.let { installed[app.packageName] = it }
            }
            installed
        }

    private suspend fun readInstalledApp(packageName: String): InstalledApp? =
        withContext(Dispatchers.IO) { readInstalledAppBlocking(packageName) }

    private fun readInstalledAppBlocking(packageName: String): InstalledApp? = try {
        @Suppress("DEPRECATION")
        val info = appContext.packageManager.getPackageInfo(packageName, 0)
        InstalledApp(
            versionCode = PackageInfoCompat.getLongVersionCode(info),
            versionName = info.versionName ?: "—",
        )
    } catch (_: Exception) {
        // Not installed (or hidden from us).
        null
    }
}

/**
 * Coordinates single and batched ("Update All") downloads, unknown-sources permission
 * resumption, queue advancement on foreground failure, and user-initiated cancellation.
 */
internal class UpdateQueueCoordinator(
    private val scope: CoroutineScope,
    private val findApp: (String) -> CatalogApp?,
    private val isUpdateAvailable: (CatalogApp) -> Boolean,
    private val onDownloadStateChanged: (packageName: String, state: DownloadState?) -> Unit,
    private val onMessage: (String) -> Unit,
    private val canInstallPackages: () -> Boolean,
    private val requestInstallPermission: () -> Unit,
    private val downloadAndInstall: suspend (
        app: CatalogApp,
        onProgress: (Float, Long, Long) -> Unit,
    ) -> String?,
) {
    private var downloadJob: Job? = null
    private var activePackage: String? = null
    private var pendingPackage: String? = null
    private val pendingUpdateQueue = ArrayDeque<String>()

    val isDownloading: Boolean
        get() = downloadJob?.isActive == true

    fun requestInstall(app: CatalogApp) {
        if (isDownloading) {
            onMessage("Another download is already in progress.")
            return
        }
        if (!canInstallPackages()) {
            pendingPackage = app.packageName
            requestInstallPermission()
            onMessage("Allow Astra to install unknown apps, then come back.")
            return
        }
        startDownload(app)
    }

    fun enqueueUpdates(packageNames: List<String>) {
        if (packageNames.isEmpty()) return
        pendingUpdateQueue.clear()
        packageNames.forEach { pendingUpdateQueue.addLast(it) }
        if (!isDownloading) {
            advanceUpdateQueueIfReady()
        }
    }

    fun onResumed() {
        resumePendingInstallIfAllowed()
        advanceUpdateQueueIfReady()
    }

    fun cancelDownload(packageName: String) {
        if (pendingPackage == packageName) {
            pendingPackage = null
        }
        if (activePackage == packageName) {
            downloadJob?.cancel()
            downloadJob = null
            activePackage = null
            // Cancelling an active download stops any remaining "Update All" batch so
            // another app does not unexpectedly start downloading right after cancel.
            pendingUpdateQueue.clear()
            onDownloadStateChanged(packageName, null)
        }
    }

    private fun startDownload(app: CatalogApp) {
        activePackage = app.packageName
        onDownloadStateChanged(app.packageName, DownloadState.InProgress(0f, 0L, 0L))
        downloadJob = scope.launch {
            var shouldAdvanceOnFailure = false
            try {
                val installError = downloadAndInstall(app) { progress, downloaded, total ->
                    onDownloadStateChanged(
                        app.packageName,
                        DownloadState.InProgress(progress, downloaded, total),
                    )
                }
                if (installError == null) {
                    onDownloadStateChanged(app.packageName, null)
                } else {
                    onDownloadStateChanged(app.packageName, DownloadState.Failed(installError))
                    shouldAdvanceOnFailure = true
                }
            } catch (e: CancellationException) {
                onDownloadStateChanged(app.packageName, null)
                throw e
            } catch (e: Exception) {
                onDownloadStateChanged(
                    app.packageName,
                    DownloadState.Failed(e.message ?: "Download failed."),
                )
                shouldAdvanceOnFailure = true
            } finally {
                if (activePackage == app.packageName) {
                    activePackage = null
                }
                downloadJob = null
                if (shouldAdvanceOnFailure) {
                    advanceUpdateQueueIfReady()
                }
            }
        }
    }

    private fun resumePendingInstallIfAllowed() {
        val packageName = pendingPackage ?: return
        if (!canInstallPackages()) return

        pendingPackage = null
        val app = findApp(packageName) ?: return
        if (isDownloading) {
            onMessage("Another download is already in progress.")
            return
        }
        startDownload(app)
    }

    private fun advanceUpdateQueueIfReady() {
        if (pendingPackage != null || isDownloading) return
        while (pendingUpdateQueue.isNotEmpty()) {
            val nextPkg = pendingUpdateQueue.removeFirst()
            val app = findApp(nextPkg) ?: continue
            if (isUpdateAvailable(app)) {
                requestInstall(app)
                return
            }
        }
    }
}
