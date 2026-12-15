package com.ahil.apphub.download

import android.content.Context
import android.os.SystemClock
import com.ahil.apphub.data.CatalogApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Streams an APK into `cache/downloads` while reporting throttled progress. */
object ApkDownloader {

    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val BUFFER_SIZE = 64 * 1024
    private const val PROGRESS_INTERVAL_MS = 100L

    // Android applicationId: at least two dot-separated segments, each starting with a letter.
    private val PACKAGE_NAME_PATTERN =
        Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")

    internal fun isValidPackageName(packageName: String): Boolean =
        PACKAGE_NAME_PATTERN.matches(packageName)

    internal fun resolveApkTargetFile(
        downloadDir: File,
        packageName: String,
        versionCode: Long,
    ): File {
        if (!isValidPackageName(packageName)) {
            throw IOException("Invalid package name.")
        }
        val canonicalDir = downloadDir.canonicalFile
        val target = File(canonicalDir, "$packageName-$versionCode.apk").canonicalFile
        if (target.parentFile != canonicalDir) {
            throw IOException("Invalid APK download path.")
        }
        return target
    }

    internal fun cleanupOldApksForPackage(
        downloadDir: File,
        packageName: String,
        keepFileName: String,
    ) {
        val files = downloadDir.listFiles() ?: return
        for (file in files) {
            if (file.isFile &&
                file.name.startsWith("$packageName-") &&
                file.name.endsWith(".apk") &&
                file.name != keepFileName
            ) {
                file.delete()
            }
        }
    }

    suspend fun download(
        context: Context,
        app: CatalogApp,
        onProgress: (progress: Float, bytesDownloaded: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val downloadDir = File(context.cacheDir, "downloads").apply { mkdirs() }
        val target = resolveApkTargetFile(downloadDir, app.packageName, app.versionCode)
        if (target.exists() && !target.delete()) {
            throw IOException("Could not clear the previous download.")
        }

        val connection = (URL(app.apkUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "AppHub/1.0 (Android)")
        }

        var completed = false
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("Download failed (HTTP $code).")
            }

            val totalBytes = connection.contentLengthLong
            var downloaded = 0L
            var lastReportAt = 0L

            connection.inputStream.use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = SystemClock.elapsedRealtime()
                        if (now - lastReportAt >= PROGRESS_INTERVAL_MS) {
                            lastReportAt = now
                            onProgress(
                                if (totalBytes > 0) {
                                    (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
                                } else {
                                    0f
                                },
                                downloaded,
                                totalBytes,
                            )
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded == 0L) {
                throw IOException("The downloaded APK is empty.")
            }
            onProgress(1f, downloaded, if (totalBytes > 0) totalBytes else downloaded)
            completed = true
            cleanupOldApksForPackage(downloadDir, app.packageName, target.name)
            target
        } finally {
            connection.disconnect()
            if (!completed) target.delete()
        }
    }
}
