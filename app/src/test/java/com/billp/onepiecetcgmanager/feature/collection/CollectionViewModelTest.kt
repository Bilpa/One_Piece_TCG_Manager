package com.billp.onepiecetcgmanager.feature.collection

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeUserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.CollectionEntryWithCard
import com.billp.onepiecetcgmanager.domain.model.CollectionSort
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.repository.CollectionRepository
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCollection
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val starter = CardSet("en:569001", CardLanguage.ENGLISH, "ST-01", "Straw Hat Crew")
    private val romanceDawnJapanese = CardSet("jp:550101", CardLanguage.JAPANESE, "OP-01", "ROMANCE DAWN")
    private val unownedSet = CardSet("en:569102", CardLanguage.ENGLISH, "OP-02", "Paramount War")

    private val zoro = testCard(id = "en:OP01-001", name = "Roronoa Zoro", setId = romanceDawn.id)
    private val law = testCard(
        id = "en:OP01-002",
        name = "Trafalgar Law",
        setId = romanceDawn.id,
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
        colors = listOf(CardColor.Green),
    )
    private val zoroJapanese = testCard(id = "jp:OP01-001", name = "ロロノア・ゾロ", setId = romanceDawnJapanese.id)
    private val luffy = testCard(id = "en:ST01-001", name = "Monkey.D.Luffy", setId = starter.id)

    private val catalog = FakeCardCatalogRepository(
        cards = listOf(zoro, law, zoroJapanese, luffy),
        sets = listOf(romanceDawn, starter, romanceDawnJapanese, unownedSet),
    )
    private val collection = FakeCollectionRepository(catalog)
    private val preferences = FakeUserPreferencesRepository(
        UserPreferences(catalogDisplayMode = CardDisplayMode.LIST),
    )

    private fun TestScope.observedViewModel(repository: CollectionRepository = collection): CollectionViewModel {
        val viewModel = CollectionViewModel(ObserveCollection(repository), ObserveCardSets(catalog), preferences)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val CollectionViewModel.loaded: CollectionUiState.Loaded
        get() = uiState.value as CollectionUiState.Loaded

    private val CollectionViewModel.cards: List<Card>
        get() = loaded.entries.map { it.card }

    private suspend fun own(
        card: Card,
        quantity: Int = 1,
        addedSecond: Long,
        condition: CardCondition = CardCondition.UNKNOWN,
        isFavorite: Boolean = false,
    ) {
        collection.insert(
            CollectionEntry(
                id = "${card.id}/$condition",
                cardId = card.id,
                quantity = Quantity(quantity),
                condition = condition,
                isFavorite = isFavorite,
                dateAdded = Instant.ofEpochSecond(addedSecond),
                updatedAt = Instant.ofEpochSecond(addedSecond),
            ),
        )
    }

    private suspend fun ownAll() {
        own(zoro, quantity = 2, addedSecond = 1)
        own(law, addedSecond = 2)
        own(zoroJapanese, addedSecond = 3)
        own(luffy, addedSecond = 4)
    }

    @Test
    fun showsTheSavedDisplayModeOfTheCollection() = runTest {
        val viewModel = observedViewModel()

        assertEquals(CardDisplayMode.GRID, viewModel.loaded.displayMode)
    }

    @Test
    fun selectingADisplayModeSavesIt() = runTest {
        val viewModel = observedViewModel()

        viewModel.onDisplayModeSelected(CardDisplayMode.LIST)
        runCurrent()

        assertEquals(CardDisplayMode.LIST, preferences.preferences.value.collectionDisplayMode)
        assertEquals(CardDisplayMode.LIST, viewModel.loaded.displayMode)
        assertEquals(CardDisplayMode.LIST, preferences.preferences.value.catalogDisplayMode)
    }

    @Test
    fun emptyCollectionHasAnEmptySummary() = runTest {
        val viewModel = observedViewModel()

        assertTrue(viewModel.loaded.summary.isEmpty)
        assertEquals(emptyList<CollectionEntryWithCard>(), viewModel.loaded.entries)
    }

    @Test
    fun showsEntriesNewestFirstWithTheSummary() = runTest {
        ownAll()
        own(zoro, addedSecond = 5, condition = CardCondition.DAMAGED)
        val viewModel = observedViewModel()

        assertEquals(listOf(zoro, luffy, zoroJapanese, law, zoro), viewModel.cards)
        assertEquals(CollectionSummary(distinctCards = 4, totalCopies = 6), viewModel.loaded.summary)
    }

    @Test
    fun searchAppliesImmediately() = runTest {
        ownAll()
        val viewModel = observedViewModel()

        viewModel.onSearchTextChange("zoro")

        assertEquals("zoro", viewModel.searchText.value)
        assertEquals(listOf(zoro), viewModel.cards)
    }

    @Test
    fun filtersAndSortApply() = runTest {
        ownAll()
        val viewModel = observedViewModel()

        viewModel.onSortSelected(CollectionSort.NUMBER)
        assertEquals(listOf(zoro, zoroJapanese, law, luffy), viewModel.cards)

        viewModel.onColorToggled(CardColor.Green)
        assertEquals(listOf(law), viewModel.cards)

        viewModel.onColorToggled(CardColor.Green)
        viewModel.onRarityToggled(Rarity.SuperRare)
        viewModel.onCardTypeToggled(CardType.Character)
        assertEquals(listOf(law), viewModel.cards)
        // The summary still covers the whole collection.
        assertEquals(5, viewModel.loaded.summary.totalCopies)
    }

    @Test
    fun favoritesAndConditionFiltersApplyAndAreCleared() = runTest {
        own(zoro, addedSecond = 1, isFavorite = true)
        own(zoro, addedSecond = 2, condition = CardCondition.DAMAGED, isFavorite = true)
        own(law, addedSecond = 3, condition = CardCondition.DAMAGED)
        own(luffy, addedSecond = 4)
        val viewModel = observedViewModel()

        viewModel.onFavoritesOnlyToggled()
        assertTrue(viewModel.loaded.filters.isActive)
        assertEquals(listOf(zoro, zoro), viewModel.cards)

        viewModel.onConditionToggled(CardCondition.DAMAGED)
        assertEquals(listOf(zoro), viewModel.cards)

        viewModel.onFavoritesOnlyToggled()
        assertEquals(listOf(law, zoro), viewModel.cards)

        viewModel.onClearFilters()
        assertEquals(CollectionFilters(), viewModel.loaded.filters)
        assertEquals(listOf(luffy, law, zoro, zoro), viewModel.cards)
    }

    @Test
    fun setFilterOffersOnlySetsOfOwnedCards() = runTest {
        ownAll()
        val viewModel = observedViewModel()

        // Sets are listed by language, then by set ID.
        assertEquals(listOf(starter, romanceDawn, romanceDawnJapanese), viewModel.loaded.sets)

        viewModel.onLanguageSelected(CardLanguage.JAPANESE)
        assertEquals(listOf(romanceDawnJapanese), viewModel.loaded.sets)
    }

    @Test
    fun setFilterNarrowsEntriesAndIsClearedForAnotherLanguage() = runTest {
        ownAll()
        val viewModel = observedViewModel()

        viewModel.onSetSelected(starter.id)
        assertEquals(listOf(luffy), viewModel.cards)

        viewModel.onLanguageSelected(CardLanguage.JAPANESE)
        assertNull(viewModel.loaded.filters.setId)
        assertEquals(listOf(zoroJapanese), viewModel.cards)
    }

    @Test
    fun clearFiltersKeepsTheSort() = runTest {
        ownAll()
        val viewModel = observedViewModel()
        viewModel.onSearchTextChange("zoro")
        viewModel.onLanguageSelected(CardLanguage.ENGLISH)
        viewModel.onSortSelected(CollectionSort.NAME)
        assertTrue(viewModel.loaded.filters.isActive)

        viewModel.onClearFilters()

        assertEquals("", viewModel.searchText.value)
        assertEquals(CollectionFilters(sort = CollectionSort.NAME), viewModel.loaded.filters)
        assertEquals(listOf(luffy, zoro, law, zoroJapanese), viewModel.cards)
    }

    @Test
    fun collectionChangesAreShown() = runTest {
        val viewModel = observedViewModel()

        own(law, addedSecond = 1)

        assertEquals(listOf(law), viewModel.cards)
    }

    @Test
    fun unreadableCollectionShowsLoadFailed() = runTest {
        val failing = object : CollectionRepository by collection {
            override fun observeEntries(): Flow<List<CollectionEntryWithCard>> = flow { throw IllegalStateException("Database closed") }
        }

        val viewModel = observedViewModel(failing)

        assertEquals(CollectionUiState.LoadFailed, viewModel.uiState.value)
    }
}
