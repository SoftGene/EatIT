package cz.ap7mt.eatit.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity
import cz.ap7mt.eatit.domain.model.ProductSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ShoppingDaoTest {

    private lateinit var db: EatItDatabase
    private lateinit var shopping: ShoppingDao

    private val now = Instant.parse("2026-12-01T08:00:00Z")

    @Before
    fun createDatabase() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            EatItDatabase::class.java,
        ).build()
        shopping = db.shoppingDao()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private suspend fun product(name: String): Long = db.productDao().insert(
        ProductEntity(
            barcode = null,
            name = name,
            brand = null,
            imageUrl = null,
            source = ProductSource.MANUAL,
            createdAt = now,
        )
    )

    private fun item(name: String, productId: Long? = null, checked: Boolean = false, createdAt: Instant = now) =
        ShoppingItemEntity(productId = productId, name = name, checked = checked, createdAt = createdAt)

    /** Rows as "name:checked" in the order they were added, read with plain SQL. */
    private fun rows(): List<String> =
        db.openHelper.readableDatabase.query("SELECT name, checked FROM shopping_items ORDER BY id").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add("${cursor.getString(0)}:${cursor.getInt(1)}")
            }
        }

    @Test
    fun onlyUncheckedItemOfThatProductCounts() = runTest {
        val milk = product("Mléko")
        val bread = product("Chléb")
        val butter = product("Máslo")
        shopping.insert(item("Mléko", milk))
        shopping.insert(item("Chléb", bread, checked = true))
        shopping.insert(item("Máslo"))

        assertTrue(shopping.hasUnchecked(milk))
        assertFalse(shopping.hasUnchecked(bread))
        assertFalse(shopping.hasUnchecked(butter))
    }

    @Test
    fun productIsAddedOnlyOnce() = runTest {
        val milk = product("Mléko")

        assertTrue(shopping.addProduct(item("Mléko", milk)))
        assertFalse(shopping.addProduct(item("Mléko", milk)))

        assertEquals(listOf("Mléko:0"), rows())
    }

    @Test
    fun boughtProductCanBeAddedAgain() = runTest {
        val milk = product("Mléko")
        shopping.insert(item("Mléko", milk, checked = true))

        assertTrue(shopping.addProduct(item("Mléko", milk)))

        assertEquals(listOf("Mléko:1", "Mléko:0"), rows())
    }

    @Test
    fun freeTextCanRepeat() = runTest {
        assertTrue(shopping.addProduct(item("Svíčky")))
        assertTrue(shopping.addProduct(item("Svíčky")))

        assertEquals(listOf("Svíčky:0", "Svíčky:0"), rows())
    }

    @Test
    fun itemsToBuyComeFirstNewestOnTop() = runTest {
        shopping.insert(item("Bought new", checked = true, createdAt = now.plusSeconds(60)))
        shopping.insert(item("Old", createdAt = now))
        shopping.insert(item("New", createdAt = now.plusSeconds(30)))
        shopping.insert(item("New, same moment", createdAt = now.plusSeconds(30)))
        shopping.insert(item("Bought old", checked = true, createdAt = now))

        assertEquals(
            listOf("New, same moment", "New", "Old", "Bought new", "Bought old"),
            shopping.observeAll().first().map { it.name },
        )
    }

    @Test
    fun checkingChangesOnlyThatItem() = runTest {
        val candles = shopping.insert(item("Svíčky"))
        shopping.insert(item("Chléb"))

        shopping.setChecked(candles, true)
        assertEquals(listOf("Svíčky:1", "Chléb:0"), rows())

        shopping.setChecked(candles, false)
        assertEquals(listOf("Svíčky:0", "Chléb:0"), rows())
    }

    @Test
    fun deletingBoughtKeepsTheRest() = runTest {
        shopping.insert(item("Svíčky", checked = true))
        shopping.insert(item("Chléb"))

        shopping.deleteChecked()

        assertEquals(listOf("Chléb:0"), rows())
    }
}
