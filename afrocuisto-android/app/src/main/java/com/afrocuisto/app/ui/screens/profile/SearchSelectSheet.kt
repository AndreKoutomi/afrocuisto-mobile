package com.afrocuisto.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrocuisto.app.R
import com.afrocuisto.app.data.shopping.plain
import com.afrocuisto.app.ui.components.rememberAfroHaptics
import com.afrocuisto.app.ui.i18n.tr
import com.afrocuisto.app.ui.theme.AfroBurgundy
import com.afrocuisto.app.ui.theme.afroReadableAccent

/** A line of a select. [keywords] are other names it can be found by. */
internal data class SelectOption(
    val id: String,
    val label: String,
    val group: String,
    val detail: String? = null,
    val keywords: List<String> = emptyList()
)

private class SearchableOption(val option: SelectOption) {
    val label = plain(option.label)
    val all = (listOf(option.label, option.detail.orEmpty()) + option.keywords).joinToString(" ", transform = ::plain)
}

/** Every word has to be there, accents aside. What starts with the search comes first. */
private fun List<SearchableOption>.search(query: String): List<SelectOption> {
    val text = plain(query).trim()
    if (text.isEmpty()) return map { it.option }
    val words = text.split(' ').filter { it.isNotEmpty() }
    return filter { option -> words.all { it in option.all } }
        .sortedBy { if (it.label.startsWith(text)) 0 else if (text in it.label) 1 else 2 }
        .map { it.option }
}

/** Drop-down list with a search field. [isMultiple] keeps it open, with what is chosen on top. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchSelectSheet(
    title: String,
    searchLabel: String,
    options: List<SelectOption>,
    selected: Set<String>,
    isMultiple: Boolean,
    palette: ProfilePalette,
    detail: String? = null,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberAfroHaptics()
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    val searchable = remember(options) { options.map(::SearchableOption) }
    val found = remember(searchable, query) { searchable.search(query) }
    val isSearching = query.isNotBlank()

    LaunchedEffect(query) { listState.scrollToItem(0) }

    SettingsSheet(title, detail, palette, onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(searchLabel, fontSize = 15.sp, color = palette.muted, maxLines = 1) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                trailingIcon = if (query.isEmpty()) null else {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_solar_close_linear),
                                contentDescription = tr("Effacer la recherche", "Clear the search", "Borrar la búsqueda"),
                                tint = palette.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.title,
                    unfocusedTextColor = palette.title,
                    focusedBorderColor = afroReadableAccent(),
                    unfocusedBorderColor = palette.border,
                    cursorColor = afroReadableAccent()
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            )

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (isMultiple && !isSearching && selected.isNotEmpty()) item(key = "chosen") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                    ) {
                        options.filter { it.id in selected }.forEach { option ->
                            ChosenChip(option.label) {
                                haptics.selectionTick()
                                onToggle(option.id)
                            }
                        }
                    }
                }
                if (found.isEmpty()) item(key = "nothing") {
                    Text(
                        text = tr("Aucun résultat pour « ${query.trim()} »", "No result for “${query.trim()}”", "Sin resultados para «${query.trim()}»"),
                        fontSize = 14.sp,
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)
                    )
                }
                val groups = if (isSearching) listOf("" to found) else found.groupBy { it.group }.toList()
                groups.forEach { (group, lines) ->
                    if (group.isNotEmpty()) item(key = "group:$group") {
                        Text(
                            text = group,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.muted,
                            modifier = Modifier
                                .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 4.dp)
                                .semantics { heading() }
                        )
                    }
                    items(lines, key = { it.id }) { option ->
                        OptionRow(option, option.id in selected, isMultiple, palette) {
                            haptics.selectionTick()
                            onToggle(option.id)
                            if (!isMultiple) onDismiss()
                        }
                    }
                }
            }

            if (isMultiple) {
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AfroBurgundy, contentColor = Color.White),
                    modifier = Modifier
                        .padding(horizontal = 22.dp)
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(tr("Terminé", "Done", "Listo"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ChosenChip(label: String, onRemove: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(AfroBurgundy)
            .clickable(role = Role.Button, onClickLabel = tr("Retirer", "Remove", "Quitar"), onClick = onRemove)
            .heightIn(min = 44.dp)
            .padding(start = 16.dp, end = 13.dp)
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f, fill = false))
        Icon(
            painter = painterResource(R.drawable.ic_solar_close_linear),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun OptionRow(option: SelectOption, isSelected: Boolean, isMultiple: Boolean, palette: ProfilePalette, onClick: () -> Unit) {
    val action = if (isMultiple) {
        Modifier.toggleable(value = isSelected, role = Role.Checkbox) { onClick() }
    } else {
        Modifier.selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = action
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 22.dp, vertical = 7.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = option.label,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isSelected) afroReadableAccent() else palette.title
            )
            if (option.detail != null) Text(option.detail, fontSize = 13.sp, lineHeight = 17.sp, color = palette.muted)
        }
        if (isMultiple) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = AfroBurgundy, uncheckedColor = palette.muted, checkmarkColor = Color.White)
            )
        } else if (isSelected) {
            Icon(
                painter = painterResource(R.drawable.ic_solar_check_linear),
                contentDescription = null,
                tint = afroReadableAccent(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
