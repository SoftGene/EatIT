package cz.ap7mt.eatit.ui.shopping

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cz.ap7mt.eatit.R
import cz.ap7mt.eatit.domain.model.Product
import cz.ap7mt.eatit.domain.model.ShoppingItem
import cz.ap7mt.eatit.ui.components.EmptyState
import cz.ap7mt.eatit.ui.components.SuggestionList
import cz.ap7mt.eatit.ui.components.TopLevelTopBar

@Composable
fun ShoppingScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShoppingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = { TopLevelTopBar(titleRes = R.string.tab_shopping, onOpenSettings = onOpenSettings) },
    ) { innerPadding ->
        if (state.isLoading) return@Scaffold
        ShoppingContent(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onAdd = viewModel::add,
            onPickSuggestion = viewModel::pickSuggestion,
            onCheckedChange = viewModel::setChecked,
            onDeleteChecked = viewModel::deleteChecked,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding(),
        )
    }
}

/**
 * The field is the first item of the list, not a fixed header: a list scrolled to the top
 * stays at its first item, so a new line that comes under the field is visible at once.
 */
@Composable
private fun ShoppingContent(
    state: ShoppingUiState,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onPickSuggestion: (Product) -> Unit,
    onCheckedChange: (ShoppingItem, Boolean) -> Unit,
    onDeleteChecked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (bought, toBuy) = state.items.partition { it.checked }

    LazyColumn(modifier) {
        item(key = "field") {
            AddField(query = state.query, canAdd = state.canAdd, onQueryChange = onQueryChange, onAdd = onAdd)
        }
        if (state.suggestions.isNotEmpty()) {
            item(key = "suggestions") {
                SuggestionList(suggestions = state.suggestions, onPick = onPickSuggestion)
                HorizontalDivider()
            }
        }
        if (state.items.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.shopping_empty_title),
                    hint = stringResource(R.string.shopping_empty_hint),
                    modifier = Modifier.fillParentMaxHeight(EMPTY_STATE_HEIGHT),
                )
            }
        }
        items(toBuy, key = { it.id }) { item ->
            ShoppingRow(item, onCheckedChange = { onCheckedChange(item, it) }, modifier = Modifier.animateItem())
        }
        if (bought.isNotEmpty()) {
            item(key = "bought") {
                BoughtHeader(onDelete = onDeleteChecked, modifier = Modifier.animateItem())
            }
            items(bought, key = { it.id }) { item ->
                ShoppingRow(item, onCheckedChange = { onCheckedChange(item, it) }, modifier = Modifier.animateItem())
            }
        }
    }
}

/** The empty message takes the space under the field, without making the list scroll. */
private const val EMPTY_STATE_HEIGHT = 0.7f

/** "+" and the keyboard's Done key both add the typed text; the keyboard stays open for the next item. */
@Composable
private fun AddField(query: String, canAdd: Boolean, onQueryChange: (String) -> Unit, onAdd: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(stringResource(R.string.shopping_add_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onAdd() }),
        trailingIcon = {
            IconButton(onClick = onAdd, enabled = canAdd) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.action_add))
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** The whole row is one checkbox, so it is easy to hit and a screen reader reads it as one thing. */
@Composable
private fun ShoppingRow(item: ShoppingItem, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier.toggleable(value = item.checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        leadingContent = { Checkbox(checked = item.checked, onCheckedChange = null) },
    ) {
        if (item.checked) {
            Text(
                item.name,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough,
            )
        } else {
            Text(item.name)
        }
    }
}

/** "Koupeno" above the bought items, with "Smazat koupené". */
@Composable
private fun BoughtHeader(onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.shopping_bought),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        TextButton(onClick = onDelete) { Text(stringResource(R.string.shopping_delete_bought)) }
    }
}
