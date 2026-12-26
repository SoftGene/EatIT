package cz.ap7mt.eatit.di

import cz.ap7mt.eatit.data.repository.DataStoreSettingsRepository
import cz.ap7mt.eatit.data.repository.RoomInventoryRepository
import cz.ap7mt.eatit.data.repository.RoomProductRepository
import cz.ap7mt.eatit.data.repository.RoomShoppingRepository
import cz.ap7mt.eatit.data.repository.RoomStatsRepository
import cz.ap7mt.eatit.domain.repository.InventoryRepository
import cz.ap7mt.eatit.domain.repository.ProductRepository
import cz.ap7mt.eatit.domain.repository.SettingsRepository
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import cz.ap7mt.eatit.domain.repository.StatsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Which implementation stands behind each domain interface. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(impl: RoomProductRepository): ProductRepository

    @Binds
    @Singleton
    abstract fun bindInventoryRepository(impl: RoomInventoryRepository): InventoryRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindShoppingRepository(impl: RoomShoppingRepository): ShoppingRepository

    @Binds
    @Singleton
    abstract fun bindStatsRepository(impl: RoomStatsRepository): StatsRepository
}
