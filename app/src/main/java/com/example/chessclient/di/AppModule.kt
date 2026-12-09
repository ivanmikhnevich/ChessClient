package com.example.chessclient.di

import android.content.Context
import androidx.room.Room
import com.example.chessclient.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun db(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(ctx, AppDatabase::class.java, "chess.db").fallbackToDestructiveMigration().build()

    @Provides fun gameDao(db: AppDatabase) = db.gameDao()
    @Provides fun chatDao(db: AppDatabase) = db.chatDao()

    @Provides @Singleton
    fun settings(@ApplicationContext ctx: Context) = SettingsRepository(ctx)

    @Provides @Singleton
    fun tokenStorage(@ApplicationContext ctx: Context) = TokenStorage(ctx)
}