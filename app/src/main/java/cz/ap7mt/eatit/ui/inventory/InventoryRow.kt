package cz.ap7mt.eatit.ui.inventory

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.ConsumptionKind
import cz.ap7mt.eatit.ui.components.ProductPhoto
import cz.ap7mt.eatit.ui.components.expiryLabel
import cz.ap7mt.eatit.ui.components.labelRes
import cz.ap7mt.eatit.ui.components.statusColor

/**
 * One batch in the inventory list: status dot, photo, name, place and expiry, count,
 * and under them "−1 snědeno" and "−1 vyhozeno".
 */
@Composable
fun InventoryRow(
    item: InventoryItem,
    onClick: () -> Unit,
    onConsumeOne: (ConsumptionKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        BatchSummary(item, onClick)
        // Starts under the name: dot, photo and their spacing take 112 dp, the button's own padding 12 dp.
        FlowRow(Modifier.padding(start = 100.dp)) {
            val name = item.batch.product.name
            ConsumeOneButton(R.string.action_eat_one, name, onClick = { onConsumeOne(ConsumptionKind.EATEN) })
            ConsumeOneButton(R.string.action_throw_one, name, onClick = { onConsumeOne(ConsumptionKind.THROWN) })
        }
    }
}

/** A screen reader hears the product too: every row has the same two buttons. */
@Composable
private fun ConsumeOneButton(@StringRes labelRes: Int, productName: String, onClick: () -> Unit) {
    val label = stringResource(labelRes)
    val description = stringResource(R.string.action_for_product, label, productName)
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(label)
    }
}

@Composable
private fun BatchSummary(item: InventoryItem, onClick: () -> Unit) {
    val batch = item.batch
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .background(statusColor(item.status), CircleShape)
                )
                ProductPhoto(url = batch.product.imageUrl, size = 56.dp)
            }
        },
        supportingContent = {
            Text(
                stringResource(
                    R.string.inventory_row_details,
                    stringResource(batch.location.labelRes()),
                    expiryLabel(item.status, item.daysLeft, batch.expiryDate),
                )
            )
        },
        trailingContent = {
            Text(stringResource(R.string.batch_count, batch.count), style = MaterialTheme.typography.titleMedium)
        },
    ) {
        Text(batch.product.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
