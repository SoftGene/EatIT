package cz.ap7mt.eatit.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cz.ap7mt.eatit.domain.model.Product

/** Products from the catalogue offered under a name field. */
@Composable
fun SuggestionList(
    suggestions: List<Product>,
    onPick: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        suggestions.forEach { suggestion ->
            ListItem(
                modifier = Modifier.clickable { onPick(suggestion) },
                supportingContent = suggestion.brand?.let { brand -> { Text(brand) } },
            ) {
                Text(suggestion.name)
            }
        }
    }
}
