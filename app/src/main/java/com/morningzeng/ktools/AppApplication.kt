package com.morningzeng.ktools

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.morningzeng.ktools.notification.NotificationInitializer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@HiltAndroidApp
class AppApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationInitializer.initialize(this)
    }
}
