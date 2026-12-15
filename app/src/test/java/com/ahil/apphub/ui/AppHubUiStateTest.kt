package com.ahil.apphub.ui

import com.ahil.apphub.data.CatalogApp
import com.ahil.apphub.data.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppHubUiStateTest {

    private fun catalogEntry(versionCode: Long) = CatalogApp(
        packageName = "com.ahil.apphub",
        name = "Astra",
        tagline = "App hub & updater",
        versionCode = versionCode,
        versionName = "1.$versionCode",
        apkUrl = "https://example.com/astra.apk",
    )

    @Test
    fun storeUpdate_appearsWhenCatalogIsNewer() {
        val entry = catalogEntry(versionCode = 2)
        val state = AppHubUiState(
            selfEntry = entry,
            selfInstalled = InstalledApp(versionCode = 1, versionName = "1.0"),
        )

        assertEquals(entry, state.storeUpdate)
    }

    @Test
    fun storeUpdate_hiddenWhenVersionsMatch() {
        val state = AppHubUiState(
            selfEntry = catalogEntry(versionCode = 1),
            selfInstalled = InstalledApp(versionCode = 1, versionName = "1.0"),
        )

        assertNull(state.storeUpdate)
    }

    @Test
    fun storeUpdate_hiddenWhenInstalledIsNewer() {
        val state = AppHubUiState(
            selfEntry = catalogEntry(versionCode = 1),
            selfInstalled = InstalledApp(versionCode = 2, versionName = "2.0"),
        )

        assertNull(state.storeUpdate)
    }

    @Test
    fun storeUpdate_hiddenWithoutSelfEntry() {
        val state = AppHubUiState(
            selfInstalled = InstalledApp(versionCode = 1, versionName = "1.0"),
        )

        assertNull(state.storeUpdate)
    }

    @Test
    fun storeUpdate_hiddenWhenInstalledVersionUnknown() {
        val state = AppHubUiState(selfEntry = catalogEntry(versionCode = 2))

        assertNull(state.storeUpdate)
    }
}
