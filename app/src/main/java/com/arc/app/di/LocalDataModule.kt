package com.arc.app.di

import android.content.Context
import androidx.room.Room
import com.arc.app.data.local.ArcDatabase
import com.arc.app.data.preferences.LocalPreferencesRepository
import com.arc.app.data.preferences.arcPreferencesDataStore
import com.arc.app.data.repository.LocalArcRepository
import com.arc.app.domain.data.ArcRepository
import com.arc.app.domain.data.PreferencesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocalDataModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): ArcDatabase = Room.databaseBuilder(context, ArcDatabase::class.java, "arc.db").build()

    @Provides @Singleton
    fun repository(database: ArcDatabase): ArcRepository = LocalArcRepository(database)

    @Provides @Singleton
    fun preferences(@ApplicationContext context: Context): PreferencesRepository = LocalPreferencesRepository(context.arcPreferencesDataStore)
}
