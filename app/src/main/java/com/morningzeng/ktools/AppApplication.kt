package com.morningzeng.ktools

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.morningzeng.ktools.config.SyncDataInitializer
import com.morningzeng.ktools.config.TagDataInitializer
import com.morningzeng.ktools.notification.NotificationInitializer
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@HiltAndroidApp
class AppApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var syncDataInitializer: SyncDataInitializer

    @Inject
    lateinit var tagDataInitializer: TagDataInitializer

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        System.loadLibrary("sqlcipher")
        NotificationInitializer.initialize(this)
        applicationScope.launch {
            syncDataInitializer.initializeIfNeeded()
        }
        // 同步确保默认标签存在，避免 ViewModel 加载时标签缺失
        runBlocking {
            tagDataInitializer.initializeIfNeeded()
        }
    }
}
