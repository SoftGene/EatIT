package cz.ap7mt.eatit.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import cz.ap7mt.eatit.data.local.BatchDao
import cz.ap7mt.eatit.data.local.EatItDatabase
import cz.ap7mt.eatit.data.local.ProductDao
import cz.ap7mt.eatit.data.local.ShoppingDao
import cz.ap7mt.eatit.data.local.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/** How to create the objects that are not ours: the database, DataStore and the clock. */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EatItDatabase =
        Room.databaseBuilder(context, EatItDatabase::class.java, EatItDatabase.NAME).build()

    @Provides
    fun provideProductDao(database: EatItDatabase): ProductDao = database.productDao()

    @Provides
    fun provideBatchDao(database: EatItDatabase): BatchDao = database.batchDao()

    @Provides
    fun provideShoppingDao(database: EatItDatabase): ShoppingDao = database.shoppingDao()

    @Provides
    fun provideStatsDao(database: EatItDatabase): StatsDao = database.statsDao()

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
