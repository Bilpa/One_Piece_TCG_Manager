package com.billp.onepiecetcgmanager.core.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.billp.onepiecetcgmanager.R

/**
 * Switches between a grid and a list. Shows the layout a tap switches to.
 *
 * @param isList Whether the list is shown now.
 * @param onToggle Called to switch to the other layout.
 */
@Composable
fun DisplayModeToggle(
    isList: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onToggle, modifier = modifier) {
        Icon(
            painter = painterResource(if (isList) R.drawable.ic_view_grid else R.drawable.ic_view_list),
            contentDescription = stringResource(if (isList) R.string.show_as_grid else R.string.show_as_list),
        )
    }
}
