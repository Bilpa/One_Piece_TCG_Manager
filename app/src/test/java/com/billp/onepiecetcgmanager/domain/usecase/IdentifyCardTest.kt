package com.billp.onepiecetcgmanager.domain.usecase

import com.billp.onepiecetcgmanager.domain.fake.FakeCardCatalogRepository
import com.billp.onepiecetcgmanager.domain.fake.testCard
import com.billp.onepiecetcgmanager.domain.model.CardIdentification
import com.billp.onepiecetcgmanager.domain.model.MatchMethod
import com.billp.onepiecetcgmanager.domain.model.RecognizedText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentifyCardTest {

    private val zoro = testCard(id = "en:OP01-025", name = "Roronoa Zoro")
    private val zoroAltArt = testCard(id = "en:OP01-025_p1", name = "Roronoa Zoro")
    private val zoroJapanese = testCard(id = "jp:OP01-025", name = "ロロノア・ゾロ", setId = "jp:550101")
    private val zoroLeader = testCard(id = "en:ST01-002", name = "Roronoa Zoro")
    private val luffy = testCard(id = "en:OP05-119", name = "Monkey.D.Luffy")
    private val archivedLaw = testCard(id = "en:OP01-047", name = "Trafalgar Law", isArchived = true)

    private val identifyCard = IdentifyCard(
        FakeCardCatalogRepository(cards = listOf(zoroAltArt, zoroJapanese, zoro, zoroLeader, luffy, archivedLaw)),
    )

    private suspend fun identify(vararg lines: String): CardIdentification =
        identifyCard(RecognizedText(lines.toList()))

    private val CardIdentification.ids get() = candidates.map { it.id }

    @Test
    fun aCardNumberFindsEveryPrintingWithTheBasePrintingFirst() = runTest {
        val result = identify("Roronoa Zoro", "5000", "OP01-025")

        assertEquals(MatchMethod.CARD_NUMBER, result.matchMethod)
        assertEquals("OP01-025", result.extractedCardNumber)
        assertNull(result.extractedName)
        assertEquals(listOf(zoro.id, zoroAltArt.id, zoroJapanese.id), result.ids)
    }

    @Test
    fun japaneseTextPutsJapanesePrintingsFirst() = runTest {
        val result = identify("ロロノア・ゾロ", "OP01-025")

        assertEquals(listOf(zoroJapanese.id, zoro.id, zoroAltArt.id), result.ids)
    }

    /** The lines ML Kit read from the English and Japanese printings of this card. */
    @Test
    fun realReadingsRankThePrintingOfTheirLanguageFirst() = runTest {
        val english = identify(
            "3", "SAMPLE", "played", "5000", "CHARACTER", "Roronoa Zoro", "Supernovas/Straw Hat Crew",
            "OPO1-025 R", "BANDAI MADE IN JAPAN", "OPO1-025gの",
        )
        val japanese = identify(
            "3", "5000", "SAMPLE", "CHARACTER", "OPO1-025 E1 1)", "BANDAI MADE IN JAPAN",
            "ロロノア·ゾロ", "超新星/麦わらの一味", "OPO1-025の",
        )

        assertEquals(zoro.id, english.ids.first())
        assertEquals(zoroJapanese.id, japanese.ids.first())
    }

    @Test
    fun aMisreadCardNumberIsCorrectedBeforeTheLookup() = runTest {
        val result = identify("Monkey.D.Luffy", "OPO5-1l9")

        assertEquals("OP05-119", result.extractedCardNumber)
        assertEquals(listOf(luffy.id), result.ids)
    }

    @Test
    fun aNumberWithoutCardsFallsThroughToTheNextNumber() = runTest {
        val result = identify("OP99-999", "ST01-002")

        assertEquals("ST01-002", result.extractedCardNumber)
        assertEquals(listOf(zoroLeader.id), result.ids)
    }

    @Test
    fun withoutACardNumberTheNameIsSearched() = runTest {
        val result = identify("5000", "Roronoa Zoro", "Leader")

        assertEquals(MatchMethod.NAME, result.matchMethod)
        assertNull(result.extractedCardNumber)
        assertEquals("Roronoa Zoro", result.extractedName)
        // Equally similar names: base printings first, then by card number.
        assertEquals(listOf(zoro.id, zoroLeader.id, zoroAltArt.id), result.ids)
    }

    @Test
    fun aJapaneseNameSearchPutsJapanesePrintingsFirst() = runTest {
        val japaneseLuffy = testCard(id = "jp:OP05-119", name = "モンキー・D・ルフィ", setId = "jp:550501")
        val englishLuffy = testCard(id = "en:OP05-119", name = "モンキー・D・ルフィ")
        val identify = IdentifyCard(FakeCardCatalogRepository(cards = listOf(englishLuffy, japaneseLuffy)))

        val result = identify(RecognizedText(listOf("モンキー・D・ルフィ")))

        assertEquals(MatchMethod.NAME, result.matchMethod)
        assertEquals(listOf(japaneseLuffy.id, englishLuffy.id), result.ids)
    }

    @Test
    fun aNameSearchSkipsNumbersAndVeryShortOrLongLines() = runTest {
        val effect = "[On Play] Give up to 1 of your opponent's Characters -2000 power during this turn."
        val result = identify(effect, "+1000", "Zo", "Monkey.D.Luffy")

        assertEquals("Monkey.D.Luffy", result.extractedName)
        assertEquals(listOf(luffy.id), result.ids)
    }

    @Test
    fun aFragmentOfALongerNameIsNotAMatch() = runTest {
        // "SAM" from a cropped "SAMPLE" watermark is part of this name, but far from all of it.
        val samurai = testCard(id = "en:OP01-055", name = "You Can Be My Samurai!!")
        val identify = IdentifyCard(FakeCardCatalogRepository(cards = listOf(samurai)))

        val result = identify(RecognizedText(listOf("SAM", "played")))

        assertEquals(MatchMethod.NONE, result.matchMethod)
        assertTrue(result.candidates.isEmpty())
    }

    @Test
    fun aNameReadWithoutItsLastLettersStillMatches() = runTest {
        val result = identify("Monkey.D.Luf")

        assertEquals(MatchMethod.NAME, result.matchMethod)
        assertEquals(listOf(luffy.id), result.ids)
    }

    @Test
    fun cardsWhoseNameOnlyContainsTheReadLineAreLeftOut() = runTest {
        val zoroOnly = testCard(id = "en:OP09-999", name = "Zoro")
        val identify = IdentifyCard(FakeCardCatalogRepository(cards = listOf(zoro, zoroOnly)))

        val result = identify(RecognizedText(listOf("Zoro")))

        // "Zoro" is only a third of "Roronoa Zoro".
        assertEquals(listOf(zoroOnly.id), result.ids)
    }

    @Test
    fun archivedCardsAreNotSuggested() = runTest {
        assertTrue(identify("OP01-047").candidates.isEmpty())
        assertTrue(identify("Trafalgar Law").candidates.isEmpty())
    }

    @Test
    fun nothingRecognizableGivesAnEmptyResult() = runTest {
        val result = identify("5000", "+1000", "Unknown Pirate")

        assertEquals(CardIdentification(emptyList(), null, null, MatchMethod.NONE), result)
    }

    @Test
    fun similarityIsOneForContainedNamesAndFallsWithEdits() {
        assertEquals(1.0, similarity("roronoazoro", "leaderroronoazoro"), 0.0)
        assertEquals(1.0 - 1.0 / 11, similarity("roronoazoro", "roronoazor0"), 1e-9)
        assertEquals(0.0, similarity("abc", "xyz"), 0.0)
    }
}
