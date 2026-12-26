package cz.ap7mt.eatit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.domain.model.ExpiryStatus
import cz.ap7mt.eatit.ui.theme.LocalStatusColors

/** True for the statuses that need attention; the others are plain text. */
val ExpiryStatus.isUrgent: Boolean
    get() = this == ExpiryStatus.EXPIRED || this == ExpiryStatus.TODAY || this == ExpiryStatus.SOON

/** "Prošlé" on red, "Dnes" on orange, "Zítra" on yellow: the words say the status, the colour only draws the eye. */
@Composable
fun StatusLabel(status: ExpiryStatus, text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalStatusColors.current
    val (background, content) = when (status) {
        ExpiryStatus.EXPIRED -> scheme.errorContainer to scheme.onErrorContainer
        ExpiryStatus.TODAY -> colors.today to colors.onToday
        ExpiryStatus.SOON -> colors.soon to colors.onSoon
        ExpiryStatus.OK, ExpiryStatus.NO_DATE -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
    Text(
        text = text,
        color = content,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
