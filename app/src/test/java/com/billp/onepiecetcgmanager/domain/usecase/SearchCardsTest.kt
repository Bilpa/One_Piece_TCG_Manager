package com.billp.onepiecetcgmanager.domain.usecase

import androidx.paging.testing.asSnapshot
import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchCardsTest {

    private val zoro = testCard(id = "en:OP01-001", name = "Roronoa Zoro")
    private val law = testCard(
        id = "en:OP01-002",
        name = "Trafalgar Law",
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
        colors = listOf(CardColor.Green, CardColor.Red),
    )
    private val zoroJapanese =
        testCard(id = "jp:OP01-001", name = "ロロノア・ゾロ", setId = "jp:550101")

    private val catalog = FakeCardCatalogRepository(cards = listOf(zoro, law, zoroJapanese))
    private val searchCards = SearchCards(catalog)

    @Test
    fun searchTextIsTrimmedBeforeQuerying() = runTest {
        searchCards(CardQuery(text = "  zoro \n", language = CardLanguage.ENGLISH)).asSnapshot()

        assertEquals(CardQuery(text = "zoro", language = CardLanguage.ENGLISH), catalog.lastQuery)
    }

    @Test
    fun resultsComeFromTheCatalog() = runTest {
        val results = searchCards(CardQuery(text = "OP01-001")).asSnapshot()

        assertEquals(listOf(zoro, zoroJapanese), results)
    }

    @Test
    fun filtersAndSortArePassedThrough() = runTest {
        val query = CardQuery(
            colors = setOf(CardColor.Green),
            rarities = setOf(Rarity.SuperRare),
            cardTypes = setOf(CardType.Character),
            sort = CardSort.RARITY,
        )

        val results = searchCards(query).asSnapshot()

        assertEquals(query, catalog.lastQuery)
        assertEquals(listOf(law), results)
    }
}
