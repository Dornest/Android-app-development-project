package com.sunsafe.app.di

import android.content.Context
import androidx.room.Room
import com.google.gson.Gson
import com.sunsafe.app.BuildConfig
import com.sunsafe.app.data.local.SunSafeDatabase
import com.sunsafe.app.data.local.dao.ExposureSessionDao
import com.sunsafe.app.data.local.dao.UvCacheDao
import com.sunsafe.app.data.remote.api.OpenWeatherMapService
import com.sunsafe.app.data.repository.ExposureRepositoryImpl
import com.sunsafe.app.data.repository.PreferencesRepositoryImpl
import com.sunsafe.app.data.repository.UvRepositoryImpl
import com.sunsafe.app.domain.repository.ExposureRepository
import com.sunsafe.app.domain.repository.PreferencesRepository
import com.sunsafe.app.domain.repository.UvRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Hilt module providing all app-level singleton dependencies.
 * Installed in SingletonComponent — lives as long as the application.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // ---- Gson ----

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    // ---- Networking ----

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Log request/response body only in debug builds
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.OWM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    @Provides
    @Singleton
    fun provideOpenWeatherMapService(retrofit: Retrofit): OpenWeatherMapService =
        retrofit.create(OpenWeatherMapService::class.java)

    // ---- Database ----

    @Provides
    @Singleton
    fun provideSunSafeDatabase(@ApplicationContext context: Context): SunSafeDatabase =
        Room.databaseBuilder(
            context,
            SunSafeDatabase::class.java,
            SunSafeDatabase.DATABASE_NAME
        )
            // Add migrations here when schema changes:
            // .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigration()  // Remove in production if you have real data!
            .build()

    @Provides
    @Singleton
    fun provideExposureSessionDao(db: SunSafeDatabase): ExposureSessionDao =
        db.exposureSessionDao()

    @Provides
    @Singleton
    fun provideUvCacheDao(db: SunSafeDatabase): UvCacheDao =
        db.uvCacheDao()
}

/**
 * Hilt module that binds repository interfaces to their implementations.
 * Using @Binds is more efficient than @Provides for interface→impl binding.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUvRepository(impl: UvRepositoryImpl): UvRepository

    @Binds
    @Singleton
    abstract fun bindExposureRepository(impl: ExposureRepositoryImpl): ExposureRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository
}
