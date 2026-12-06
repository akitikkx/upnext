/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.di

import android.content.Context
import com.chuckerteam.chucker.api.ChuckerCollector
import com.chuckerteam.chucker.api.ChuckerInterceptor
import com.chuckerteam.chucker.api.RetentionManager
import com.jakewharton.retrofit2.adapter.kotlin.coroutines.CoroutineCallAdapterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.theupnextapp.common.utils.TmdbLanguageInterceptor
import com.theupnextapp.common.utils.TraktAuthInterceptor
import com.theupnextapp.common.utils.TraktAuthenticator
import com.theupnextapp.common.utils.TraktConnectionInterceptor
import com.theupnextapp.common.utils.TraktRateLimitInterceptor
import com.theupnextapp.common.utils.TvMazeRateLimitInterceptor
import com.theupnextapp.network.TmdbService
import com.theupnextapp.network.TraktAuthApi
import com.theupnextapp.network.TraktNetwork
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.TvMazeNetwork.BASE_URL
import com.theupnextapp.network.TvMazeService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.buffer
import okio.source
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val CACHE_SIZE_BYTES = 5 * 1024 * 1024L
    private const val CACHE_MAX_AGE_SECONDS = 60 * 5
    private const val CHUCKER_MAX_CONTENT_LENGTH = 250_000L
    private const val CONNECT_TIMEOUT_SECONDS = 30L
    private const val READ_TIMEOUT_SECONDS = 30L
    private const val MAX_IDLE_CONNECTIONS = 5
    private const val KEEP_ALIVE_DURATION_MINUTES = 5L

    @Singleton
    @Provides
    fun provideNetworkClient(
        @ApplicationContext context: Context,
    ): OkHttpClient {
        return OkHttpClient().newBuilder()
            .cache(Cache(context.cacheDir, CACHE_SIZE_BYTES))
            .addInterceptor(
                ChuckerInterceptor.Builder(context)
                    .collector(
                        ChuckerCollector(
                            context = context,
                            showNotification = true,
                            retentionPeriod = RetentionManager.Period.ONE_HOUR,
                        ),
                    )
                    .maxContentLength(CHUCKER_MAX_CONTENT_LENGTH)
                    .redactHeaders("Auth-Token", "Bearer")
                    .alwaysReadResponseBody(true)
                    .createShortcut(true)
                    .build(),
            )
            .addInterceptor { chain ->
                var request = chain.request()
                request =
                    request.newBuilder().header("Cache-Control", "public, max-age=$CACHE_MAX_AGE_SECONDS")
                        .build()
                chain.proceed(request)
            }
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (com.theupnextapp.core.data.BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                },
            )
            .addNetworkInterceptor(GzipDecompressionInterceptor())
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectionPool(
                ConnectionPool(
                    MAX_IDLE_CONNECTIONS,
                    KEEP_ALIVE_DURATION_MINUTES,
                    TimeUnit.MINUTES,
                ),
            )
            .build()
    }

    @Singleton
    @Provides
    fun provideTvMazeService(
        networkClient: OkHttpClient,
        tvMazeRateLimitInterceptor: TvMazeRateLimitInterceptor,
    ): TvMazeService {
        return Retrofit.Builder()
            .client(
                networkClient.newBuilder()
                    .addInterceptor(tvMazeRateLimitInterceptor)
                    .build(),
            )
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
            .create(TvMazeService::class.java)
    }

    @Singleton
    @Provides
    fun provideTraktAuthApi(networkClient: OkHttpClient): TraktAuthApi {
        return Retrofit.Builder()
            .client(
                networkClient.newBuilder()
                    .addInterceptor(TraktConnectionInterceptor())
                    .build(),
            )
            .baseUrl(TraktNetwork.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
            .create(TraktAuthApi::class.java)
    }

    @Singleton
    @Provides
    fun provideTraktService(
        networkClient: OkHttpClient,
        traktAuthInterceptor: TraktAuthInterceptor,
        traktAuthenticator: TraktAuthenticator,
        traktRateLimitInterceptor: TraktRateLimitInterceptor,
    ): TraktService {
        return Retrofit.Builder()
            .client(
                networkClient.newBuilder()
                    .authenticator(traktAuthenticator)
                    .addInterceptor(traktRateLimitInterceptor)
                    .addInterceptor(traktAuthInterceptor)
                    .addInterceptor(TraktConnectionInterceptor())
                    .build(),
            )
            .baseUrl(TraktNetwork.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
            .create(TraktService::class.java)
    }

    @Singleton
    @Provides
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    @Singleton
    @Provides
    fun provideTmdbService(networkClient: OkHttpClient): TmdbService {
        return Retrofit.Builder()
            .client(
                networkClient.newBuilder()
                    .addInterceptor(TmdbLanguageInterceptor())
                    .build(),
            )
            .baseUrl("https://api.themoviedb.org/3/")
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
            .create(TmdbService::class.java)
    }

    @Singleton
    @Provides
    fun provideSimklInterceptor(): com.theupnextapp.network.interceptors.SimklInterceptor {
        return com.theupnextapp.network.interceptors.SimklInterceptor()
    }

    @Singleton
    @Provides
    fun provideSimklService(
        networkClient: OkHttpClient,
        simklInterceptor: com.theupnextapp.network.interceptors.SimklInterceptor
    ): com.theupnextapp.network.SimklService {
        return Retrofit.Builder()
            .client(
                networkClient.newBuilder()
                    .addInterceptor(simklInterceptor)
                    .build()
            )
            .baseUrl("https://api.simkl.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
            .create(com.theupnextapp.network.SimklService::class.java)
    }
}

class GzipDecompressionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val body = response.body
        if ("gzip".equals(response.header("Content-Encoding"), ignoreCase = true)) {
            val gzipInputStream = try {
                GZIPInputStream(body.source().inputStream())
            } catch (e: Exception) {
                return response
            }

            val decompressedSource = gzipInputStream.source().buffer()
            val newHeaders = response.headers.newBuilder()
                .removeAll("Content-Encoding")
                .removeAll("Content-Length")
                .build()

            return response.newBuilder()
                .headers(newHeaders)
                .body(decompressedSource.asResponseBody(body.contentType(), -1))
                .build()
        }
        return response
    }
}
