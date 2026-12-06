package com.outliers.multitools.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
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

object PrexzyApiClient {
    const val BASE_URL = "https://prexzyapis.com"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun buildUrl(path: String, queryParams: Map<String, String>): String {
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        val base = "$BASE_URL$cleanPath".toHttpUrlOrNull() ?: return "$BASE_URL$cleanPath"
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

        // Direct image/audio stream endpoints can be handed straight to Coil / MediaPlayer
        // while we still inspect whether they return a JSON wrapper or binary stream.
        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "*/*")
                .header("User-Agent", "MultiTools-Android/1.0")

            if (method.equals("POST", ignoreCase = true)) {
                val bodyJson = JSONObject()
                params.forEach { (k, v) ->
                    if (k.isNotBlank()) bodyJson.put(k.trim(), v)
                }
                reqBuilder.post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            } else {
                reqBuilder.get()
            }

            client.newCall(reqBuilder.build()).execute().use { res ->
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                val cType = (res.header("Content-Type") ?: "").lowercase()

                if (!res.isSuccessful) {
                    val errTxt = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                    return@withContext ApiCallResult(
                        ok = false,
                        statusCode = res.code,
                        latencyMs = ms,
                        finalUrl = url,
                        contentType = cType,
                        errorMessage = if (errTxt.isNotBlank()) {
                            "HTTP ${res.code} · ${errTxt.take(180)}"
                        } else {
                            "HTTP ${res.code}"
                        }
                    )
                }

                // Binary image or audio stream: pass URL directly to Coil / MediaPlayer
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

                val formatted = parsedJson?.toString(2) ?: bodyString

                ApiCallResult(
                    ok = true,
                    statusCode = res.code,
                    latencyMs = ms,
                    finalUrl = url,
                    contentType = cType,
                    rawText = formatted,
                    json = parsedJson,
                    mediaUrl = nestedMedia
                )
            }
        } catch (e: Exception) {
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            ApiCallResult(
                ok = false,
                statusCode = 0,
                latencyMs = ms,
                finalUrl = url,
                contentType = "",
                errorMessage = e.localizedMessage ?: "Network error"
            )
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
