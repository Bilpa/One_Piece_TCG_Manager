package com.billp.onepiecetcgmanager.data.repository

import androidx.paging.testing.asSnapshot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.billp.onepiecetcgmanager.data.inMemoryDatabase
import com.billp.onepiecetcgmanager.data.insertCards
import com.billp.onepiecetcgmanager.data.mapper.toEntity
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardQuery
import com.billp.onepiecetcgmanager.domain.model.CardSet
import com.billp.onepiecetcgmanager.domain.model.CardSort
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.CatalogVersion
import com.billp.onepiecetcgmanager.domain.model.Rarity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class RoomCardCatalogRepositoryTest {

    private val database = inMemoryDatabase()
    private val repository = RoomCardCatalogRepository(
        database.cardDao(),
        database.cardSetDao(),
        database.catalogVersionDao(),
    )

    private val zoro = testCard("en:OP01-001", name = "Roronoa Zoro")
    private val zoroAltArt = testCard("en:OP01-001_p1", name = "Roronoa Zoro")
    private val law = testCard(
        "en:OP01-002",
        name = "Trafalgar Law",
        colors = listOf(CardColor.Green, CardColor.Red),
        rarity = Rarity.SuperRare,
        cardType = CardType.Character,
    )
    private val percentCard = testCard("en:ST01-012", name = "100% Luffy", setId = "en:569001")
    private val archived = testCard("en:OP01-003", name = "Archived Zoro", isArchived = true)
    private val zoroJapanese = testCard("jp:OP01-001", name = "ロロノア・ゾロ")

    @Before
    fun setUp() = runTest {
        database.insertCards(zoro, zoroAltArt, law, percentCard, archived, zoroJapanese)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun ids(query: CardQuery) = repository.observeCards(query).first().map { it.id }

    @Test
    fun emptyQueryReturnsAllActiveCardsOrderedByNumberThenId() = runTest {
        assertEquals(
            listOf(zoro.id, zoroAltArt.id, zoroJapanese.id, law.id, percentCard.id),
            ids(CardQuery()),
        )
    }

    @Test
    fun cardsByNumberReturnsEveryActivePrintingOfThatNumber() = runTest {
        assertEquals(
            listOf(zoro.id, zoroAltArt.id, zoroJapanese.id),
            repository.cardsByNumber("OP01-001").map { it.id },
        )
    }

    @Test
    fun cardNumberCountsCountDistinctNumbersPerSetIncludingArchivedCards() = runTest {
        // en:569101 holds OP01-001 (twice, with its alternate art), OP01-002 and the archived OP01-003.
        assertEquals(
            mapOf("en:569101" to 3, "en:569001" to 1),
            repository.cardNumberCounts(setOf("en:569101", "en:569001", "en:000000")),
        )
        assertEquals(emptyMap<String, Int>(), repository.cardNumberCounts(setOf("en:000000")))
    }

    @Test
    fun cardsByNumberMatchesTheWholeNumberOnly() = runTest {
        // OP01-003 is archived; a partial number matches nothing.
        assertEquals(emptyList<String>(), repository.cardsByNumber("OP01-003").map { it.id })
        assertEquals(emptyList<String>(), repository.cardsByNumber("OP01-00").map { it.id })
    }

    @Test
    fun textMatchesNameCaseInsensitively() = runTest {
        assertEquals(listOf(zoro.id, zoroAltArt.id), ids(CardQuery(text = "zORo")))
    }

    @Test
    fun textMatchesPartOfTheCardNumber() = runTest {
        assertEquals(listOf(law.id), ids(CardQuery(text = "01-002")))
    }

    @Test
    fun textMatchesJapaneseNames() = runTest {
        assertEquals(listOf(zoroJapanese.id), ids(CardQuery(text = "ゾロ")))
    }

    @Test
    fun wildcardCharactersInTextAreMatchedLiterally() = runTest {
        assertEquals(listOf(percentCard.id), ids(CardQuery(text = "100%")))
        assertEquals(emptyList<String>(), ids(CardQuery(text = "_")))
    }

    @Test
    fun languageAndSetFiltersCombine() = runTest {
        assertEquals(listOf(zoroJapanese.id), ids(CardQuery(language = CardLanguage.JAPANESE)))
        assertEquals(listOf(percentCard.id), ids(CardQuery(language = CardLanguage.ENGLISH, setId = "en:569001")))
    }

    @Test
    fun archivedCardsAreOnlyIncludedOnRequest() = runTest {
        assertEquals(emptyList<String>(), ids(CardQuery(text = "Archived")))
        assertEquals(listOf(archived.id), ids(CardQuery(text = "Archived", includeArchived = true)))
    }

    @Test
    fun colorFilterMatchesCardsWithAnyOfTheColors() = runTest {
        assertEquals(listOf(law.id), ids(CardQuery(colors = setOf(CardColor.Green))))
        assertEquals(listOf(law.id), ids(CardQuery(colors = setOf(CardColor.Green, CardColor.Blue))))
        assertEquals(
            listOf(zoro.id, zoroAltArt.id, zoroJapanese.id, law.id, percentCard.id),
            ids(CardQuery(colors = setOf(CardColor.Red))),
        )
    }

    @Test
    fun rarityAndTypeFiltersCombineWithText() = runTest {
        assertEquals(listOf(law.id), ids(CardQuery(rarities = setOf(Rarity.SuperRare))))
        assertEquals(listOf(law.id), ids(CardQuery(cardTypes = setOf(CardType.Character, CardType.Event))))
        assertEquals(emptyList<String>(), ids(CardQuery(text = "zoro", cardTypes = setOf(CardType.Character))))
    }

    @Test
    fun unknownValuesAreFilteredCaseInsensitively() = runTest {
        val mythic = testCard(
            "en:OP09-001",
            name = "Mythic",
            colors = listOf(CardColor.Unknown("Gold")),
            rarity = Rarity.Unknown("Mythic"),
            cardType = CardType.Unknown("Don"),
        )
        database.insertCards(mythic)

        assertEquals(listOf(mythic.id), ids(CardQuery(colors = setOf(CardColor.Unknown("GOLD")))))
        assertEquals(listOf(mythic.id), ids(CardQuery(rarities = setOf(Rarity.Unknown("mythic")))))
        assertEquals(listOf(mythic.id), ids(CardQuery(cardTypes = setOf(CardType.Unknown("don")))))
    }

    @Test
    fun nameSortIgnoresCaseAndBreaksTiesByNumber() = runTest {
        database.insertCards(testCard("en:OP02-001", name = "nami"))

        assertEquals(
            listOf(percentCard.id, "en:OP02-001", zoro.id, zoroAltArt.id, law.id, zoroJapanese.id),
            ids(CardQuery(sort = CardSort.NAME)),
        )
    }

    @Test
    fun raritySortMatchesTheDomainRarityOrder() = runTest {
        val rarities = Rarity.knownValues() + Rarity.Unknown("Mythic") + null
        // Card numbers run against the rarity order, so the result cannot come from the tie-break.
        val cards = rarities.mapIndexed { index, rarity ->
            testCard("en:RS01-%03d".format(rarities.size - index), name = "Rarity $index", setId = "en:rs", rarity = rarity)
        }
        database.insertCards(*cards.toTypedArray())

        val expected = cards.sortedWith(
            compareBy({ it.rarity?.sortRank ?: Rarity.UNKNOWN_SORT_RANK }, { it.cardNumber }, { it.id }),
        ).map { it.id }
        assertEquals(expected, ids(CardQuery(setId = "en:rs", sort = CardSort.RARITY)))
    }

    @Test
    fun pagedCardsLoadEveryMatchInOrder() = runTest {
        val many = (1..150).map { testCard("en:PG01-%03d".format(it), name = "Paged $it", setId = "en:pg") }
        database.insertCards(*many.reversed().toTypedArray())

        val loaded = repository.pagedCards(CardQuery(setId = "en:pg")).asSnapshot {
            appendScrollWhile { true }
        }

        assertEquals(many, loaded)
    }

    @Test
    fun pagedCardsApplyTheSameFilters() = runTest {
        val loaded = repository.pagedCards(CardQuery(text = "zoro", colors = setOf(CardColor.Red))).asSnapshot()

        assertEquals(listOf(zoro, zoroAltArt), loaded)
    }

    @Test
    fun getCardReturnsTheFullCardIncludingArchivedOnes() = runTest {
        assertEquals(law, repository.getCard(law.id))
        assertEquals(archived, repository.getCard(archived.id))
        assertNull(repository.getCard("en:missing"))
    }

    @Test
    fun upsertingACardReplacesItsFieldsAndColors() = runTest {
        val updated = law.copy(name = "Trafalgar D. Water Law", rarity = Rarity.Unknown("New"), colors = listOf(CardColor.Blue))

        database.insertCards(updated)

        assertEquals(updated, repository.getCard(law.id))
    }

    @Test
    fun observedCardsFollowCatalogChanges() = runTest {
        val query = CardQuery(text = "Nami")
        assertEquals(emptyList<String>(), ids(query))

        database.insertCards(testCard("en:OP01-016", name = "Nami"))

        assertEquals(listOf("en:OP01-016"), ids(query))
    }

    @Test
    fun setsAreFilteredByLanguage() = runTest {
        val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
        val starter = CardSet("en:569001", CardLanguage.ENGLISH, "ST-01", "Straw Hat Crew")
        val japanese = CardSet("jp:550101", CardLanguage.JAPANESE, "OP-01", "ROMANCE DAWN")
        database.cardSetDao().upsertSets(listOf(romanceDawn, starter, japanese).map { it.toEntity() })

        assertEquals(listOf(starter, romanceDawn), repository.observeSets(CardLanguage.ENGLISH).first())
    }

    @Test
    fun getSetReturnsTheSetOrNull() = runTest {
        val romanceDawn = CardSet("en:569101", CardLanguage.ENGLISH, "OP-01", "Romance Dawn")
        database.cardSetDao().upsertSets(listOf(romanceDawn.toEntity()))

        assertEquals(romanceDawn, repository.getSet(romanceDawn.id))
        assertNull(repository.getSet("en:missing"))
    }

    @Test
    fun installedVersionIsPerLanguage() = runTest {
        val version = CatalogVersion(CardLanguage.ENGLISH, Instant.parse("2026-12-01T03:00:00Z"))
        database.catalogVersionDao().upsert(version.toEntity())

        assertEquals(version, repository.installedVersion(CardLanguage.ENGLISH))
        assertNull(repository.installedVersion(CardLanguage.JAPANESE))
    }
}
