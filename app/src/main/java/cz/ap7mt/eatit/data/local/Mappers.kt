package cz.ap7mt.eatit.data.local

import cz.ap7mt.eatit.data.local.entity.BatchWithProduct
import cz.ap7mt.eatit.data.local.entity.ProductEntity
import cz.ap7mt.eatit.data.local.entity.ShoppingItemEntity
import cz.ap7mt.eatit.domain.model.Batch
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ShoppingItem

// Entities never leave the data layer: repositories turn them into domain models here.

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    barcode = barcode,
    name = name,
    brand = brand,
    imageUrl = imageUrl,
    source = source,
)

fun BatchWithProduct.toDomain(): Batch = Batch(
    id = batch.id,
    product = product.toDomain(),
    location = batch.location,
    count = batch.count,
    expiryDate = batch.expiryDate,
    addedAt = batch.addedAt,
)

fun ShoppingItemEntity.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    productId = productId,
    name = name,
    checked = checked,
)
