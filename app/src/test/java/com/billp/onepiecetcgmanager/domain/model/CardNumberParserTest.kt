package com.billp.onepiecetcgmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardNumberParserTest {

    private fun parse(vararg lines: String) = CardNumberParser.parse(RecognizedText(lines.toList()))

    @Test
    fun findsEveryNumberFormat() {
        assertEquals(listOf("OP01-001"), parse("OP01-001"))
        assertEquals(listOf("ST13-003"), parse("ST13-003"))
        assertEquals(listOf("EB02-019"), parse("EB02-019"))
        assertEquals(listOf("PRB01-006"), parse("PRB01-006"))
        assertEquals(listOf("P-029"), parse("P-029"))
    }

    @Test
    fun findsANumberAmongOtherText() {
        assertEquals(listOf("OP05-119"), parse("Monkey.D.Luffy", "5000", "SR OP05-119 L 4"))
    }

    @Test
    fun readsLowercaseSpacedAndOtherDashes() {
        assertEquals(listOf("OP01-016"), parse("op01-016"))
        assertEquals(listOf("OP01-016"), parse("OP 01 - 016"))
        assertEquals(listOf("OP01-016"), parse("OP01–016"))
        assertEquals(listOf("OP01-016"), parse("OP01016"))
    }

    @Test
    fun correctsLettersReadInPlaceOfDigits() {
        assertEquals(listOf("OP01-001"), parse("OPO1-OO1"))
        assertEquals(listOf("ST10-015"), parse("STI0-0l5"))
        assertEquals(listOf("EB01-058"), parse("EB01-05B"))
        assertEquals(listOf("OP01-001"), parse("0P01-001"))
        assertEquals(listOf("ST05-001"), parse("5T05-001"))
    }

    @Test
    fun readsFullWidthCharactersFromJapaneseCards() {
        assertEquals(listOf("OP01-001"), parse("ロロノア・ゾロ", "ＯＰ０１－００１"))
        assertEquals(listOf("OP01-001"), parse("OP01ー001"))
    }

    @Test
    fun exactNumbersComeBeforeCorrectedOnes() {
        assertEquals(listOf("OP02-013", "OP01-001"), parse("OPO1-OO1", "OP02-013"))
    }

    @Test
    fun repeatedNumbersAreListedOnce() {
        assertEquals(listOf("OP01-001"), parse("OP01-001", "OP01-001"))
    }

    @Test
    fun ignoresTextThatIsNotACardNumber() {
        assertEquals(emptyList<String>(), parse("5000", "+1000", "Counter", "STRAW HAT CREW", "STOP", "TOP01-001X"))
        // Too few real digits to be a misread number.
        assertEquals(emptyList<String>(), parse("OPOS-LIS"))
        // A promo number needs a dash, so "P" followed by digits is not one.
        assertEquals(emptyList<String>(), parse("P 2000"))
    }

    @Test
    fun recognizesJapaneseScript() {
        assertTrue(RecognizedText(listOf("ロロノア・ゾロ")).hasJapaneseScript)
        assertTrue(RecognizedText(listOf("麦わらの一味")).hasJapaneseScript)
        assertFalse(RecognizedText(listOf("Roronoa Zoro", "ＯＰ０１")).hasJapaneseScript)
    }

    @Test
    fun strayJapaneseCharactersOnEnglishCardsAreNotJapaneseScript() {
        // The rarity badge misread as kana, and the kanji in the attribute icon of English cards.
        assertFalse(RecognizedText(listOf("Roronoa Zoro", "OPO1-025gの")).hasJapaneseScript)
        assertFalse(RecognizedText(listOf("Roronoa Zoro", "斬", "SLASH")).hasJapaneseScript)
        // Dashes and dots misread as their Japanese forms.
        assertFalse(RecognizedText(listOf("Monkey・D・Luffy", "OP01ー001")).hasJapaneseScript)
    }
}
