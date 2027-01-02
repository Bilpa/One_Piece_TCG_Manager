package com.billp.onepiecetcgmanager.feature.statistics

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.SetCompletion
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCollectionStatistics
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val zoro = testCard(id = "en:OP01-001")
    private val law = testCard(id = "en:OP01-002")

    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro, law), sets = listOf(romanceDawn))
    private val collection = FakeCollectionRepository(catalog)

    private fun TestScope.observedViewModel(repository: CollectionRepository = collection): StatisticsViewModel {
        val viewModel = StatisticsViewModel(ObserveCollectionStatistics(repository, catalog, ObserveCardSets(catalog)))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val StatisticsViewModel.loaded: StatisticsUiState.Loaded
        get() = uiState.value as StatisticsUiState.Loaded

    @Test
    fun loadingUntilObserved() {
        val viewModel = StatisticsViewModel(ObserveCollectionStatistics(collection, catalog, ObserveCardSets(catalog)))

        assertEquals(StatisticsUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun showsTheStatisticsAndFollowsTheCollection() = runTest {
        val viewModel = observedViewModel()
        assertEquals(CollectionSummary(0, 0), viewModel.loaded.statistics.summary)

        collection.insert(
            CollectionEntry(
                id = "a",
                cardId = zoro.id,
                quantity = Quantity(3),
                condition = CardCondition.NEAR_MINT,
                dateAdded = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )

        val statistics = viewModel.loaded.statistics
        assertEquals(CollectionSummary(1, 3), statistics.summary)
        assertEquals(listOf(SetCompletion(romanceDawn, 1, 2)), statistics.sets)
    }

    @Test
    fun unreadableCollectionShowsLoadFailed() = runTest {
        val broken = object : CollectionRepository by collection {
            override fun observeEntries(): Flow<List<CollectionEntryWithCard>> =
                flow { throw IllegalStateException("Database closed") }
        }

        assertEquals(StatisticsUiState.LoadFailed, observedViewModel(broken).uiState.value)
    }
}
