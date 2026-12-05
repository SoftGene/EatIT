package cz.ap7mt.eatit.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.ui.components.expiryLabel
import cz.ap7mt.eatit.ui.components.labelRes
import cz.ap7mt.eatit.ui.components.statusColor

/** One batch in the inventory list: status dot, name, place and expiry, count. */
@Composable
fun InventoryRow(
    item: InventoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val batch = item.batch
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = {
            Box(
                Modifier
                    .size(12.dp)
                    .background(statusColor(item.status), CircleShape)
            )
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
