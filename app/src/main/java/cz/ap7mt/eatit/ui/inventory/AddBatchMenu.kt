package cz.ap7mt.eatit.ui.inventory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cz.ap7mt.eatit.R

/** The "+" menu: "Skenovat" / "Zadat čárový kód" / "Přidat ručně". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBatchSheet(
    onDismiss: () -> Unit,
    onScan: () -> Unit,
    onEnterBarcode: () -> Unit,
    onAddManually: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A half-open sheet would hide the last item on a phone lying on its side.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        ListItem(
            modifier = Modifier.clickable(onClick = onScan),
        ) { Text(stringResource(R.string.add_scan)) }
        ListItem(
            modifier = Modifier.clickable(onClick = onEnterBarcode),
        ) { Text(stringResource(R.string.add_enter_barcode)) }
        ListItem(
            modifier = Modifier
                .clickable(onClick = onAddManually)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) { Text(stringResource(R.string.add_manually)) }
    }
}

/**
 * The digits under a damaged barcode, or when there is no camera. [onConfirm] gets
 * a valid code only: the button stays disabled until 8, 12 or 13 digits are typed.
 */
@Composable
fun BarcodeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var digits by rememberSaveable { mutableStateOf("") }
    val valid = BarcodeInput.isValid(digits)
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.barcode_dialog_title)) },
        text = {
            OutlinedTextField(
                value = digits,
                onValueChange = { digits = BarcodeInput.clean(it) },
                label = { Text(stringResource(R.string.barcode_dialog_label)) },
                supportingText = { Text(stringResource(R.string.barcode_dialog_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (valid) onConfirm(digits) }),
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(digits) }, enabled = valid) {
                Text(stringResource(R.string.action_find))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
