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
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import javax.inject.Singleton

/**
 * Replaces DataModule in UI tests: every test gets an empty in-memory database
 * and its own settings file, so tests never see each other's (or the user's) data.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataModule::class])
object TestDataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EatItDatabase =
        Room.inMemoryDatabaseBuilder(context, EatItDatabase::class.java).build()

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
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("test_settings_${System.nanoTime()}")
        }

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
