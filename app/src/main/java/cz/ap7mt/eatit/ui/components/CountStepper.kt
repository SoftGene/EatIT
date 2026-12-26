package cz.ap7mt.eatit.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.R

/** "−  3  +" within [range]; a button turns grey at the edge of the range. */
@Composable
fun CountStepper(
    count: Int,
    range: IntRange,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDecrement, enabled = count > range.first) {
            Icon(painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.form_decrease))
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                // TalkBack reads the new number after a tap on a button.
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        IconButton(onClick = onIncrement, enabled = count < range.last) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.form_increase))
        }
    }
}
