package com.kqm.jss.di

import android.content.Context
import androidx.room.Room
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kqm.jss.BuildConfig
import com.kqm.jss.data.local.JssDatabase
import com.kqm.jss.data.local.LibraryDao
import com.kqm.jss.data.remote.JssApiService
import com.kqm.jss.data.remote.dto.ApiEnvelope
import com.kqm.jss.data.remote.dto.AuthTokenBundleDto
import com.kqm.jss.security.CryptoKeystoreManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Authenticator
import okhttp3.CertificatePinner
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private val refreshLock = Any()

    @Provides
    @Singleton
    fun provideOkHttpClient(crypto: CryptoKeystoreManager): OkHttpClient {
        val api = BuildConfig.API_BASE_URL.toHttpUrl()
        fun isApi(request: Request) = request.url.let {
            it.scheme == api.scheme && it.host == api.host && it.port == api.port
        }
        val authInterceptor = Interceptor { chain ->
            val token = crypto.getAccessToken()
            val req = if (isApi(chain.request()) && chain.request().header("Authorization") == null && !token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(req)
        }

        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

        val tokenAuthenticator = Authenticator { _, response ->
            val path = response.request.url.encodedPath
            if (!isApi(response.request) || path.contains("/auth/") || path.endsWith("/devices/register") || response.priorResponse != null) {
                return@Authenticator null
            }
            synchronized(refreshLock) {
                val latestToken = crypto.getAccessToken()
                val reqToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()
                if (!latestToken.isNullOrBlank() && latestToken != reqToken) {
                    return@Authenticator response.request.newBuilder()
                        .header("Authorization", "Bearer $latestToken")
                        .build()
                }
                val refreshToken = crypto.getRefreshToken() ?: return@Authenticator null
                val body = """{"refreshToken":"$refreshToken"}"""
                    .toRequestBody("application/json".toMediaType())
                val refreshReq = Request.Builder()
                    .url("${BuildConfig.API_BASE_URL}auth/token/refresh")
                    .post(body)
                    .build()

                val refreshed = runCatching {
                    refreshClient.newCall(refreshReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val json = resp.body?.string() ?: return@use null
                        val type = object : TypeToken<ApiEnvelope<AuthTokenBundleDto>>() {}.type
                        Gson().fromJson<ApiEnvelope<AuthTokenBundleDto>>(json, type)?.data
                    }
                }.getOrNull()

                if (refreshed != null && refreshed.accessToken.isNotBlank()) {
                    crypto.saveTokens(refreshed.accessToken, refreshed.refreshToken)
                    response.request.newBuilder()
                        .header("Authorization", "Bearer ${refreshed.accessToken}")
                        .build()
                } else {
                    crypto.clearSessionAndBooks()
                    null
                }
            }
        }

        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)

        if (!BuildConfig.DEBUG && BuildConfig.TLS_PIN_SHA256.isNotBlank()) {
            val pinner = CertificatePinner.Builder()
                .add(BuildConfig.PINNED_DOMAIN, BuildConfig.TLS_PIN_SHA256)
                .build()
            builder.certificatePinner(pinner)
        } else if (BuildConfig.DEBUG) {
            builder.addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            })
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): JssApiService =
        retrofit.create(JssApiService::class.java)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): JssDatabase =
        Room.databaseBuilder(context, JssDatabase::class.java, "jss_local.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideLibraryDao(db: JssDatabase): LibraryDao = db.libraryDao()
}
