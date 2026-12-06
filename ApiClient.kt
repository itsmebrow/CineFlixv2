package com.cinefilx.app

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

interface MovieBoxApiService {
    @GET("wefeed-h5api-bff/home")
    suspend fun getHomeFeed(): BaseResponse<HomeData>

    @GET("wefeed-h5api-bff/subject/trending")
    suspend fun getTrending(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 24
    ): BaseResponse<SubjectListData>
}

object ApiClient {
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val dynamicInterceptor = Interceptor { chain ->
        val original = chain.request()
        val baseUrl = ConfigManager.apiBaseUrl
        val targetHttpUrl = baseUrl.toHttpUrlOrNull()

        val updatedUrl = if (targetHttpUrl != null) {
            original.url().newBuilder()
                .scheme(targetHttpUrl.scheme())
                .host(targetHttpUrl.host())
                .port(targetHttpUrl.port())
                .build()
        } else {
            original.url()
        }

        val request = original.newBuilder()
            .url(updatedUrl)
            .header("User-Agent", USER_AGENT)
            .header("Referer", baseUrl)
            .header("Origin", baseUrl.removeSuffix("/"))
            .header("Accept", "application/json")
            .header("X-Client-Token", generateClientToken())
            .header("X-Client-Info", """{"timezone":"Asia/Dhaka"}""")
            .header("X-Request-Lang", "en")
            .header("X-No-High-Risk-Restrict", "1")
            .build()

        chain.proceed(request)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(dynamicInterceptor)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    val service: MovieBoxApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://moviebox.ke/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MovieBoxApiService::class.java)
    }

    private fun generateClientToken(): String {
        val timestamp = System.currentTimeMillis().toString()
        val reversed = timestamp.reversed()
        val md5 = MessageDigest.getInstance("MD5")
            .digest(reversed.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "$timestamp,$md5"
    }
}
