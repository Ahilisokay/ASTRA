package com.ahil.apphub.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class ApkDownloaderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun isValidPackageName_acceptsStandardApplicationIds() {
        assertTrue(ApkDownloader.isValidPackageName("com.ahil.apphub"))
        assertTrue(ApkDownloader.isValidPackageName("com.ahil.daily_punch"))
        assertTrue(ApkDownloader.isValidPackageName("org.example.app2"))
    }

    @Test
    fun isValidPackageName_rejectsMalformedAndTraversalInputs() {
        val invalidInputs = listOf(
            "",
            "   ",
            "apphub",
            "com.",
            ".com.app",
            "com..app",
            "1com.ahil.apphub",
            "com.1ahil.apphub",
            "com.ahil.app-hub",
            "com.ahil.app hub",
            "../evil",
            "../../com.evil.app",
            "com.ahil.apphub/../../evil",
            "..\\evil",
            "com.ahil.apphub\\..\\evil",
            "/data/local/tmp/evil",
        )
        for (input in invalidInputs) {
            assertFalse("Expected invalid package name: $input", ApkDownloader.isValidPackageName(input))
        }
    }

    @Test
    fun resolveApkTargetFile_staysInsideDownloadsDirectoryForValidPackage() {
        val downloadsDir = tempFolder.newFolder("downloads")
        val target = ApkDownloader.resolveApkTargetFile(
            downloadDir = downloadsDir,
            packageName = "com.ahil.apphub",
            versionCode = 5L,
        )

        assertEquals(downloadsDir.canonicalFile, target.parentFile)
        assertEquals("com.ahil.apphub-5.apk", target.name)
    }

    @Test(expected = IOException::class)
    fun resolveApkTargetFile_rejectsPathTraversalForwardSlash() {
        val downloadsDir = tempFolder.newFolder("downloads")
        ApkDownloader.resolveApkTargetFile(
            downloadDir = downloadsDir,
            packageName = "../../outside",
            versionCode = 1L,
        )
    }

    @Test(expected = IOException::class)
    fun resolveApkTargetFile_rejectsPathTraversalBackslash() {
        val downloadsDir = tempFolder.newFolder("downloads")
        ApkDownloader.resolveApkTargetFile(
            downloadDir = downloadsDir,
            packageName = "..\\..\\outside",
            versionCode = 1L,
        )
    }

    @Test(expected = IOException::class)
    fun resolveApkTargetFile_rejectsNestedTraversalAfterValidPrefix() {
        val downloadsDir = tempFolder.newFolder("downloads")
        ApkDownloader.resolveApkTargetFile(
            downloadDir = downloadsDir,
            packageName = "com.ahil.apphub/../../../outside",
            versionCode = 1L,
        )
    }

    @Test
    fun cleanupOldApksForPackage_deletesOnlyOlderVersionsOfSamePackage() {
        val downloadsDir = tempFolder.newFolder("downloads")
        val oldV1 = java.io.File(downloadsDir, "com.ahil.apphub-1.apk").apply { writeText("old1") }
        val oldV4 = java.io.File(downloadsDir, "com.ahil.apphub-4.apk").apply { writeText("old4") }
        val currentV5 = java.io.File(downloadsDir, "com.ahil.apphub-5.apk").apply { writeText("new5") }
        val otherApp = java.io.File(downloadsDir, "com.ahil.dailypunch-2.apk").apply { writeText("other") }
        val prefixSimilar = java.io.File(downloadsDir, "com.ahil.apphub.pro-1.apk").apply { writeText("pro") }

        ApkDownloader.cleanupOldApksForPackage(
            downloadDir = downloadsDir,
            packageName = "com.ahil.apphub",
            keepFileName = currentV5.name,
        )

        assertFalse(oldV1.exists())
        assertFalse(oldV4.exists())
        assertTrue(currentV5.exists())
        assertTrue(otherApp.exists())
        assertTrue(prefixSimilar.exists())
    }
}
