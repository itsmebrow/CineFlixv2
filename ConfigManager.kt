package com.cinefilx.app

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class RemoteConfig(
    @SerializedName("apiBaseUrl") val apiBaseUrl: String = "https://moviebox.ke/",
    @SerializedName("maintenance") val maintenance: Boolean = false,
    @SerializedName("maintenanceMessage") val maintenanceMessage: String = "",
    @SerializedName("latestVersionCode") val latestVersionCode: Int = 1,
    @SerializedName("forceUpdate") val forceUpdate: Boolean = false,
    @SerializedName("updateUrl") val updateUrl: String = "",
    @SerializedName("updateMessage") val updateMessage: String = ""
)

object ConfigManager {
    // এখানে তোমার GitHub-এর config.json ফাইলের Raw URL বসাবে
    private const val CONFIG_URL =
        "https://raw.githubusercontent.com/itsmebrow/Allappslinkhere/main/config.json"

    var currentConfig: RemoteConfig = RemoteConfig()
        private set

    val apiBaseUrl: String
        get() = currentConfig.apiBaseUrl.let { if (it.endsWith("/")) it else "$it/" }

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun fetchConfig(): RemoteConfig = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$CONFIG_URL?t=${System.currentTimeMillis()}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body()?.string()
                    if (!body.isNullOrEmpty()) {
                        currentConfig = Gson().fromJson(body, RemoteConfig::class.java)
                    }
                }
            }
        } catch (_: Exception) {
            // নেটওয়ার্ক এরর হলে ডিফল্ট কনফিগ ব্যবহার করবে
        }
        currentConfig
    }
}
