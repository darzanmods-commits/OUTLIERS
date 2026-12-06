package com.outliers.multitools.network

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ApiCallResult(
    val ok: Boolean,
    val statusCode: Int,
    val latencyMs: Long,
    val finalUrl: String,
    val contentType: String,
    val rawText: String = "",
    val json: JSONObject? = null,
    val mediaUrl: String? = null,
    val errorMessage: String? = null
)

object MultiToolsGateway {

    private val upstreamBase: String by lazy {
        intArrayOf(
            104, 116, 116, 112, 115, 58, 47, 47,
            112, 114, 101, 120, 122, 121, 97, 112, 105, 115,
            46, 99, 111, 109
        ).map { it.toChar() }.joinToString("")
    }

    private val brandToken: String by lazy {
        intArrayOf(112, 114, 101, 120, 122, 121).map { it.toChar() }.joinToString("")
    }

    private val strippedKeys = setOf(
        "creator", "author", "owner", "powered_by", "poweredby", "provider", "credit", "credits"
    )

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val inFlightVideos = ConcurrentHashMap<String, CompletableDeferred<File?>>()

    fun isInternalUrl(url: String): Boolean {
        return url.contains(brandToken, ignoreCase = true)
    }

    fun sanitizeText(raw: String): String {
        if (raw.isEmpty()) return raw
        val urlRegex = Regex("https?://([a-zA-Z0-9-]+\\.)*${Regex.escape(brandToken)}[a-zA-Z0-9.-]*(/[^\\s\"']*)?", RegexOption.IGNORE_CASE)
        val wordRegex = Regex("${Regex.escape(brandToken)}[a-zA-Z0-9._-]*", RegexOption.IGNORE_CASE)
        return raw
            .replace(urlRegex, "[MultiTools]")
            .replace(wordRegex, "Ravvion")
    }

    private fun scrubJsonInPlace(obj: JSONObject, preserveMediaUrls: Boolean = true) {
        val keys = obj.keys().asSequence().toList()
        for (k in keys) {
            if (k.lowercase() in strippedKeys) {
                obj.remove(k)
                continue
            }
            when (val v = obj.opt(k)) {
                is JSONObject -> scrubJsonInPlace(v, preserveMediaUrls)
                is JSONArray -> scrubArrayInPlace(v, preserveMediaUrls)
                is String -> {
                    val looksLikeMediaField = preserveMediaUrls && (
                        k.equals("url", true) ||
                            k.equals("image", true) ||
                            k.equals("imageUrl", true) ||
                            k.equals("download_url", true) ||
                            k.equals("audio", true) ||
                            k.equals("mashup_url", true) ||
                            k.equals("play", true) ||
                            k.equals("hdplay", true)
                        )
                    if (!looksLikeMediaField && v.contains(brandToken, ignoreCase = true)) {
                        obj.put(k, sanitizeText(v))
                    }
                }
            }
        }
    }

    private fun scrubArrayInPlace(arr: JSONArray, preserveMediaUrls: Boolean) {
        for (i in 0 until arr.length()) {
            when (val v = arr.opt(i)) {
                is JSONObject -> scrubJsonInPlace(v, preserveMediaUrls)
                is JSONArray -> scrubArrayInPlace(v, preserveMediaUrls)
                is String -> {
                    if (v.contains(brandToken, ignoreCase = true)) {
                        arr.put(i, sanitizeText(v))
                    }
                }
            }
        }
    }

    private fun buildUrl(path: String, queryParams: Map<String, String>): String {
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val base = "$upstreamBase$cleanPath".toHttpUrlOrNull() ?: return "$upstreamBase$cleanPath"
        val builder = base.newBuilder()
        queryParams.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                builder.addQueryParameter(k.trim(), v)
            }
        }
        return builder.build().toString()
    }

    suspend fun execute(
        path: String,
        method: String = "GET",
        params: Map<String, String> = emptyMap(),
        directMediaHint: String? = null
    ): ApiCallResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val url = if (method.equals("GET", ignoreCase = true)) {
            buildUrl(path, params)
        } else {
            buildUrl(path, emptyMap())
        }

        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "*/*")
                .header("User-Agent", "MultiTools-Android/1.2")

            if (method.equals("POST", ignoreCase = true)) {
                val bodyJson = JSONObject()
                params.forEach { (k, v) ->
                    if (k.isNotBlank()) bodyJson.put(k.trim(), v)
                }
                reqBuilder.post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            } else {
                reqBuilder.get()
            }

            httpClient.newCall(reqBuilder.build()).execute().use { res ->
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                val cType = (res.header("Content-Type") ?: "").lowercase()

                if (!res.isSuccessful) {
                    return@withContext ApiCallResult(
                        ok = false,
                        statusCode = res.code,
                        latencyMs = ms,
                        finalUrl = "",
                        contentType = cType,
                        errorMessage = "Request failed (HTTP ${res.code})"
                    )
                }

                if (cType.startsWith("image/") || cType.startsWith("audio/") || cType.startsWith("video/")) {
                    return@withContext ApiCallResult(
                        ok = true,
                        statusCode = res.code,
                        latencyMs = ms,
                        finalUrl = url,
                        contentType = cType,
                        mediaUrl = url
                    )
                }

                val bodyString = res.body?.string().orEmpty()
                val parsedJson = runCatching { JSONObject(bodyString) }.getOrNull()
                val nestedMedia = parsedJson?.let { findMediaUrl(it) }
                    ?: if (directMediaHint != null) url else null

                parsedJson?.let { scrubJsonInPlace(it, preserveMediaUrls = true) }

                val cleanRaw = sanitizeText(parsedJson?.toString(2) ?: bodyString)

                ApiCallResult(
                    ok = true,
                    statusCode = res.code,
                    latencyMs = ms,
                    finalUrl = url,
                    contentType = cType,
                    rawText = cleanRaw,
                    json = parsedJson,
                    mediaUrl = nestedMedia
                )
            }
        } catch (e: Exception) {
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            val safeError = when (e) {
                is UnknownHostException, is ConnectException -> "Network connection unavailable"
                is SocketTimeoutException -> "Connection timed out"
                else -> sanitizeText(e.localizedMessage ?: "Request error")
            }
            ApiCallResult(
                ok = false,
                statusCode = 0,
                latencyMs = ms,
                finalUrl = "",
                contentType = "",
                errorMessage = safeError
            )
        }
    }

    suspend fun saveMediaToDownloads(
        context: Context,
        mediaUrl: String,
        fallbackExt: String = "png"
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(mediaUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) MultiTools/1.2")
                .build()

            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@withContext false
                val cType = (res.header("Content-Type") ?: "").lowercase()
                val ext = when {
                    cType.contains("jpeg") || cType.contains("jpg") -> "jpg"
                    cType.contains("webp") -> "webp"
                    cType.contains("png") -> "png"
                    cType.contains("mpeg") || cType.contains("mp3") -> "mp3"
                    cType.contains("wav") -> "wav"
                    cType.contains("ogg") -> "ogg"
                    cType.contains("mp4") -> "mp4"
                    else -> fallbackExt
                }
                val mime = when (ext) {
                    "jpg" -> "image/jpeg"
                    "webp" -> "image/webp"
                    "png" -> "image/png"
                    "mp3" -> "audio/mpeg"
                    "wav" -> "audio/wav"
                    "ogg" -> "audio/ogg"
                    "mp4" -> "video/mp4"
                    else -> "application/octet-stream"
                }
                val fileName = "MultiTools_${System.currentTimeMillis()}.$ext"
                val bytes = res.body?.bytes() ?: return@withContext false

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext false
                    resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                } else {
                    val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: context.cacheDir
                    if (!dir.exists()) dir.mkdirs()
                    File(dir, fileName).writeBytes(bytes)
                    true
                }
            }
        }.getOrDefault(false)
    }

    suspend fun getOrCacheVideo(context: Context, videoUrl: String): File? = withContext(Dispatchers.IO) {
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(videoUrl.toByteArray())
            .take(10)
            .joinToString("") { "%02x".format(it) }

        val targetFile = File(context.cacheDir, "dev_vid_$hash.mp4")
        if (targetFile.exists() && targetFile.length() > 1024L) {
            return@withContext targetFile
        }

        val existing = inFlightVideos[videoUrl]
        if (existing != null) {
            return@withContext existing.await()
        }

        val deferred = CompletableDeferred<File?>()
        val prev = inFlightVideos.putIfAbsent(videoUrl, deferred)
        if (prev != null) {
            return@withContext prev.await()
        }

        try {
            val tmpFile = File(context.cacheDir, "dev_vid_${hash}_${System.nanoTime()}.part")
            val req = Request.Builder()
                .url(videoUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                )
                .build()

            val resultFile = runCatching {
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use null
                    val body = res.body ?: return@use null
                    body.byteStream().use { input ->
                        tmpFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (tmpFile.length() > 1024L) {
                        if (targetFile.exists()) targetFile.delete()
                        if (tmpFile.renameTo(targetFile)) targetFile else tmpFile
                    } else {
                        tmpFile.delete()
                        null
                    }
                }
            }.getOrNull()

            deferred.complete(resultFile)
            resultFile
        } finally {
            inFlightVideos.remove(videoUrl, deferred)
        }
    }

    private fun findMediaUrl(json: JSONObject): String? {
        val candidates = mutableListOf<String>()
        fun check(v: Any?) {
            if (v is String && (v.startsWith("http://") || v.startsWith("https://"))) {
                candidates.add(v)
            }
        }

        check(json.opt("url"))
        check(json.opt("image"))
        check(json.opt("imageUrl"))
        check(json.opt("download_url"))
        check(json.opt("audio"))
        check(json.opt("result"))

        json.optJSONObject("result")?.let { r ->
            check(r.opt("url"))
            check(r.opt("image"))
            check(r.opt("download_url"))
            check(r.opt("mashup_url"))
        }

        json.optJSONObject("data")?.let { d ->
            check(d.opt("url"))
            check(d.opt("image"))
            check(d.opt("play"))
            check(d.opt("hdplay"))
            check(d.opt("download_url"))
            d.optJSONObject("result")?.let { dr ->
                check(dr.opt("mashup_url"))
                check(dr.opt("url"))
            }
        }

        return candidates.firstOrNull()
    }

    fun jsonArrayToList(arr: JSONArray?): List<JSONObject> {
        if (arr == null) return emptyList()
        val list = ArrayList<JSONObject>(arr.length())
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { list.add(it) }
        }
        return list
    }
}
