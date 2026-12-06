package com.outliers.multitools.network

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.outliers.multitools.BuildConfig
import com.outliers.multitools.MainActivity
import com.outliers.multitools.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

data class ReleaseUpdateInfo(
    val latestVersion: String,
    val latestTag: String,
    val currentVersion: String,
    val apkDownloadUrl: String,
    val releasePageUrl: String,
    val releaseNotes: String,
    val apkSizeBytes: Long = 0L
)

sealed interface UpdateGateState {
    data object Checking : UpdateGateState
    data object UpToDate : UpdateGateState
    data class UpdateRequired(val info: ReleaseUpdateInfo) : UpdateGateState
    data class CheckFailed(val message: String) : UpdateGateState
}

object AppUpdateManager {

    private const val GITHUB_OWNER = "darzanmods-commits"
    private const val GITHUB_REPO = "OUTLIERS"
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=8"
    private const val LATEST_WEB_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    private const val PREFS_NAME = "multitools_update_gate"
    private const val KEY_LOCKED_VERSION = "locked_version"
    private const val KEY_LOCKED_TAG = "locked_tag"
    private const val KEY_LOCKED_APK_URL = "locked_apk_url"
    private const val KEY_LOCKED_PAGE_URL = "locked_page_url"
    private const val KEY_LOCKED_NOTES = "locked_notes"
    private const val KEY_LOCKED_SIZE = "locked_size"
    private const val KEY_NOTIFIED_TAG = "notified_tag"

    private const val NOTIF_CHANNEL_ID = "multitools_mandatory_update"
    private const val NOTIF_ID = 2026

    private val checkClient: OkHttpClient = MultiToolsGateway.httpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient: OkHttpClient = MultiToolsGateway.httpClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val downloadClient: OkHttpClient = MultiToolsGateway.httpClient.newBuilder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .trim()
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = normalizeVersion(raw)
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(".")
            .mapNotNull { part ->
                part.filter { it.isDigit() }.toIntOrNull()
            }
    }

    fun compareVersions(remoteVersion: String, localVersion: String): Int {
        val r = parseVersionParts(remoteVersion)
        val l = parseVersionParts(localVersion)
        if (r.isEmpty()) return 0
        val maxLen = maxOf(r.size, l.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    private fun buildDeterministicApkUrl(tag: String): String {
        val suffix = if (BuildConfig.DEBUG) "Debug" else "Release-Signed"
        return "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/download/$tag/MultiTools-$tag-$suffix.apk"
    }

    private fun buildReleasePageUrl(tag: String): String {
        return "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/tag/$tag"
    }

    fun getPersistedLockIfAny(context: Context): UpdateGateState.UpdateRequired? {
        val localVersion = normalizeVersion(BuildConfig.VERSION_NAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedVersion = prefs.getString(KEY_LOCKED_VERSION, null)
        val savedTag = prefs.getString(KEY_LOCKED_TAG, null)
        if (!savedVersion.isNullOrBlank() && !savedTag.isNullOrBlank() &&
            compareVersions(savedVersion, localVersion) > 0
        ) {
            return UpdateGateState.UpdateRequired(
                ReleaseUpdateInfo(
                    latestVersion = savedVersion,
                    latestTag = savedTag,
                    currentVersion = localVersion,
                    apkDownloadUrl = prefs.getString(KEY_LOCKED_APK_URL, null)
                        ?: buildDeterministicApkUrl(savedTag),
                    releasePageUrl = prefs.getString(KEY_LOCKED_PAGE_URL, null)
                        ?: buildReleasePageUrl(savedTag),
                    releaseNotes = prefs.getString(KEY_LOCKED_NOTES, "").orEmpty(),
                    apkSizeBytes = prefs.getLong(KEY_LOCKED_SIZE, 0L)
                )
            )
        }
        return null
    }

    suspend fun checkForUpdate(context: Context): UpdateGateState = withContext(Dispatchers.IO) {
        val localVersion = normalizeVersion(BuildConfig.VERSION_NAME)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val remoteCandidate = fetchViaReleasesApi(localVersion)
            ?: fetchViaRedirectHeader(localVersion)

        if (remoteCandidate != null) {
            if (compareVersions(remoteCandidate.latestVersion, localVersion) > 0) {
                prefs.edit()
                    .putString(KEY_LOCKED_VERSION, remoteCandidate.latestVersion)
                    .putString(KEY_LOCKED_TAG, remoteCandidate.latestTag)
                    .putString(KEY_LOCKED_APK_URL, remoteCandidate.apkDownloadUrl)
                    .putString(KEY_LOCKED_PAGE_URL, remoteCandidate.releasePageUrl)
                    .putString(KEY_LOCKED_NOTES, remoteCandidate.releaseNotes)
                    .putLong(KEY_LOCKED_SIZE, remoteCandidate.apkSizeBytes)
                    .apply()

                val lastNotified = prefs.getString(KEY_NOTIFIED_TAG, null)
                if (lastNotified != remoteCandidate.latestTag) {
                    postSystemUpdateNotification(context, remoteCandidate)
                    prefs.edit().putString(KEY_NOTIFIED_TAG, remoteCandidate.latestTag).apply()
                }

                return@withContext UpdateGateState.UpdateRequired(remoteCandidate)
            } else {
                // App is on the latest (or newer) build — clear any prior lock and old APK cache
                prefs.edit()
                    .remove(KEY_LOCKED_VERSION)
                    .remove(KEY_LOCKED_TAG)
                    .remove(KEY_LOCKED_APK_URL)
                    .remove(KEY_LOCKED_PAGE_URL)
                    .remove(KEY_LOCKED_NOTES)
                    .remove(KEY_LOCKED_SIZE)
                    .apply()
                cleanupOldApks(context)
                return@withContext UpdateGateState.UpToDate
            }
        }

        // Network unavailable — enforce persisted lock if a newer version was already discovered
        val savedVersion = prefs.getString(KEY_LOCKED_VERSION, null)
        val savedTag = prefs.getString(KEY_LOCKED_TAG, null)
        if (!savedVersion.isNullOrBlank() && !savedTag.isNullOrBlank() &&
            compareVersions(savedVersion, localVersion) > 0
        ) {
            val savedInfo = ReleaseUpdateInfo(
                latestVersion = savedVersion,
                latestTag = savedTag,
                currentVersion = localVersion,
                apkDownloadUrl = prefs.getString(KEY_LOCKED_APK_URL, null)
                    ?: buildDeterministicApkUrl(savedTag),
                releasePageUrl = prefs.getString(KEY_LOCKED_PAGE_URL, null)
                    ?: buildReleasePageUrl(savedTag),
                releaseNotes = prefs.getString(KEY_LOCKED_NOTES, "").orEmpty(),
                apkSizeBytes = prefs.getLong(KEY_LOCKED_SIZE, 0L)
            )
            return@withContext UpdateGateState.UpdateRequired(savedInfo)
        }

        UpdateGateState.CheckFailed(
            "Tidak dapat memeriksa pembaruan aplikasi. Pastikan koneksi internet aktif lalu coba lagi."
        )
    }

    private fun fetchViaReleasesApi(localVersion: String): ReleaseUpdateInfo? {
        return runCatching {
            val req = Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("Cache-Control", "no-cache")
                .header("Pragma", "no-cache")
                .header("User-Agent", "MultiTools-Android/$localVersion")
                .build()

            checkClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val raw = res.body?.string().orEmpty()
                if (raw.isBlank()) return@use null
                val arr = JSONArray(raw)

                var bestObj: JSONObject? = null
                var bestVer = ""

                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
                        continue
                    }
                    val tag = obj.optString("tag_name", "").trim()
                    val norm = normalizeVersion(tag)
                    if (parseVersionParts(norm).isEmpty()) continue
                    if (bestObj == null || compareVersions(norm, bestVer) > 0) {
                        bestObj = obj
                        bestVer = norm
                    }
                }

                val chosen = bestObj ?: return@use null
                val tag = chosen.optString("tag_name", "v$bestVer").trim()
                val pageUrl = chosen.optString("html_url", "").ifBlank { buildReleasePageUrl(tag) }
                val rawNotes = chosen.optString("body", "").trim()
                val cleanNotes = sanitizeReleaseNotes(rawNotes)

                var matchedUrl: String? = null
                var matchedSize = 0L
                val assets = chosen.optJSONArray("assets")
                if (assets != null) {
                    val wantDebug = BuildConfig.DEBUG
                    for (j in 0 until assets.length()) {
                        val a = assets.optJSONObject(j) ?: continue
                        val name = a.optString("name", "")
                        val state = a.optString("state", "uploaded")
                        val dlUrl = a.optString("browser_download_url", "")
                        if (!name.endsWith(".apk", ignoreCase = true) || dlUrl.isBlank()) continue
                        if (!state.equals("uploaded", ignoreCase = true)) continue

                        val isDebugAsset = name.contains("debug", ignoreCase = true)
                        if (wantDebug && isDebugAsset) {
                            matchedUrl = dlUrl
                            matchedSize = a.optLong("size", 0L)
                            break
                        } else if (!wantDebug && !isDebugAsset) {
                            matchedUrl = dlUrl
                            matchedSize = a.optLong("size", 0L)
                            break
                        }
                    }
                }

                ReleaseUpdateInfo(
                    latestVersion = bestVer,
                    latestTag = tag,
                    currentVersion = localVersion,
                    apkDownloadUrl = matchedUrl ?: buildDeterministicApkUrl(tag),
                    releasePageUrl = pageUrl,
                    releaseNotes = cleanNotes,
                    apkSizeBytes = matchedSize
                )
            }
        }.getOrNull()
    }

    private fun fetchViaRedirectHeader(localVersion: String): ReleaseUpdateInfo? {
        return runCatching {
            val req = Request.Builder()
                .url(LATEST_WEB_URL)
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "MultiTools-Android/$localVersion")
                .build()

            noRedirectClient.newCall(req).execute().use { res ->
                val location = res.header("Location").orEmpty()
                val marker = "/releases/tag/"
                val idx = location.indexOf(marker)
                if (idx < 0) return@use null
                val tag = location.substring(idx + marker.length)
                    .substringBefore("?")
                    .substringBefore("#")
                    .trim()
                val norm = normalizeVersion(tag)
                if (parseVersionParts(norm).isEmpty()) return@use null

                ReleaseUpdateInfo(
                    latestVersion = norm,
                    latestTag = tag,
                    currentVersion = localVersion,
                    apkDownloadUrl = buildDeterministicApkUrl(tag),
                    releasePageUrl = buildReleasePageUrl(tag),
                    releaseNotes = "",
                    apkSizeBytes = 0L
                )
            }
        }.getOrNull()
    }

    private fun sanitizeReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        return MultiToolsGateway.sanitizeText(raw)
            .lines()
            .map { line ->
                line.trim()
                    .removePrefix("### ")
                    .removePrefix("## ")
                    .removePrefix("# ")
                    .replace("**", "")
                    .replace("`", "")
            }
            .filter { it.isNotBlank() }
            .take(5)
            .joinToString("\n")
    }

    fun getCachedApkIfReady(context: Context, info: ReleaseUpdateInfo): File? {
        val dir = File(context.cacheDir, "updates")
        val target = File(dir, "MultiTools-${info.latestTag}.apk")
        if (!isValidApkFile(target)) return null
        if (info.apkSizeBytes > 0L && target.length() != info.apkSizeBytes) return null
        return target
    }

    suspend fun downloadUpdateApk(
        context: Context,
        info: ReleaseUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updateDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updateDir, "MultiTools-${info.latestTag}.apk")

            if (isValidApkFile(targetFile) &&
                (info.apkSizeBytes <= 0L || targetFile.length() == info.apkSizeBytes)
            ) {
                val len = targetFile.length()
                withContext(Dispatchers.Main) { onProgress(len, len) }
                return@runCatching targetFile
            }

            val partFile = File(updateDir, "MultiTools-${info.latestTag}.apk.part")
            if (partFile.exists()) partFile.delete()

            val req = Request.Builder()
                .url(info.apkDownloadUrl)
                .header("Accept", "application/octet-stream,*/*")
                .header("User-Agent", "MultiTools-Android/${info.currentVersion}")
                .build()

            downloadClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    throw IllegalStateException("Gagal mengunduh pembaruan (HTTP ${res.code})")
                }
                val body = res.body ?: throw IllegalStateException("File pembaruan kosong")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes

                var downloaded = 0L
                var lastEmitMs = 0L
                val buf = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 65L) {
                                lastEmitMs = now
                                val snapDown = downloaded
                                withContext(Dispatchers.Main) {
                                    onProgress(snapDown, totalBytes)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkFile(partFile)) {
                    partFile.delete()
                    throw IllegalStateException("Paket APK pembaruan tidak valid atau belum selesai diunggah")
                }

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                val finalLen = targetFile.length()
                withContext(Dispatchers.Main) {
                    onProgress(finalLen, finalLen)
                }

                // Best-effort mirror into user's public Downloads folder for convenience
                mirrorApkToDownloads(context, targetFile, "MultiTools-${info.latestTag}.apk")

                targetFile
            }
        }
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < 500_000L) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val b0 = raf.read()
                val b1 = raf.read()
                val b2 = raf.read()
                val b3 = raf.read()
                b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04
            }
        }.getOrDefault(false)
    }

    private fun mirrorApkToDownloads(context: Context, apkFile: File, displayName: String) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
                resolver.openOutputStream(uri)?.use { out ->
                    apkFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        }
    }

    private fun cleanupOldApks(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "updates")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SECURITY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun openBrowserDownload(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun postSystemUpdateNotification(context: Context, info: ReleaseUpdateInfo) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    NOTIF_CHANNEL_ID,
                    "Pembaruan Aplikasi",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi pembaruan wajib Multi Tools"
                }
                mgr?.createNotificationChannel(channel)
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            val pendingIntent = PendingIntent.getActivity(context, 0, tapIntent, pendingFlags)

            val notification = NotificationCompat.Builder(context, NOTIF_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Pembaruan Wajib Tersedia (${info.latestTag})")
                .setContentText("Unduh Multi Tools ${info.latestTag} untuk dapat masuk ke aplikasi.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
        }
    }
}
