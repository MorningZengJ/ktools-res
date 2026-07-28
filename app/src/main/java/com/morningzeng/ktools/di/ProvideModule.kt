package com.morningzeng.ktools.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.morningzeng.ktools.config.DatabaseConfig
import com.morningzeng.ktools.config.KeyStoreManager
import com.morningzeng.ktools.dao.CheckinAuthDAO
import com.morningzeng.ktools.dao.CheckinSiteDAO
import com.morningzeng.ktools.dao.HolidayDAO
import com.morningzeng.ktools.dao.HolidayTagRelationDAO
import com.morningzeng.ktools.dao.JustMySocksHistoryDAO
import com.morningzeng.ktools.dao.TagDAO
import com.morningzeng.ktools.dao.SyncHistoryDAO
import com.morningzeng.ktools.dao.WatchlistDAO
import com.morningzeng.ktools.di.annotations.CheckinRetrofit
import com.morningzeng.ktools.di.annotations.GitHubRetrofit
import com.morningzeng.ktools.di.annotations.JustMySocksRetrofit
import com.morningzeng.ktools.di.annotations.TestOkHttpClient
import app.moviebase.tmdb.Tmdb3
import app.moviebase.tmdb.Tmdb4
import com.morningzeng.ktools.model.Constants
import com.morningzeng.ktools.service.retrofit.GitHubApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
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
    private val Context.dataStore by preferencesDataStore(name = Constants.DATASTORE_NAME)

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
    fun provideJustMySocksHistoryDAO(databaseConfig: DatabaseConfig): JustMySocksHistoryDAO {
        return databaseConfig.justMySocksHistoryDAO()
    }

    @Provides
    @Singleton
    fun provideCheckinSiteDAO(databaseConfig: DatabaseConfig): CheckinSiteDAO {
        return databaseConfig.checkinSiteDAO()
    }

    @Provides
    @Singleton
    fun provideCheckinAuthDAO(databaseConfig: DatabaseConfig): CheckinAuthDAO {
        return databaseConfig.checkinAuthDAO()
    }

    @Provides
    @Singleton
    fun provideSyncHistoryDAO(databaseConfig: DatabaseConfig): SyncHistoryDAO {
        return databaseConfig.syncHistoryDAO()
    }

    @Provides
    @Singleton
    fun provideWatchlistDAO(databaseConfig: DatabaseConfig): WatchlistDAO {
        return databaseConfig.watchlistDAO()
    }

    @Provides
    @Singleton
    fun provideDatabaseConfig(@ApplicationContext context: Context): DatabaseConfig {
        val key = KeyStoreManager.getDatabasePassphrase(context)
        return DatabaseConfig.getDatabase(context, key)
    }

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideOkhttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(Constants.Network.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(Constants.Network.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(Constants.Network.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @TestOkHttpClient
    fun provideTestOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(Constants.Network.TEST_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(Constants.Network.TEST_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @JustMySocksRetrofit
    fun provideJustMySocksRetrofit(
        okHttpClient: OkHttpClient,
        dynamicBaseUrlInterceptor: DynamicBaseUrlInterceptor,
        moshi: Moshi
    ): Retrofit {
        val client = okHttpClient.newBuilder()
            .addInterceptor(dynamicBaseUrlInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl("https://${Constants.DEFAULT_JUST_MY_SOCKS_HOST}/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi).asLenient())
            .build()
    }

    @Provides
    @Singleton
    @CheckinRetrofit
    fun provideCheckinRetrofit(
        okHttpClient: OkHttpClient,
        checkinCookieInterceptor: CheckinCookieInterceptor,
        moshi: Moshi
    ): Retrofit {
        val client = okHttpClient.newBuilder()
            .addInterceptor(checkinCookieInterceptor)
            .build()

        return Retrofit.Builder()
            .baseUrl(Constants.Checkin.BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    @GitHubRetrofit
    fun provideGitHubRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.Update.GITHUB_API_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideGitHubApiService(
        @GitHubRetrofit retrofit: Retrofit
    ): GitHubApiService {
        return retrofit.create(GitHubApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideTmdb3(
        @ApplicationContext context: Context,
    ): Tmdb3 {
        val apiKey = KeyStoreManager.getTmdbApiKey(context) ?: Constants.Tmdb.API_KEY
        return Tmdb3 {
            tmdbApiKey = apiKey
            userAuthentication {
                loadAccessToken {
                    KeyStoreManager.getTmdbToken(context)
                }
            }
        }
    }

    @Provides
    @Singleton
    fun provideTmdb4(
        @ApplicationContext context: Context,
    ): Tmdb4 {
        val apiKey = KeyStoreManager.getTmdbApiKey(context) ?: Constants.Tmdb.API_KEY
        val v4Token = KeyStoreManager.getTmdbV4Token(context)
        return Tmdb4 {
            tmdbApiKey = apiKey
            userAuthentication {
                authenticationToken = v4Token
                loadAccessToken {
                    KeyStoreManager.getTmdbToken(context)
                }
            }
        }
    }

}
