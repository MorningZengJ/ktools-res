package com.morningzeng.ktools.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.config.KeyStoreManager
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.model.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import com.squareup.moshi.Moshi
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Hilt 依赖注入模块
 *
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
    fun provideTagDAO(databaseConfig: DatabaseConfig): TagDAO {
        return databaseConfig.tagDAO()
    }

    @Provides
    @Singleton
    fun provideHolidayTagRelationDAO(databaseConfig: DatabaseConfig): HolidayTagRelationDAO {
        return databaseConfig.holidayTagRelationDAO()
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
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @JustMySocksRetrofit
    fun provideJustMySocksRetrofit(
        okHttpClient: OkHttpClient,
        dynamicBaseUrlInterceptor: DynamicBaseUrlInterceptor
    ): Retrofit {
        val client = okHttpClient.newBuilder()
            .addInterceptor(dynamicBaseUrlInterceptor)
            .build()

        // baseUrl 使用占位符，实际 URL 由 DynamicBaseUrlInterceptor 动态设置
        val moshi = Moshi.Builder().build()
        return Retrofit.Builder()
            .baseUrl("https://${Constants.DEFAULT_JUST_MY_SOCKS_HOST}/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
    }

}
