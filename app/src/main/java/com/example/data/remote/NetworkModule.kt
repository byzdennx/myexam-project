package com.example.data.remote

import com.example.data.local.SecureSessionStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class NetworkModule(
    private val sessionStore: SecureSessionStore
) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val publicPaths = setOf(
        "/api/health",
        "/api/auth/verify-access-key",
        "/api/auth/student-login"
    )

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val path = original.url.encodedPath
        val isPublic = publicPaths.any { path.endsWith(it) }
        val token = sessionStore.getAuthToken()

        val request = if (!isPublic && !token.isNullOrBlank()) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    val registryHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val serverHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedApiService: MyExamApiService? = null

    @Synchronized
    fun getServerApi(rawBaseUrl: String): MyExamApiService {
        val normalized = normalizeBaseUrl(rawBaseUrl)
        val existing = cachedApiService
        if (existing != null && cachedBaseUrl == normalized) {
            return existing
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(normalized)
            .client(serverHttpClient)
            .addConverterFactory(
                MoshiConverterFactory.create(moshi).withNullSerialization()
            )
            .build()
        val api = retrofit.create(MyExamApiService::class.java)
        cachedBaseUrl = normalized
        cachedApiService = api
        return api
    }

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    companion object {
        const val ACCESS_REGISTRY_URL = "https://myexam-urlandkey.vercel.app/api/views?keys="
    }
}
