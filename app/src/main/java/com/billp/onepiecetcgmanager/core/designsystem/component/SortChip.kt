package com.billp.onepiecetcgmanager.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.billp.onepiecetcgmanager.R

/** A chip showing the current sort order, with a menu of [options] to choose another. */
@Composable
fun <T> SortChip(
    selected: T,
    options: List<T>,
    onSelected: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    DropdownFilterChip(
        label = stringResource(R.string.sort_with_value, optionLabel(selected)),
        selected = false,
        modifier = modifier,
        leadingIcon = {
            Icon(
                painterResource(R.drawable.ic_sort),
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
    ) { dismiss ->
        options.forEach { option ->
            SingleChoiceMenuItem(
                text = optionLabel(option),
                selected = option == selected,
                onClick = { onSelected(option); dismiss() },
            )
        }
    }
}
