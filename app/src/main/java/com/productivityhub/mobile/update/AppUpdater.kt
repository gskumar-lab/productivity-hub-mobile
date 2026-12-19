package com.productivityhub.mobile.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateState {
    data class Idle(val currentVersion: String) : UpdateState()
    data object Checking : UpdateState()
    data class UpToDate(val currentVersion: String) : UpdateState()
    data class Available(
        val latestVersion: String,
        val downloadUrl: String,
        val releaseNotes: String,
    ) : UpdateState()
    data class Downloading(val latestVersion: String, val progressPercent: Int) : UpdateState()
    data class ReadyToInstall(val latestVersion: String, val apkFile: File) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

object AppUpdater {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/gskumar-lab/productivity-hub-mobile/releases/latest"

    fun checkLatestRelease(currentVersion: String): UpdateState {
        return try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ProductivityHubMobile/$currentVersion")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return UpdateState.Error("GitHub API returned HTTP $code")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val tagName = json.optString("tag_name").removePrefix("v").trim()
            if (tagName.isEmpty()) {
                return UpdateState.Error("No release tag found")
            }
            if (compareVersions(tagName, currentVersion) <= 0) {
                return UpdateState.UpToDate(currentVersion)
            }

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
            }
            if (apkUrl.isEmpty()) {
                return UpdateState.Error("Release v$tagName has no APK asset")
            }

            UpdateState.Available(
                latestVersion = tagName,
                downloadUrl = apkUrl,
                releaseNotes = json.optString("body").trim(),
            )
        } catch (e: Exception) {
            UpdateState.Error(e.message ?: "Update check failed")
        }
    }

    fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (Int) -> Unit,
    ): File {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, "productivity-hub-mobile-update.apk")
        if (targetFile.exists()) targetFile.delete()

        val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val totalBytes = conn.contentLengthLong
        conn.inputStream.use { input ->
            targetFile.outputStream().use { output ->
                val buf = ByteArray(8 * 1024)
                var downloaded = 0L
                var lastPct = -1
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    output.write(buf, 0, read)
                    downloaded += read
                    if (totalBytes > 0) {
                        val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                        if (pct != lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                }
            }
        }
        return targetFile
    }

    fun launchInstaller(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }

    fun compareVersions(a: String, b: String): Int {
        val partsA = a.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val partsB = b.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
