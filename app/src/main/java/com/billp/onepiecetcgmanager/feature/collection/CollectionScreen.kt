package com.billp.onepiecetcgmanager.feature.collection

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.PlaceholderContent

/** The user's owned cards. Placeholder until Milestone 2. */
@Composable
fun CollectionScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        message = stringResource(R.string.collection_placeholder),
        modifier = modifier,
    )
}

@Preview
@Composable
private fun CollectionScreenPreview() {
    OnePieceTCGManagerTheme {
        Surface { CollectionScreen() }
    }
}
