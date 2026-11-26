package com.example.data.local

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.OfflineDownloadItem
import com.example.data.model.Video
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

private val Context.utvDataStore: DataStore<Preferences> by preferencesDataStore(name = "utv_prefs")

class LocalPreferencesAndDownloads(private val appContext: Context) {

    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val offlineDownloadsKey = stringPreferencesKey("offline_downloads_json")

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    val darkModeFlow: Flow<Boolean> = appContext.utvDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: true
    }

    val offlineDownloadsFlow: Flow<List<OfflineDownloadItem>> = appContext.utvDataStore.data.map { prefs ->
        parseDownloads(prefs[offlineDownloadsKey] ?: "[]")
    }

    suspend fun setDarkMode(enabled: Boolean) {
        appContext.utvDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun downloadVideoForOffline(
        video: Video,
        onProgress: (Int) -> Unit
    ): Result<OfflineDownloadItem> = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, "offline_videos").apply { mkdirs() }
            val safeId = video.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val targetFile = File(dir, "$safeId.mp4")

            val sourceUrl = video.videoUrl.trim()
            if (sourceUrl.startsWith("http://") || sourceUrl.startsWith("https://")) {
                val request = Request.Builder().url(sourceUrl).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("ডাউনলোড ব্যর্থ হয়েছে (HTTP ${response.code})"))
                    }
                    val body = response.body ?: return@withContext Result.failure(IllegalStateException("ভিডিও ডেটা পাওয়া যায়নি"))
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (totalBytes > 0) {
                                    onProgress(((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100))
                                }
                            }
                        }
                    }
                }
            } else if (sourceUrl.startsWith("content://") || sourceUrl.startsWith("file://")) {
                val uri = Uri.parse(sourceUrl)
                val inputStream = appContext.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(IllegalStateException("স্থানীয় ভিডিও ফাইল পড়া যায়নি"))
                inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                        }
                    }
                }
                onProgress(100)
            } else {
                return@withContext Result.failure(IllegalArgumentException("সঠিক ভিডিও লিংক পাওয়া যায়নি"))
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("ডাউনলোডকৃত ফাইল খালি"))
            }

            val item = OfflineDownloadItem(
                videoId = video.id,
                title = video.title,
                channelName = video.channelName,
                durationLabel = video.durationLabel,
                category = video.category,
                localFilePath = targetFile.absolutePath,
                fileSizeBytes = targetFile.length(),
                downloadedAtMillis = System.currentTimeMillis()
            )

            appContext.utvDataStore.edit { prefs ->
                val current = parseDownloads(prefs[offlineDownloadsKey] ?: "[]")
                    .filterNot { it.videoId == item.videoId }
                val updated = listOf(item) + current
                prefs[offlineDownloadsKey] = serializeDownloads(updated)
            }
            onProgress(100)
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeOfflineDownload(videoId: String) = withContext(Dispatchers.IO) {
        appContext.utvDataStore.edit { prefs ->
            val current = parseDownloads(prefs[offlineDownloadsKey] ?: "[]")
            current.firstOrNull { it.videoId == videoId }?.let { item ->
                runCatching { File(item.localFilePath).delete() }
            }
            val updated = current.filterNot { it.videoId == videoId }
            prefs[offlineDownloadsKey] = serializeDownloads(updated)
        }
    }

    private fun parseDownloads(raw: String): List<OfflineDownloadItem> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.optString("localFilePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            OfflineDownloadItem(
                                videoId = obj.optString("videoId"),
                                title = obj.optString("title"),
                                channelName = obj.optString("channelName"),
                                durationLabel = obj.optString("durationLabel"),
                                category = obj.optString("category"),
                                localFilePath = path,
                                fileSizeBytes = obj.optLong("fileSizeBytes"),
                                downloadedAtMillis = obj.optLong("downloadedAtMillis")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeDownloads(items: List<OfflineDownloadItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("videoId", item.videoId)
                    put("title", item.title)
                    put("channelName", item.channelName)
                    put("durationLabel", item.durationLabel)
                    put("category", item.category)
                    put("localFilePath", item.localFilePath)
                    put("fileSizeBytes", item.fileSizeBytes)
                    put("downloadedAtMillis", item.downloadedAtMillis)
                }
            )
        }
        return arr.toString()
    }
}
