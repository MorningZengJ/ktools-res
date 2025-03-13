package com.morningzeng.ktools.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.config.KeyStoreManager
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

/**
 * @author Morning Zeng
 * @since 2025-03-10
 */
@Module
@InstallIn(SingletonComponent::class)
object ProvideModule {
    private val Context.dataStore by preferencesDataStore(name = "k_tools_preference")

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context) = context.dataStore

    @Provides
    @Singleton
    fun provideHolidayDAO(databaseConfig: DatabaseConfig): HolidayDAO {
        return databaseConfig.holidayDAO()
    }

    @Provides
    @Singleton
    fun provideDatabaseConfig(@ApplicationContext context: Context): DatabaseConfig {
        val key = KeyStoreManager.getDatabasePassphrase(context)
        return DatabaseConfig.getDatabase(context, key)
    }

    @Provides
    @Singleton
    fun provideOkhttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
//            .addInterceptor {
//                Log.e("http", it.request().url().toString())
//                it.proceed(it.request())
//            }
            .build()
    }

    @Provides
    @Singleton
    @JustMySocksRetrofit
    fun provideJustMySocksRetrofit(
        okHttpClient: OkHttpClient,
        dataStore: DataStore<Preferences>
    ): Retrofit {
        val host = runBlocking {
            dataStore.data.first()[Constants.JustMySocks.hostKey]
                ?.ifBlank { Constants.DEFAULT_JUST_MY_SOCKS_HOST }
                ?: Constants.DEFAULT_JUST_MY_SOCKS_HOST
        }
        return Retrofit.Builder()
            .baseUrl("https://$host/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
    }

}