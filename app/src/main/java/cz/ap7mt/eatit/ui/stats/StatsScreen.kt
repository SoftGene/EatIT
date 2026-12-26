package cz.ap7mt.eatit.ui.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Stats
import cz.ap7mt.eatit.domain.model.StatsPeriod
import cz.ap7mt.eatit.domain.model.ThrownProduct
import cz.ap7mt.eatit.ui.components.EmptyState
import cz.ap7mt.eatit.ui.components.TopLevelTopBar
import cz.ap7mt.eatit.ui.components.formatPercent

@Composable
fun StatsScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { TopLevelTopBar(titleRes = R.string.tab_stats, onOpenSettings = onOpenSettings) },
    ) { innerPadding ->
        if (state.isLoading) return@Scaffold
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Always visible: an empty last month does not mean there is nothing older.
            PeriodPicker(
                selected = state.period,
                onSelect = viewModel::setPeriod,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (state.stats.isEmpty) {
                EmptyState(title = stringResource(R.string.stats_empty))
            } else {
                StatsContent(state.stats)
            }
        }
    }
}

/** "30 dní / Vše". */
@Composable
private fun PeriodPicker(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit, modifier: Modifier = Modifier) {
    val periods = StatsPeriod.entries
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        periods.forEachIndexed { index, period ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onSelect(period) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = periods.size),
            ) {
                Text(stringResource(period.labelRes()))
            }
        }
    }
}

@Composable
private fun StatsContent(stats: Stats) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PiecesCard(R.string.action_eaten, stats.eaten, Modifier.weight(1f))
            PiecesCard(R.string.action_thrown, stats.thrown, Modifier.weight(1f))
        }
        stats.thrownShare?.let { ThrownShare(it) }
        if (stats.topThrown.isNotEmpty()) TopThrown(stats.topThrown)
    }
}

/** "Snědeno / 12 kusů". */
@Composable
private fun PiecesCard(@StringRes labelRes: Int, count: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(labelRes), style = MaterialTheme.typography.labelLarge)
            Text(
                pluralStringResource(R.plurals.stats_pieces, count, count),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

/** The share as a number and a bar; the bar only repeats the number, so a screen reader skips it. */
@Composable
private fun ThrownShare(share: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(
                stringResource(R.string.stats_thrown_share),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(formatPercent(share), style = MaterialTheme.typography.titleMedium)
        }
        LinearProgressIndicator(
            progress = { share.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
        )
    }
}

/** Up to five products, the most thrown away first. */
@Composable
private fun TopThrown(products: List<ThrownProduct>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.stats_top_thrown),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        products.forEach { product ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(product.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.batch_count, product.count))
            }
        }
    }
}

@StringRes
private fun StatsPeriod.labelRes(): Int = when (this) {
    StatsPeriod.LAST_30_DAYS -> R.string.stats_last_30_days
    StatsPeriod.ALL -> R.string.filter_all
}
