package com.billp.onepiecetcgmanager.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billp.onepiecetcgmanager.R
import com.billp.onepiecetcgmanager.core.designsystem.OnePieceTCGManagerTheme
import com.billp.onepiecetcgmanager.core.designsystem.component.MessageWithAction
import com.billp.onepiecetcgmanager.core.ui.choiceLabel
import com.billp.onepiecetcgmanager.core.ui.label
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionStatistics
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.model.SetCompletion
import com.billp.onepiecetcgmanager.domain.model.StatisticCount

/** Statistics of the user's collection, connected to its [StatisticsViewModel]. */
@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsScreen(uiState = uiState, onBack = onBack, modifier = modifier)
}

/** Statistics of the user's collection: totals, breakdowns and set completion. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        // The app's scaffold already applies the system bar insets.
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.statistics_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                StatisticsUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                StatisticsUiState.LoadFailed ->
                    MessageWithAction(message = stringResource(R.string.statistics_load_failed))
                is StatisticsUiState.Loaded ->
                    if (uiState.statistics.summary.isEmpty) {
                        MessageWithAction(message = stringResource(R.string.statistics_empty))
                    } else {
                        StatisticsContent(uiState.statistics)
                    }
            }
        }
    }
}

@Composable
private fun StatisticsContent(statistics: CollectionStatistics) {
    val totalCopies = statistics.summary.totalCopies
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(
            text = stringResource(
                R.string.collection_summary,
                pluralStringResource(
                    R.plurals.collection_summary_cards,
                    statistics.summary.distinctCards,
                    statistics.summary.distinctCards,
                ),
                pluralStringResource(R.plurals.collection_summary_copies, totalCopies, totalCopies),
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Breakdown(stringResource(R.string.statistics_languages), statistics.byLanguage, totalCopies) { it.label() }
        Breakdown(stringResource(R.string.statistics_rarities), statistics.byRarity, totalCopies) {
            it?.label() ?: stringResource(R.string.statistics_no_rarity)
        }
        Breakdown(
            title = stringResource(R.string.statistics_colors),
            counts = statistics.byColor,
            totalCopies = totalCopies,
            note = stringResource(R.string.statistics_colors_note),
        ) { it.label() }
        Breakdown(stringResource(R.string.statistics_conditions), statistics.byCondition, totalCopies) {
            it.choiceLabel()
        }
        SetCompletionSection(statistics.sets)
    }
}

/** A titled list of bars, each showing a group's share of all copies. */
@Composable
private fun <T> Breakdown(
    title: String,
    counts: List<StatisticCount<T>>,
    totalCopies: Int,
    note: String? = null,
    label: @Composable (T) -> String,
) {
    Section(title, note) {
        counts.forEach { count ->
            val copies = pluralStringResource(R.plurals.collection_summary_copies, count.copies, count.copies)
            BarRow(
                label = label(count.value),
                value = count.copies.toString(),
                fraction = count.copies.toFloat() / totalCopies,
                description = stringResource(R.string.statistics_count_description, label(count.value), copies),
            )
        }
    }
}

@Composable
private fun SetCompletionSection(sets: List<SetCompletion>) {
    val severalLanguages = sets.map { it.set.language }.distinct().size > 1
    Section(stringResource(R.string.statistics_sets), stringResource(R.string.statistics_sets_note)) {
        sets.forEach { completion ->
            val setLabel = completion.set.label(severalLanguages)
            // Rounded down, so only a complete set shows 100 %; a started set never shows 0 %.
            val percent = completion.ownedCardNumbers * 100 / completion.totalCardNumbers
            BarRow(
                label = setLabel,
                value = if (percent == 0) {
                    stringResource(
                        R.string.statistics_set_progress_under_one_percent,
                        completion.ownedCardNumbers,
                        completion.totalCardNumbers,
                    )
                } else {
                    stringResource(
                        R.string.statistics_set_progress,
                        completion.ownedCardNumbers,
                        completion.totalCardNumbers,
                        percent,
                    )
                },
                fraction = completion.fraction,
                description = pluralStringResource(
                    R.plurals.statistics_set_description,
                    completion.totalCardNumbers,
                    setLabel,
                    completion.ownedCardNumbers,
                    completion.totalCardNumbers,
                ),
            )
        }
    }
}

@Composable
private fun Section(title: String, note: String?, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        content()
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A label and value above a bar; read out as one [description]. */
@Composable
private fun BarRow(label: String, value: String, fraction: Float, description: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
    }
}

@Preview
@Composable
private fun StatisticsScreenPreview() {
    val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "ROMANCE DAWN")
    OnePieceTCGManagerTheme {
        Surface {
            StatisticsScreen(
                uiState = StatisticsUiState.Loaded(
                    CollectionStatistics(
                        summary = CollectionSummary(distinctCards = 8, totalCopies = 12),
                        byLanguage = listOf(StatisticCount(CardLanguage.ENGLISH, 12)),
                        byRarity = listOf(StatisticCount(Rarity.Leader, 4), StatisticCount(Rarity.SuperRare, 8)),
                        byColor = listOf(StatisticCount(CardColor.Red, 9), StatisticCount(CardColor.Green, 5)),
                        byCondition = listOf(
                            StatisticCount(CardCondition.NEAR_MINT, 7),
                            StatisticCount(CardCondition.UNKNOWN, 5),
                        ),
                        sets = listOf(SetCompletion(romanceDawn, ownedCardNumbers = 8, totalCardNumbers = 121)),
                    ),
                ),
                onBack = {},
            )
        }
    }
}
