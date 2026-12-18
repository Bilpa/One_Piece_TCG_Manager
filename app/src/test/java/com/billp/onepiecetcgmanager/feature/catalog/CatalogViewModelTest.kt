package com.billp.onepiecetcgmanager.feature.catalog

import androidx.paging.testing.asSnapshot
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCatalogImportRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeUserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardDisplayMode
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogImportResult
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.usecase.CatalogImportLock
import com.billp.onepiecetcgmanager.domain.usecase.EnsureCatalogImported
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardSets
import com.billp.onepiecetcgmanager.domain.usecase.ObserveOwnedQuantities
import com.billp.onepiecetcgmanager.domain.usecase.SearchCards
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zoro = testCard(id = "en:OP01-001", name = "Roronoa Zoro")
    private val law = testCard(
        id = "en:OP01-002",
        name = "Trafalgar Law",
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
        colors = listOf(CardColor.Green),
    )
    private val zoroJapanese = testCard(id = "jp:OP01-001", name = "ロロノア・ゾロ", setId = "jp:550101")

    private val englishSet = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val japaneseSet = CardSet("jp:550101", CardLanguage.JAPANESE, "OP-01", "ROMANCE DAWN")

    private val catalog = FakeCardCatalogRepository(
        cards = listOf(zoro, law, zoroJapanese),
        sets = listOf(englishSet, japaneseSet),
    )
    private val collection = FakeCollectionRepository(catalog)
    private val imports = FakeCatalogImportRepository()
    private val ensureCatalogImported = EnsureCatalogImported(imports, CatalogImportLock())
    private val preferences = FakeUserPreferencesRepository(
        UserPreferences(collectionDisplayMode = CardDisplayMode.LIST),
    )

    // Created on first use, after the rule has replaced the main dispatcher.
    private val viewModel by lazy {
        CatalogViewModel(
            searchCards = SearchCards(catalog),
            observeCardSets = ObserveCardSets(catalog),
            observeOwnedQuantities = ObserveOwnedQuantities(collection),
            ensureCatalogImported = ensureCatalogImported,
            preferencesRepository = preferences,
        )
    }

    /** Keeps [CatalogViewModel.uiState] subscribed, as a visible screen does. */
    private fun TestScope.observeUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun upToDate(language: CardLanguage) =
        CatalogImportResult.UpToDate(language, CatalogVersion(language, Instant.EPOCH))

    @Test
    fun showsEveryCardByDefault() = runTest {
        assertEquals(listOf(zoro, zoroJapanese, law), viewModel.cards.asSnapshot())
    }

    @Test
    fun searchWaitsUntilTypingPauses() = runTest {
        backgroundScope.launch { viewModel.cards.collect {} }
        runCurrent()

        viewModel.onSearchTextChange("  law ")
        assertEquals("  law ", viewModel.searchText.value)
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS - 1)
        runCurrent()
        assertEquals("", catalog.lastQuery?.text)

        advanceTimeBy(2)
        runCurrent()
        assertEquals("law", catalog.lastQuery?.text)
    }

    @Test
    fun filtersNarrowTheResults() = runTest {
        viewModel.onColorToggled(CardColor.Green)
        viewModel.onRarityToggled(Rarity.SuperRare)
        viewModel.onCardTypeToggled(CardType.Character)

        assertEquals(listOf(law), viewModel.cards.asSnapshot())
    }

    @Test
    fun showsTheSavedDisplayModeOfTheCatalog() = runTest {
        observeUiState()

        assertEquals(CardDisplayMode.GRID, viewModel.uiState.value.displayMode)
    }

    @Test
    fun selectingADisplayModeSavesIt() = runTest {
        observeUiState()

        viewModel.onDisplayModeSelected(CardDisplayMode.LIST)
        runCurrent()

        assertEquals(CardDisplayMode.LIST, preferences.preferences.value.catalogDisplayMode)
        assertEquals(CardDisplayMode.LIST, viewModel.uiState.value.displayMode)
        assertEquals(CardDisplayMode.LIST, preferences.preferences.value.collectionDisplayMode)
    }

    @Test
    fun togglingAFilterTwiceRemovesIt() = runTest {
        observeUiState()

        viewModel.onColorToggled(CardColor.Green)
        viewModel.onColorToggled(CardColor.Green)

        assertEquals(emptySet<CardColor>(), viewModel.uiState.value.filters.colors)
        assertFalse(viewModel.uiState.value.filters.isActive)
    }

    @Test
    fun sortOrderIsApplied() = runTest {
        viewModel.onSortSelected(CardSort.RARITY)

        assertEquals(listOf(law, zoro, zoroJapanese), viewModel.cards.asSnapshot())
    }

    @Test
    fun setListFollowsTheSelectedLanguage() = runTest {
        observeUiState()
        assertEquals(listOf(englishSet, japaneseSet), viewModel.uiState.value.sets)

        viewModel.onLanguageSelected(CardLanguage.JAPANESE)

        assertEquals(listOf(japaneseSet), viewModel.uiState.value.sets)
    }

    @Test
    fun changingLanguageClearsASetOfAnotherLanguage() = runTest {
        observeUiState()
        viewModel.onSetSelected(englishSet.id)

        viewModel.onLanguageSelected(CardLanguage.ENGLISH)
        assertEquals(englishSet.id, viewModel.uiState.value.filters.setId)

        viewModel.onLanguageSelected(CardLanguage.JAPANESE)
        assertNull(viewModel.uiState.value.filters.setId)
    }

    @Test
    fun clearFiltersResetsTextAndFiltersButKeepsTheSort() = runTest {
        observeUiState()
        viewModel.onSearchTextChange("zoro")
        viewModel.onLanguageSelected(CardLanguage.ENGLISH)
        viewModel.onSortSelected(CardSort.NAME)
        assertTrue(viewModel.uiState.value.filters.isActive)

        viewModel.onClearFilters()

        assertEquals("", viewModel.searchText.value)
        assertEquals(CatalogFilters(sort = CardSort.NAME), viewModel.uiState.value.filters)
    }

    @Test
    fun ownedQuantitiesAreSummedPerCard() = runTest {
        observeUiState()
        collection.insert(entry("a", zoro.id, CardCondition.NEAR_MINT, 2))
        collection.insert(entry("b", zoro.id, CardCondition.DAMAGED, 1))

        assertEquals(mapOf(zoro.id to 3), viewModel.uiState.value.ownedQuantities)
    }

    @Test
    fun statusFollowsTheCatalogImport() = runTest {
        observeUiState()
        assertEquals(CatalogStatus.PREPARING, viewModel.uiState.value.status)

        imports.result = { CatalogImportResult.Failed(it, "Broken snapshot") }
        ensureCatalogImported()
        assertEquals(CatalogStatus.FAILED, viewModel.uiState.value.status)

        imports.result = ::upToDate
        viewModel.onRetryImport()
        runCurrent()
        assertEquals(CatalogStatus.READY, viewModel.uiState.value.status)
    }

    private fun entry(id: String, cardId: String, condition: CardCondition, quantity: Int) = CollectionEntry(
        id = id,
        cardId = cardId,
        quantity = Quantity(quantity),
        condition = condition,
        dateAdded = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )
}
