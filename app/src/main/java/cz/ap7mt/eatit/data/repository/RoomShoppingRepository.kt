package cz.ap7mt.eatit.data.repository

import cz.ap7mt.eatit.data.local.ShoppingDao
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity
import cz.ap7mt.eatit.domain.repository.ShoppingRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

class RoomShoppingRepository @Inject constructor(
    private val dao: ShoppingDao,
    private val clock: Clock,
) : ShoppingRepository {

    override suspend fun hasUnchecked(productId: Long): Boolean = dao.hasUnchecked(productId)

    override suspend fun addProduct(productId: Long, name: String): Boolean =
        dao.addProduct(
            ShoppingItemEntity(productId = productId, name = name, checked = false, createdAt = Instant.now(clock))
        )
}
