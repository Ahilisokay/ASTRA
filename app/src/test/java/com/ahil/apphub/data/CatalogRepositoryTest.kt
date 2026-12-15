package com.ahil.apphub.data

import com.ahil.apphub.data.CatalogRepository.CatalogEntry
import com.ahil.apphub.data.CatalogRepository.ReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogRepositoryTest {

    // --- apps.json parsing ---------------------------------------------------

    @Test
    fun parseCatalog_readsPackageNameNameTaglineAndRepo() {
        val body = """
            {
              "apps": [
                {
                  "packageName": "com.ahil.apphub",
                  "name": "Astra",
                  "tagline": "App hub & updater",
                  "repo": "Ahilisokay/ASTRA"
                },
                {
                  "packageName": "com.ahil.dailypunch",
                  "name": "Daily Punch",
                  "tagline": "Track your day",
                  "repo": "Ahilisokay/Daily-Punch"
                }
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf(
                CatalogEntry(
                    packageName = "com.ahil.apphub",
                    name = "Astra",
                    tagline = "App hub & updater",
                    repo = "Ahilisokay/ASTRA",
                ),
                CatalogEntry(
                    packageName = "com.ahil.dailypunch",
                    name = "Daily Punch",
                    tagline = "Track your day",
                    repo = "Ahilisokay/Daily-Punch",
                ),
            ),
            CatalogRepository.parseCatalog(body),
        )
    }

    @Test
    fun parseCatalog_skipsEntriesWithoutPackageOrRepo() {
        val body = """
            {
              "apps": [
                { "packageName": "com.ahil.apphub", "repo": "Ahilisokay/ASTRA" },
                { "name": "No package", "repo": "Ahilisokay/Other" },
                { "packageName": "com.ahil.norepo", "name": "No repo" },
                "not an object"
              ]
            }
        """.trimIndent()

        val entries = CatalogRepository.parseCatalog(body)

        assertEquals(1, entries.size)
        assertEquals("com.ahil.apphub", entries.single().packageName)
    }

    @Test
    fun parseCatalog_fallsBackToPackageNameForBlankName() {
        val body = """{ "apps": [ { "packageName": "com.ahil.apphub", "repo": "Ahilisokay/ASTRA" } ] }"""

        assertEquals("com.ahil.apphub", CatalogRepository.parseCatalog(body).single().name)
    }

    // --- release tag parsing -------------------------------------------------

    @Test
    fun parseReleaseTag_withVersionCodeSuffix() {
        assertEquals("1.1.0" to 2L, CatalogRepository.parseReleaseTag("v1.1.0+2"))
    }

    @Test
    fun parseReleaseTag_withoutSuffixDefaultsToVersionCodeOne() {
        assertEquals("1.0.0" to 1L, CatalogRepository.parseReleaseTag("v1.0.0"))
    }

    @Test
    fun parseReleaseTag_withoutLeadingV() {
        assertEquals("2.3.4" to 7L, CatalogRepository.parseReleaseTag("2.3.4+7"))
    }

    @Test
    fun parseReleaseTag_ignoresNonNumericSuffix() {
        assertEquals("1.1.0+beta" to 1L, CatalogRepository.parseReleaseTag("v1.1.0+beta"))
    }

    // --- GitHub release parsing ----------------------------------------------

    @Test
    fun parseLatestRelease_picksFirstApkAssetCaseInsensitively() {
        val body = """
            {
              "tag_name": "v1.1.0+2",
              "assets": [
                { "name": "notes.txt", "browser_download_url": "https://example.com/notes.txt" },
                { "name": "Astra.APK", "browser_download_url": "https://example.com/astra.apk" },
                { "name": "other.apk", "browser_download_url": "https://example.com/other.apk" }
              ]
            }
        """.trimIndent()

        assertEquals(
            ReleaseInfo(
                versionName = "1.1.0",
                versionCode = 2,
                apkUrl = "https://example.com/astra.apk",
            ),
            CatalogRepository.parseLatestRelease(body),
        )
    }

    @Test
    fun parseLatestRelease_returnsNullWithoutApkAsset() {
        val body = """
            {
              "tag_name": "v1.0.0",
              "assets": [
                { "name": "source.zip", "browser_download_url": "https://example.com/source.zip" }
              ]
            }
        """.trimIndent()

        assertNull(CatalogRepository.parseLatestRelease(body))
    }

    @Test
    fun parseLatestRelease_returnsNullWithoutTag() {
        val body = """
            {
              "assets": [
                { "name": "app.apk", "browser_download_url": "https://example.com/app.apk" }
              ]
            }
        """.trimIndent()

        assertNull(CatalogRepository.parseLatestRelease(body))
    }
}
