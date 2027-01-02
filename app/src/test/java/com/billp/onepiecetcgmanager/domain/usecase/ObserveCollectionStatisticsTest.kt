package com.billp.onepiecetcgmanager.domain.usecase

import app.cash.turbine.test
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeCollectionRepository
import com.billp.onepiecetcgmanager.domain.fake.FakeTransactionRunner
import com.billp.onepiecetcgmanager.domain.fake.MutableClock
import com.billp.onepiecetcgmanager.domain.fake.SequentialIdGenerator
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CollectionSummary
import com.billp.onepiecetcgmanager.domain.model.Quantity
import com.billp.onepiecetcgmanager.domain.model.SetCompletion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveCollectionStatisticsTest {

    private val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
    private val zoro = testCard(id = "en:OP01-001")
    private val zoroAltArt = testCard(id = "en:OP01-001_p1")
    private val law = testCard(id = "en:OP01-002")
    private val archived = testCard(id = "en:OP01-003", isArchived = true)

    private val catalog = FakeCardCatalogRepository(
        cards = listOf(zoro, zoroAltArt, law, archived),
        sets = listOf(romanceDawn),
    )
    private val collection = FakeCollectionRepository(catalog)
    private val addCard =
        AddCardToCollection(catalog, collection, FakeTransactionRunner(), MutableClock(), SequentialIdGenerator())
    private val observeStatistics = ObserveCollectionStatistics(collection, catalog, ObserveCardSets(catalog))

    @Test
    fun followsTheCollectionAndCountsTheSetsCardNumbersFromTheCatalog() = runTest {
        observeStatistics().test {
            assertEquals(CollectionSummary(0, 0), awaitItem().summary)

            addCard(zoroAltArt.id, Quantity(2))
            val statistics = awaitItem()
            assertEquals(CollectionSummary(1, 2), statistics.summary)
            // OP01-001, OP01-002 and the archived OP01-003: three card numbers.
            assertEquals(listOf(SetCompletion(romanceDawn, 1, 3)), statistics.sets)

            addCard(zoro.id)
            assertEquals(listOf(SetCompletion(romanceDawn, 1, 3)), awaitItem().sets)
        }
    }
}
