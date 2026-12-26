package cz.ap7mt.eatit.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import cz.ap7mt.eatit.data.local.entity.BatchEntity
import cz.ap7mt.eatit.data.local.entity.ConsumptionEventEntity
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity

@Database(
    entities = [
        ProductEntity::class,
        BatchEntity::class,
        ConsumptionEventEntity::class,
        ShoppingItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class EatItDatabase : RoomDatabase() {

    abstract fun productDao(): ProductDao

    abstract fun batchDao(): BatchDao

    abstract fun shoppingDao(): ShoppingDao

    abstract fun statsDao(): StatsDao

    companion object {
        const val NAME = "eatit.db"
    }
}
