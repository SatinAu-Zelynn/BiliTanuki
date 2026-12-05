package cn.satinau.bilitanuki.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cn.satinau.bilitanuki.core.database.BiliWearDatabase
import cn.satinau.bilitanuki.core.database.DownloadTaskDao
import cn.satinau.bilitanuki.core.database.PlaybackProgressDao
import cn.satinau.bilitanuki.core.database.SavedAccountDao
import cn.satinau.bilitanuki.core.database.SearchHistoryDao
import cn.satinau.bilitanuki.core.network.BiliApiService
import cn.satinau.bilitanuki.core.network.BiliAuthHeaderInterceptor
import cn.satinau.bilitanuki.core.network.BiliHeaders
import cn.satinau.bilitanuki.core.network.IPv4PreferredDns
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    @Named("rawOkHttp")
    fun provideRawOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .dns(IPv4PreferredDns())
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()


    @Provides
    @Singleton
    @Named("imageOkHttp")
    fun provideImageOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .dns(IPv4PreferredDns())
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", BiliHeaders.WEB_USER_AGENT)
                .header("Referer", BiliHeaders.REFERER)
                .build()
            chain.proceed(req)
        }
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authHeaderInterceptor: BiliAuthHeaderInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .dns(IPv4PreferredDns())
        .addInterceptor(authHeaderInterceptor)
        .pingInterval(10, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.bilibili.com/")
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideBiliApiService(retrofit: Retrofit): BiliApiService =
        retrofit.create(BiliApiService::class.java)

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `saved_accounts` (`mid` INTEGER NOT NULL, `name` TEXT NOT NULL, `avatar` TEXT NOT NULL, `cookies` TEXT NOT NULL, `csrf` TEXT NOT NULL, `accessKey` TEXT NOT NULL, `refreshToken` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mid`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playback_progress` (`cid` INTEGER NOT NULL, `aid` INTEGER NOT NULL, `bvid` TEXT NOT NULL, `title` TEXT NOT NULL, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`cid`))"
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BiliWearDatabase =
        Room.databaseBuilder(context, BiliWearDatabase::class.java, "bili_wear.db")
            .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideDownloadTaskDao(db: BiliWearDatabase): DownloadTaskDao = db.downloadTaskDao()

    @Provides
    fun provideSearchHistoryDao(db: BiliWearDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    fun provideSavedAccountDao(db: BiliWearDatabase): SavedAccountDao = db.savedAccountDao()

    @Provides
    fun providePlaybackProgressDao(db: BiliWearDatabase): PlaybackProgressDao = db.playbackProgressDao()
}
