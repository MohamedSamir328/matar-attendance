package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Manager and Client configuration for Supabase integration.
 * Uses BuildConfig.SUPABASE_URL and BuildConfig.SUPABASE_ANON_KEY injected from .env.
 */
object SupabaseClient {

    private fun cleanConfigValue(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().removeSurrounding("'").removeSurrounding("\"").trim()
    }

    val url: String
        get() {
            val u = cleanConfigValue(BuildConfig.SUPABASE_URL)
            return if (u.isNotEmpty()) {
                if (u.startsWith("http://") || u.startsWith("https://")) u else "https://$u"
            } else {
                "https://your-project.supabase.co"
            }
        }

    val apiKey: String
        get() {
            val key = cleanConfigValue(BuildConfig.SUPABASE_ANON_KEY)
            return if (key.isNotEmpty()) {
                key
            } else {
                "your-supabase-anon-key"
            }
        }

    val restUrl: String
        get() = "${url.trimEnd('/')}/rest/v1/"

    private val headerInterceptor = Interceptor { chain ->
        val original: Request = chain.request()
        val requestBuilder: Request.Builder = original.newBuilder()
            .header("apikey", apiKey)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
        if (original.header("Prefer") == null) {
            requestBuilder.header("Prefer", "return=representation")
        }
        val request: Request = requestBuilder.build()
        chain.proceed(request)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(restUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

    /**
     * Tests the Supabase connection by making a lightweight GET request.
     * Returns a Pair<Boolean, String> where first = success, second = error message if any.
     */
    suspend fun testConnection(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("${restUrl}employees?limit=1&select=id")
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Pair(true, "الاتصال بـ Supabase ناجح ✅")
                } else {
                    val body = response.body?.string().orEmpty()
                    Pair(false, "خطأ ${response.code}: $body")
                }
            }
        } catch (e: Exception) {
            Pair(false, "فشل الاتصال: ${e.localizedMessage ?: "تحقق من الإنترنت"}")
        }
    }
}
