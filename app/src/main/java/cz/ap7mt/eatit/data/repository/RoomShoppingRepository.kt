package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.ShoppingDao
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity
import cz.ap7mt.eatit.data.local.toDomain
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class RoomShoppingRepository @Inject constructor(
    private val dao: ShoppingDao,
    private val clock: Clock,
) : ShoppingRepository {

    override fun observeItems(): Flow<List<ShoppingItem>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun hasUnchecked(productId: Long): Boolean = dao.hasUnchecked(productId)

    override suspend fun addProduct(productId: Long, name: String): Boolean =
        dao.addProduct(newItem(productId, name))

    override suspend fun addText(name: String) {
        dao.insert(newItem(productId = null, name = name))
    }

    override suspend fun setChecked(id: Long, checked: Boolean) = dao.setChecked(id, checked)

    override suspend fun deleteChecked() = dao.deleteChecked()

    private fun newItem(productId: Long?, name: String) =
        ShoppingItemEntity(productId = productId, name = name, checked = false, createdAt = Instant.now(clock))
}
