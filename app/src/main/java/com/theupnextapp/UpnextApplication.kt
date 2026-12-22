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

package com.theupnextapp

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.glance.appwidget.updateAll
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.theupnextapp.common.utils.TraktAuthManager
import com.theupnextapp.common.utils.UpnextPreferenceManager
import com.theupnextapp.common.utils.models.TableUpdateInterval
import com.theupnextapp.database.DatabaseTraktAccess
import com.theupnextapp.database.asDomainModel
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.isTraktAccessTokenValid
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.widget.UpnextGlanceWidget
import com.theupnextapp.work.BaseWorker
import com.theupnextapp.work.NotificationWorker
import com.theupnextapp.work.RefreshDashboardShowsWorker
import com.theupnextapp.work.RefreshWatchlistWorker
import com.theupnextapp.work.SyncWatchHistoryWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class UpnextApplication : Application(), Configuration.Provider, ImageLoaderFactory {
    private val applicationScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var traktRepository: TraktRepository

    @Inject
    lateinit var traktAuthManager: TraktAuthManager

    @Inject
    lateinit var preferenceManager: UpnextPreferenceManager

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        setupTheme()
        createNotificationChannels()
        initializeBackgroundTasks()
        refreshHomeWidgets()
    }

    private fun refreshHomeWidgets() {
        applicationScope.launch(Dispatchers.IO) {
            runCatching {
                UpnextGlanceWidget().updateAll(this@UpnextApplication)
            }.onFailure { error ->
                Timber.tag("UpnextApplication").w(error, "Failed to update home screen widgets")
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration.Builder()
                .setWorkerFactory(workerFactory)
                .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
                .build()

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(IMAGE_MEMORY_CACHE_PERCENT)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(IMAGE_DISK_CACHE_BYTES)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }

    private fun setupTheme() {
        val selectedTheme = preferenceManager.getSelectedTheme()
        val nightMode =
            when (selectedTheme) {
                getString(R.string.dark_mode_follow_system) ->
                    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM

                getString(R.string.dark_mode_no) -> AppCompatDelegate.MODE_NIGHT_NO
                getString(R.string.dark_mode_yes) -> AppCompatDelegate.MODE_NIGHT_YES
                getString(R.string.dark_mode_auto_battery) ->
                    AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY

                else -> {
                    Timber
                        .tag("UpnextApplication")
                        .w(
                            message =
                                "Unknown theme preference: $selectedTheme. " +
                                    "Defaulting to MODE_NIGHT_YES.",
                        )
                    AppCompatDelegate.MODE_NIGHT_YES
                }
            }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channelId = BaseWorker.NOTIFICATION_CHANNEL_ID
            if (notificationManager.getNotificationChannel(channelId) == null) {
                val channelName = getString(R.string.notification_channel_name)
                val channelDescription = getString(R.string.notification_channel_description)
                val importance = NotificationManager.IMPORTANCE_DEFAULT
                val channel =
                    NotificationChannel(channelId, channelName, importance).apply {
                        description = channelDescription
                    }
                notificationManager.createNotificationChannel(channel)
                Timber
                    .tag("UpnextApplication")
                    .d("Notification channel '$channelId' created.")
            }
        }
    }

    private fun initializeBackgroundTasks() {
        applicationScope.launch {
            val workManager = WorkManager.getInstance(applicationContext)
            setupWatchlistWorker(workManager)
            setupWatchHistoryWorker(workManager)
            setupDashboardWorker(workManager)
            setupNotificationWorker(workManager)
        }
    }

    private fun setupNotificationWorker(workManager: WorkManager) {
        val notificationRequest =
            PeriodicWorkRequestBuilder<NotificationWorker>(
                12, // Run every 12 hours
                TimeUnit.HOURS,
            )
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .build()

        workManager.enqueueUniquePeriodicWork(
            NotificationWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            notificationRequest,
        )
        Timber.tag("UpnextApplication").d("Enqueued ${NotificationWorker.WORK_NAME}")
    }

    private fun setupWatchlistWorker(workManager: WorkManager) {
        val traktAccessTokenDomain: TraktAccessToken? =
            try {
                // Explicit type for clarity
                val rawTokenEntity = traktRepository.getTraktAccessTokenRaw()

                // Check if the raw entity is of the correct database type
                if (rawTokenEntity is DatabaseTraktAccess) {
                    rawTokenEntity.asDomainModel()
                } else {
                    if (rawTokenEntity != null) {
                        Timber.tag("UpnextApplication")
                            .w(
                                "getTraktAccessTokenRaw() returned an unexpected type: " +
                                    "${rawTokenEntity.javaClass.name}. Expected DatabaseTraktAccess.",
                            )
                    } else {
                        Timber.tag("UpnextApplication")
                            .i("getTraktAccessTokenRaw() returned null.")
                    }
                    null
                }
            } catch (e: Exception) {
                Timber
                    .tag("UpnextApplication")
                    .e(
                        t = e,
                        message = "Error fetching Trakt token for worker setup",
                    )
                null
            }

        if (traktAccessTokenDomain?.access_token?.isNotEmpty() == true && traktAccessTokenDomain.isTraktAccessTokenValid()) {
            val workerData =
                Data.Builder()
                    .putString(
                        RefreshWatchlistWorker.ARG_TOKEN,
                        traktAccessTokenDomain.access_token,
                    )
                    .build()

            val refreshFavoriteShowsRequest =
                PeriodicWorkRequestBuilder<RefreshWatchlistWorker>(
                    TableUpdateInterval.TRAKT_FAVORITE_SHOWS.intervalMins,
                    TimeUnit.MINUTES,
                )
                    .setInputData(workerData)
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                    )
                    .build()

            workManager.enqueueUniquePeriodicWork(
                RefreshWatchlistWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                refreshFavoriteShowsRequest,
            )
            Timber.tag("UpnextApplication").d("Enqueued ${RefreshWatchlistWorker.WORK_NAME}")
        } else {
            Timber
                .tag("UpnextApplication")
                .i(
                    "Skipping watchlist worker setup: Invalid or missing Trakt token. " +
                        "Token was: $traktAccessTokenDomain",
                )
            // It's good practice to also cancel if the conditions aren't met,
            // especially if a previous valid token existed and the worker was enqueued.
            workManager.cancelUniqueWork(RefreshWatchlistWorker.WORK_NAME)
            Timber.tag("UpnextApplication")
                .d("Cancelled ${RefreshWatchlistWorker.WORK_NAME} due to invalid/missing token.")
        }
    }

    private fun setupWatchHistoryWorker(workManager: WorkManager) {
        val traktAccessTokenDomain =
            try {
                val rawTokenEntity = traktRepository.getTraktAccessTokenRaw()
                if (rawTokenEntity is DatabaseTraktAccess) {
                    rawTokenEntity.asDomainModel()
                } else {
                    null
                }
            } catch (e: Exception) {
                Timber.tag("UpnextApplication")
                    .e(t = e, message = "Error fetching Trakt token for watch history worker setup")
                null
            }

        if (traktAccessTokenDomain?.access_token?.isNotEmpty() == true && traktAccessTokenDomain.isTraktAccessTokenValid()) {
            val syncHistoryRequest =
                PeriodicWorkRequestBuilder<SyncWatchHistoryWorker>(
                    TableUpdateInterval.TRAKT_WATCH_HISTORY.intervalMins,
                    TimeUnit.MINUTES,
                )
                    .setConstraints(
                        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                    )
                    .build()

            workManager.enqueueUniquePeriodicWork(
                SyncWatchHistoryWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncHistoryRequest,
            )
            Timber.tag("UpnextApplication").d("Enqueued ${SyncWatchHistoryWorker.WORK_NAME}")
        } else {
            workManager.cancelUniqueWork(SyncWatchHistoryWorker.WORK_NAME)
            Timber.tag("UpnextApplication")
                .d("Cancelled ${SyncWatchHistoryWorker.WORK_NAME} due to invalid/missing token.")
        }
    }

    private fun setupDashboardWorker(workManager: WorkManager) {
        val refreshDashboardShowsRequest =
            PeriodicWorkRequestBuilder<RefreshDashboardShowsWorker>(
                TableUpdateInterval.DASHBOARD_ITEMS.intervalMins,
                TimeUnit.MINUTES,
            )
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .build()

        workManager.enqueueUniquePeriodicWork(
            RefreshDashboardShowsWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            refreshDashboardShowsRequest,
        )
        Timber
            .tag(tag = "UpnextApplication")
            .d(message = "Enqueued ${RefreshDashboardShowsWorker.WORK_NAME}")
    }

    companion object {
        private const val IMAGE_MEMORY_CACHE_PERCENT = 0.25
        private const val IMAGE_DISK_CACHE_BYTES = 104_857_600L // 100 MB
    }
}
