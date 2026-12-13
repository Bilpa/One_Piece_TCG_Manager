package com.billp.onepiecetcgmanager.feature.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.PlaceholderContent

/** Preferences and app information. Placeholder for now. */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        message = stringResource(R.string.settings_placeholder),
        modifier = modifier,
    )
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    OnePieceTCGManagerTheme {
        Surface { SettingsScreen() }
    }
}
