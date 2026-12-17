package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.component.PlaceholderContent

/** A card's details and the user's copies of it. Placeholder until its screen is built. */
@Composable
fun CardDetailsScreen(modifier: Modifier = Modifier) {
    PlaceholderContent(
        message = stringResource(R.string.card_details_placeholder),
        modifier = modifier,
    )
}
