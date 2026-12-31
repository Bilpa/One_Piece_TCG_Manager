package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.ui.CONDITION_CHOICES
import com.billp.onepiecetcgmanager.core.ui.CardImage
import com.billp.onepiecetcgmanager.core.ui.label
import com.billp.onepiecetcgmanager.core.ui.choiceLabel
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDetails
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.Rarity
import java.time.Instant

/** Widest the artwork grows, so the owned section stays in view on a phone without scrolling. */
private val MAX_ARTWORK_WIDTH = 260.dp

/** Size the zoomed artwork grows from, relative to its final size. */
private const val ZOOM_START_SCALE = 0.6f

/** Test tag of the zoomed-in artwork. */
internal const val ZOOMED_CARD_TAG = "zoomedCard"

/** Height of the add button and of the stepper that replaces it, fitting the stepper's touch targets. */
private val OWNED_CONTROL_HEIGHT = 48.dp

/** Most copies the add dialog offers at once. */
private const val MAX_COPIES_TO_ADD = 99

/** A card's details and the user's copies of it, connected to its [CardDetailsViewModel]. */
@Composable
fun CardDetailsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CardDetailsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CardDetailsScreen(
        uiState = uiState,
        actions = CardDetailsActions(
            onBack = onBack,
            onAddToCollection = viewModel::onAddToCollection,
            onIncrement = viewModel::onIncrement,
            onDecrement = viewModel::onDecrement,
            onRemove = viewModel::onRemove,
            onConditionChange = viewModel::onConditionChange,
            onFavoriteChange = viewModel::onFavoriteChange,
            onConfirmRemoval = viewModel::onConfirmRemoval,
            onDismissRemoval = viewModel::onDismissRemoval,
            onMessageShown = viewModel::onMessageShown,
        ),
        modifier = modifier,
    )
}

/** The user actions of the card details screen. */
data class CardDetailsActions(
    val onBack: () -> Unit = {},
    val onAddToCollection: (quantity: Int, condition: CardCondition) -> Unit = { _, _ -> },
    val onIncrement: (CollectionEntry) -> Unit = {},
    val onDecrement: (CollectionEntry) -> Unit = {},
    val onRemove: (CollectionEntry) -> Unit = {},
    val onConditionChange: (CollectionEntry, CardCondition) -> Unit = { _, _ -> },
    val onFavoriteChange: (isFavorite: Boolean) -> Unit = {},
    val onConfirmRemoval: () -> Unit = {},
    val onDismissRemoval: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/** A card's details and the user's copies of it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailsScreen(
    uiState: CardDetailsUiState,
    actions: CardDetailsActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = (uiState as? CardDetailsUiState.Loaded)?.message
    val messageText = message?.let { messageText(it) }
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            actions.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        // The app's scaffold already applies the system bar insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    val details = (uiState as? CardDetailsUiState.Loaded)?.details
                    if (details != null && details.ownedQuantity > 0) {
                        FavoriteButton(details.isFavorite, actions.onFavoriteChange)
                    }
                },
                windowInsets = WindowInsets(0),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                CardDetailsUiState.Loading ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                CardDetailsUiState.NotFound ->
                    Text(
                        text = stringResource(R.string.card_details_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                    )
                is CardDetailsUiState.Loaded -> {
                    CardDetailsContent(uiState.details, actions)
                    uiState.pendingRemoval?.let { entry ->
                        RemoveEntryDialog(
                            card = uiState.details.card,
                            entry = entry,
                            onConfirm = actions.onConfirmRemoval,
                            onDismiss = actions.onDismissRemoval,
                        )
                    }
                }
            }
        }
    }
}

/** A heart that marks the card as a favorite; read out as "Favorite" with its on or off state. */
@Composable
private fun FavoriteButton(isFavorite: Boolean, onFavoriteChange: (Boolean) -> Unit) {
    IconToggleButton(checked = isFavorite, onCheckedChange = onFavoriteChange) {
        Icon(
            painterResource(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
            contentDescription = stringResource(R.string.card_details_favorite),
        )
    }
}

@Composable
private fun CardDetailsContent(details: CardDetails, actions: CardDetailsActions) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showZoomedCard by rememberSaveable { mutableStateOf(false) }
    val card = details.card
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CardImage(
            card = card,
            contentDescription = card.name,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = MAX_ARTWORK_WIDTH)
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.card_details_zoom_in)) { showZoomedCard = true },
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = card.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.card_details_number_language, card.cardNumber, card.language.label()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (card.isArchived) {
                Text(
                    text = stringResource(R.string.card_details_archived),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        OwnedSection(details, actions, onAddClick = { showAddDialog = true })
        HorizontalDivider()
        CardAttributes(card, details.set)
    }
    if (showZoomedCard) {
        ZoomedCard(card, onDismiss = { showZoomedCard = false })
    }
    if (showAddDialog) {
        AddToCollectionDialog(
            onConfirm = { quantity, condition ->
                showAddDialog = false
                actions.onAddToCollection(quantity, condition)
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

/**
 * The user's copies of the card: an add button while none are owned, otherwise each entry's condition
 * and quantity stepper, and a way to add copies in another condition.
 */
@Composable
private fun OwnedSection(details: CardDetails, actions: CardDetailsActions, onAddClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.card_details_owned_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (details.entries.isEmpty()) {
            Text(
                text = stringResource(R.string.card_details_not_owned),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = OWNED_CONTROL_HEIGHT),
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                Text(stringResource(R.string.card_details_add), modifier = Modifier.padding(start = 8.dp))
            }
        }
        details.entries.forEach { entry ->
            ConditionSelector(
                condition = entry.condition,
                onSelect = { actions.onConditionChange(entry, it) },
            )
            QuantityStepper(entry, actions)
        }
        if (details.entries.isNotEmpty()) {
            TextButton(onClick = onAddClick) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                Text(
                    stringResource(R.string.card_details_add_other_condition),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/**
 * The chosen condition; tapping it lists the conditions to choose from. With [labeled], a "Condition"
 * label beside it gives the context, so an unset condition reads "Not specified".
 */
@Composable
private fun ConditionSelector(condition: CardCondition, onSelect: (CardCondition) -> Unit, labeled: Boolean = false) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(if (labeled) condition.choiceLabel() else condition.label())
            Icon(
                painterResource(R.drawable.ic_arrow_drop_down),
                contentDescription = stringResource(R.string.card_details_change_condition),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CONDITION_CHOICES.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.choiceLabel()) },
                    onClick = {
                        expanded = false
                        if (choice != condition) onSelect(choice)
                    },
                    leadingIcon = {
                        if (choice == condition) {
                            Icon(painterResource(R.drawable.ic_check), contentDescription = null)
                        } else {
                            Spacer(Modifier.size(24.dp))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun messageText(message: CardDetailsMessage): String = when (message) {
    CardDetailsMessage.UpdateFailed -> stringResource(R.string.card_details_update_failed)
    is CardDetailsMessage.CopiesCombined -> pluralStringResource(
        R.plurals.card_details_copies_combined,
        message.quantity.value,
        message.quantity.value,
    )
}

/** An entry's copies between − and + in a button-shaped pill. On the last copy, − becomes Remove. */
@Composable
private fun QuantityStepper(entry: CollectionEntry, actions: CardDetailsActions) {
    Surface(
        shape = ButtonDefaults.shape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OWNED_CONTROL_HEIGHT),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val isLastCopy = entry.quantity == Quantity.ONE
            IconButton(onClick = { if (isLastCopy) actions.onRemove(entry) else actions.onDecrement(entry) }) {
                Icon(
                    painterResource(if (isLastCopy) R.drawable.ic_delete else R.drawable.ic_remove),
                    contentDescription = stringResource(
                        if (isLastCopy) R.string.card_details_remove_entry else R.string.card_details_remove_copy,
                    ),
                )
            }
            Text(
                text = pluralStringResource(
                    R.plurals.card_details_owned_total,
                    entry.quantity.value,
                    entry.quantity.value,
                ),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { actions.onIncrement(entry) }) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.card_details_add_copy),
                )
            }
        }
    }
}

/** The card's catalog attributes; those that do not apply to the card are left out. */
@Composable
private fun CardAttributes(card: Card, set: CardSet?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        set?.let { Attribute(stringResource(R.string.card_details_set), it.label()) }
        card.rarity?.let { Attribute(stringResource(R.string.card_details_rarity), it.label()) }
        card.cardType?.let { Attribute(stringResource(R.string.card_details_type), it.label()) }
        if (card.colors.isNotEmpty()) {
            Attribute(stringResource(R.string.card_details_colors), card.colors.map { it.label() }.joinToString())
        }
        card.cost?.let { Attribute(stringResource(R.string.card_details_cost), it.toString()) }
        card.power?.let { Attribute(stringResource(R.string.card_details_power), it.toString()) }
        card.counter?.let { Attribute(stringResource(R.string.card_details_counter), it.toString()) }
        card.effectText?.takeIf { it.isNotBlank() }?.let { effect ->
            Text(
                text = stringResource(R.string.card_details_effect),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(text = effect, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Attribute(label: String, value: String) {
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.35f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.65f),
        )
    }
}

/** The artwork as large as the screen allows; tapping it or pressing Back closes it. */
@Composable
private fun ZoomedCard(card: Card, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val appeared = remember { MutableTransitionState(false).apply { targetState = true } }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(ZOOMED_CARD_TAG)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.card_details_zoom_out),
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visibleState = appeared,
                enter = fadeIn() + scaleIn(initialScale = ZOOM_START_SCALE),
            ) {
                CardImage(
                    card = card,
                    contentDescription = card.name,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun AddToCollectionDialog(
    onConfirm: (quantity: Int, condition: CardCondition) -> Unit,
    onDismiss: () -> Unit,
) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var condition by rememberSaveable { mutableStateOf(CardCondition.UNKNOWN) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.card_details_add)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.card_details_add_quantity),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { quantity-- }, enabled = quantity > 1) {
                        Icon(
                            painterResource(R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.card_details_fewer),
                        )
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 32.dp),
                    )
                    IconButton(onClick = { quantity++ }, enabled = quantity < MAX_COPIES_TO_ADD) {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.card_details_more),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.card_details_condition),
                        modifier = Modifier.weight(1f),
                    )
                    ConditionSelector(condition = condition, onSelect = { condition = it }, labeled = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(quantity, condition) }) { Text(stringResource(R.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun RemoveEntryDialog(
    card: Card,
    entry: CollectionEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.card_details_remove_title)) },
        text = {
            Text(
                pluralStringResource(
                    R.plurals.card_details_remove_message,
                    entry.quantity.value,
                    entry.quantity.value,
                    card.name,
                    entry.condition.label(),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Preview
@Composable
private fun CardDetailsScreenPreview() {
    val card = Card(
        id = "en:OP01-001",
        cardNumber = "OP01-001",
        language = CardLanguage.ENGLISH,
        name = "Roronoa Zoro",
        setId = "en:569101",
        rarity = Rarity.Leader,
        cardType = CardType.Leader,
        colors = listOf(CardColor.Red),
        cost = null,
        power = 5000,
        counter = null,
        effectText = "[DON!! x1] [Your Turn] All of your Characters gain +1000 power.",
        imageUrl = null,
    )
    val entry = CollectionEntry(
        id = "a",
        cardId = card.id,
        quantity = Quantity(2),
        condition = CardCondition.UNKNOWN,
        dateAdded = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )
    OnePieceTCGManagerTheme {
        Surface {
            CardDetailsScreen(
                uiState = CardDetailsUiState.Loaded(
                    CardDetails(card, CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn"), listOf(entry)),
                ),
                actions = CardDetailsActions(),
            )
        }
    }
}
