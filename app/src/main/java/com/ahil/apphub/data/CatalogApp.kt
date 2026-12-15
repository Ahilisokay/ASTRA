package com.ahil.apphub.data

/** A single entry from the remote catalog. */
data class CatalogApp(
    val packageName: String,
    val name: String,
    val tagline: String,
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val iconUrl: String? = null,
    val repo: String = "",
)

/** What PackageManager reports for an app that is currently installed. */
data class InstalledApp(
    val versionCode: Long,
    val versionName: String,
)

sealed interface InstallStatus {
    data object NotInstalled : InstallStatus

    data class UpdateAvailable(
        val installedVersionCode: Long,
        val installedVersionName: String,
    ) : InstallStatus

    data class UpToDate(
        val installedVersionName: String,
    ) : InstallStatus
}

fun installStatusFor(app: CatalogApp, installed: InstalledApp?): InstallStatus = when {
    installed == null -> InstallStatus.NotInstalled
    installed.versionCode < app.versionCode -> InstallStatus.UpdateAvailable(
        installedVersionCode = installed.versionCode,
        installedVersionName = installed.versionName,
    )
    else -> InstallStatus.UpToDate(installedVersionName = installed.versionName)
}

sealed interface DownloadState {
    data class InProgress(
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : DownloadState

    data class Failed(val message: String) : DownloadState
}
