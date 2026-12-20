package cz.ap7mt.eatit.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.domain.model.ProductSource
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** insertIfAbsent relies on the unique barcode index of the real database. */
@RunWith(AndroidJUnit4::class)
class ProductDaoTest {

    private lateinit var db: EatItDatabase
    private lateinit var products: ProductDao

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            EatItDatabase::class.java,
        ).build()
        products = db.productDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private fun entity(name: String, barcode: String?) = ProductEntity(
        barcode = barcode,
        name = name,
        brand = null,
        imageUrl = null,
        source = ProductSource.OPEN_FOOD_FACTS,
        createdAt = Instant.EPOCH,
    )

    @Test
    fun insertIfAbsentKeepsTheFirstProductWithTheBarcode() = runTest {
        val first = products.insertIfAbsent(entity("Džus", "8590014818781"))

        val second = products.insertIfAbsent(entity("Jiný džus", "8590014818781"))

        assertEquals(-1L, second)
        assertEquals(first, products.findByBarcode("8590014818781")?.id)
        assertEquals("Džus", products.findByBarcode("8590014818781")?.name)
    }

    @Test
    fun insertIfAbsentAddsNewBarcode() = runTest {
        products.insertIfAbsent(entity("Džus", "8590014818781"))

        val id = products.insertIfAbsent(entity("Nutella", "3017620422003"))

        assertEquals(id, products.findByBarcode("3017620422003")?.id)
    }
}
