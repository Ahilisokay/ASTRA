package com.ahil.apphub.ui

import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.DownloadState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class AppHubViewModelTest {

    private fun app(pkg: String, versionCode: Long = 2L) = CatalogApp(
        packageName = pkg,
        name = pkg,
        tagline = "",
        versionCode = versionCode,
        versionName = "1.$versionCode",
        apkUrl = "https://example.com/$pkg.apk",
    )

    @Test
    fun enqueueUpdates_advancesToNextAppWhenDownloadFails() = runBlocking {
        val apps = listOf(app("com.example.one"), app("com.example.two"), app("com.example.three"))
        val states = mutableMapOf<String, DownloadState?>()
        val attempted = mutableListOf<String>()
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())

        val coordinator = UpdateQueueCoordinator(
            scope = scope,
            findApp = { pkg -> apps.firstOrNull { it.packageName == pkg } },
            isUpdateAvailable = { true },
            onDownloadStateChanged = { pkg, state -> states[pkg] = state },
            onMessage = {},
            canInstallPackages = { true },
            requestInstallPermission = {},
            downloadAndInstall = { item, _ ->
                attempted += item.packageName
                if (item.packageName == "com.example.one") {
                    throw IOException("Network timeout")
                }
                null
            },
        )

        coordinator.enqueueUpdates(apps.map { it.packageName })

        assertEquals(listOf("com.example.one", "com.example.two"), attempted)
        assertEquals(DownloadState.Failed("Network timeout"), states["com.example.one"])
        assertNull(states["com.example.two"])

        // When user returns from installing app two, app three starts.
        coordinator.onResumed()
        assertEquals(listOf("com.example.one", "com.example.two", "com.example.three"), attempted)
        scope.cancel()
    }

    @Test
    fun enqueueUpdates_advancesWhenInstallerLaunchFails() = runBlocking {
        val apps = listOf(app("com.example.one"), app("com.example.two"))
        val states = mutableMapOf<String, DownloadState?>()
        val attempted = mutableListOf<String>()
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())

        val coordinator = UpdateQueueCoordinator(
            scope = scope,
            findApp = { pkg -> apps.firstOrNull { it.packageName == pkg } },
            isUpdateAvailable = { true },
            onDownloadStateChanged = { pkg, state -> states[pkg] = state },
            onMessage = {},
            canInstallPackages = { true },
            requestInstallPermission = {},
            downloadAndInstall = { item, _ ->
                attempted += item.packageName
                if (item.packageName == "com.example.one") {
                    "Could not open the package installer."
                } else {
                    null
                }
            },
        )

        coordinator.enqueueUpdates(apps.map { it.packageName })

        assertEquals(listOf("com.example.one", "com.example.two"), attempted)
        assertEquals(
            DownloadState.Failed("Could not open the package installer."),
            states["com.example.one"],
        )
        assertNull(states["com.example.two"])
        scope.cancel()
    }

    @Test
    fun cancelDownload_resetsStateAndClearsRemainingQueue() = runBlocking {
        val apps = listOf(app("com.example.one"), app("com.example.two"))
        val states = mutableMapOf<String, DownloadState?>()
        val attempted = mutableListOf<String>()
        val gate = CompletableDeferred<Unit>()
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())

        val coordinator = UpdateQueueCoordinator(
            scope = scope,
            findApp = { pkg -> apps.firstOrNull { it.packageName == pkg } },
            isUpdateAvailable = { true },
            onDownloadStateChanged = { pkg, state -> states[pkg] = state },
            onMessage = {},
            canInstallPackages = { true },
            requestInstallPermission = {},
            downloadAndInstall = { item, _ ->
                attempted += item.packageName
                gate.await()
                null
            },
        )

        coordinator.enqueueUpdates(apps.map { it.packageName })
        assertTrue(coordinator.isDownloading)
        assertEquals(listOf("com.example.one"), attempted)

        coordinator.cancelDownload("com.example.one")

        assertFalse(coordinator.isDownloading)
        assertNull(states["com.example.one"])
        // Remaining queue was cleared, so resuming should not start app two.
        coordinator.onResumed()
        assertEquals(listOf("com.example.one"), attempted)
        scope.cancel()
    }
}
