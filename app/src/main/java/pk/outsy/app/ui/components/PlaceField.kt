package pk.outsy.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.search.PlaceSearch
import pk.outsy.app.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceField(state: OutsyUiState, value: String, tag: String, onChange: (String) -> Unit) {
    val keyboard = LocalFocusManager.current
    val cities = remember(state.activities, state.session.isDemoSession, state.blockedUsers, state.currentUser.city) {
        listOf(state.currentUser.city) + state.visibleActivities.filterNot { it.isCancelled }.map { it.city }
    }
    val field = if (value == PlaceSearch.ALL) "" else value
    OutlinedTextField(
        value = field, onValueChange = onChange, singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        label = { Text("City, area or venue") },
        placeholder = { Text("Peshawar, Nowshera or anywhere") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard.clearFocus() }),
        trailingIcon = {
            if (field.isNotEmpty()) TextButton(onClick = { onChange("") }) { Text("Clear") }
        }
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (listOf(PlaceSearch.ALL) + PlaceSearch.suggestions(cities, field)).forEach { option ->
            FilterChip(selected = if (option == PlaceSearch.ALL) PlaceSearch.unrestricted(field)
                else option.equals(PlaceSearch.clean(field), true),
                onClick = { keyboard.clearFocus(); onChange(option) }, label = { Text(option) })
        }
    }
}
