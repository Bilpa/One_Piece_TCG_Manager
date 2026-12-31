package com.billp.onepiecetcgmanager.feature.carddetails

import androidx.lifecycle.SavedStateHandle
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeTransactionRunner
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.fake.SequentialIdGenerator
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.usecase.AddCardToCollection
import com.billp.onepiecetcgmanager.domain.usecase.ChangeEntryCondition
import com.billp.onepiecetcgmanager.domain.usecase.ObserveCardDetails
import com.billp.onepiecetcgmanager.domain.usecase.RemoveCollectionEntry
import com.billp.onepiecetcgmanager.domain.usecase.SetCardFavorite
import com.billp.onepiecetcgmanager.domain.usecase.UpdateCollectionEntryQuantity
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CardDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val zoro = testCard(id = "en:OP01-001", setId = romanceDawn.id)

    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro), sets = listOf(romanceDawn))
    private val collection = FakeCollectionRepository(catalog)
    private val transactions = FakeTransactionRunner()
    private val clock = MutableClock()

    private fun viewModel(cardId: String = zoro.id) = CardDetailsViewModel(
        savedStateHandle = SavedStateHandle(mapOf(CARD_ID_ARG to cardId)),
        observeCardDetails = ObserveCardDetails(catalog, collection),
        addCardToCollection = AddCardToCollection(catalog, collection, transactions, clock, SequentialIdGenerator()),
        updateCollectionEntryQuantity = UpdateCollectionEntryQuantity(collection, transactions, clock),
        removeCollectionEntry = RemoveCollectionEntry(collection),
        changeEntryCondition = ChangeEntryCondition(collection, transactions, clock),
        setCardFavorite = SetCardFavorite(collection, transactions, clock),
    )

    /** Creates the ViewModel and keeps its state subscribed, as a visible screen does. */
    private fun TestScope.observedViewModel(cardId: String = zoro.id): CardDetailsViewModel {
        val viewModel = viewModel(cardId)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private val CardDetailsViewModel.loaded: CardDetailsUiState.Loaded
        get() = uiState.value as CardDetailsUiState.Loaded

    private suspend fun own(quantity: Int, condition: CardCondition = CardCondition.UNKNOWN): CollectionEntry {
        val entry = CollectionEntry(
            id = "owned-$condition",
            cardId = zoro.id,
            quantity = Quantity(quantity),
            condition = condition,
            dateAdded = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
        )
        collection.insert(entry)
        return entry
    }

    @Test
    fun loadingUntilObserved() {
        assertEquals(CardDetailsUiState.Loading, viewModel().uiState.value)
    }

    @Test
    fun showsTheCardItsSetAndItsEntries() = runTest {
        val entry = own(2)
        val viewModel = observedViewModel()

        val details = viewModel.loaded.details
        assertEquals(zoro, details.card)
        assertEquals(romanceDawn, details.set)
        assertEquals(listOf(entry), details.entries)
    }

    @Test
    fun unknownCardIsNotFound() = runTest {
        val viewModel = observedViewModel(cardId = "en:missing")

        assertEquals(CardDetailsUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun addingCreatesAnUnassessedEntryWithTheChosenQuantity() = runTest {
        val viewModel = observedViewModel()

        viewModel.onAddToCollection(3)

        val entry = viewModel.loaded.details.entries.single()
        assertEquals(Quantity(3), entry.quantity)
        assertEquals(CardCondition.UNKNOWN, entry.condition)
    }

    @Test
    fun addingInAConditionCreatesAnEntryInThatCondition() = runTest {
        own(2)
        val viewModel = observedViewModel()

        viewModel.onAddToCollection(1, CardCondition.NEAR_MINT)

        assertEquals(
            listOf(CardCondition.UNKNOWN to Quantity(2), CardCondition.NEAR_MINT to Quantity(1)),
            viewModel.loaded.details.entries.map { it.condition to it.quantity },
        )
    }

    @Test
    fun changingTheConditionUpdatesTheEntry() = runTest {
        val entry = own(2)
        val viewModel = observedViewModel()

        viewModel.onConditionChange(entry, CardCondition.LIGHTLY_PLAYED)

        val changed = viewModel.loaded.details.entries.single()
        assertEquals(entry.id, changed.id)
        assertEquals(CardCondition.LIGHTLY_PLAYED, changed.condition)
        assertNull(viewModel.loaded.message)
    }

    @Test
    fun changingToAnOwnedConditionCombinesTheCopiesAndSaysSo() = runTest {
        val unassessed = own(2)
        own(3, CardCondition.NEAR_MINT)
        val viewModel = observedViewModel()

        viewModel.onConditionChange(unassessed, CardCondition.NEAR_MINT)

        val combined = viewModel.loaded.details.entries.single()
        assertEquals(CardCondition.NEAR_MINT, combined.condition)
        assertEquals(Quantity(5), combined.quantity)
        assertEquals(CardDetailsMessage.CopiesCombined(Quantity(5)), viewModel.loaded.message)

        viewModel.onMessageShown()
        assertNull(viewModel.loaded.message)
    }

    @Test
    fun favoritingMarksEveryEntryAndUnfavoritingClearsThem() = runTest {
        own(2)
        own(1, CardCondition.NEAR_MINT)
        val viewModel = observedViewModel()
        assertFalse(viewModel.loaded.details.isFavorite)

        viewModel.onFavoriteChange(true)
        assertTrue(viewModel.loaded.details.entries.all { it.isFavorite })
        assertTrue(viewModel.loaded.details.isFavorite)

        viewModel.onFavoriteChange(false)
        assertFalse(viewModel.loaded.details.entries.any { it.isFavorite })
        assertNull(viewModel.loaded.message)
    }

    @Test
    fun favoritingACardRemovedElsewhereIsReported() = runTest {
        val entry = own(1)
        val viewModel = observedViewModel()
        collection.delete(entry.id)

        viewModel.onFavoriteChange(true)

        assertEquals(CardDetailsMessage.UpdateFailed, viewModel.loaded.message)
    }

    @Test
    fun changingTheConditionOfAnEntryRemovedElsewhereIsReported() = runTest {
        val entry = own(1)
        val viewModel = observedViewModel()
        collection.delete(entry.id)

        viewModel.onConditionChange(entry, CardCondition.DAMAGED)

        assertEquals(CardDetailsMessage.UpdateFailed, viewModel.loaded.message)
    }

    @Test
    fun addingAgainJoinsTheExistingEntry() = runTest {
        own(2)
        val viewModel = observedViewModel()

        viewModel.onAddToCollection(1)

        assertEquals(Quantity(3), viewModel.loaded.details.entries.single().quantity)
    }

    @Test
    fun incrementAndDecrementChangeTheEntryByOne() = runTest {
        val entry = own(2, CardCondition.NEAR_MINT)
        val viewModel = observedViewModel()

        viewModel.onIncrement(entry)
        assertEquals(Quantity(3), viewModel.loaded.details.entries.single().quantity)

        viewModel.onDecrement(viewModel.loaded.details.entries.single())
        assertEquals(Quantity(2), viewModel.loaded.details.entries.single().quantity)
        assertEquals(CardCondition.NEAR_MINT, viewModel.loaded.details.entries.single().condition)
    }

    @Test
    fun decrementingTheLastCopyAsksBeforeRemoving() = runTest {
        val entry = own(1)
        val viewModel = observedViewModel()

        viewModel.onDecrement(entry)

        assertEquals(entry, viewModel.loaded.pendingRemoval)
        assertEquals(listOf(entry), viewModel.loaded.details.entries)
    }

    @Test
    fun confirmingRemovalDeletesTheEntry() = runTest {
        val entry = own(4)
        val viewModel = observedViewModel()

        viewModel.onRemove(entry)
        viewModel.onConfirmRemoval()

        assertNull(viewModel.loaded.pendingRemoval)
        assertEquals(emptyList<CollectionEntry>(), viewModel.loaded.details.entries)
    }

    @Test
    fun dismissingRemovalKeepsTheEntry() = runTest {
        val entry = own(1)
        val viewModel = observedViewModel()

        viewModel.onDecrement(entry)
        viewModel.onDismissRemoval()

        assertNull(viewModel.loaded.pendingRemoval)
        assertEquals(listOf(entry), viewModel.loaded.details.entries)
    }

    @Test
    fun failedChangeIsReportedUntilShown() = runTest {
        val viewModel = observedViewModel()
        collection.failWrites = true

        viewModel.onAddToCollection(1)
        assertEquals(CardDetailsMessage.UpdateFailed, viewModel.loaded.message)
        assertEquals(emptyList<CollectionEntry>(), viewModel.loaded.details.entries)

        viewModel.onMessageShown()
        assertNull(viewModel.loaded.message)
    }

    @Test
    fun decrementingAnEntryRemovedElsewhereIsReported() = runTest {
        val entry = own(3)
        val viewModel = observedViewModel()
        collection.delete(entry.id)

        viewModel.onDecrement(entry)

        assertEquals(CardDetailsMessage.UpdateFailed, viewModel.loaded.message)
    }
}
