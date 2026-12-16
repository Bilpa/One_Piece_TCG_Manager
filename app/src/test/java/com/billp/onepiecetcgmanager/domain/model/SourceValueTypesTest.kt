package com.billp.onepiecetcgmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceValueTypesTest {

    @Test
    fun knownSourceValuesMapToKnownTypes() {
        assertEquals(CardColor.Purple, CardColor.fromSource("Purple"))
        assertEquals(Rarity.TreasureRare, Rarity.fromSource("TreasureRare"))
        assertEquals(CardType.Stage, CardType.fromSource("Stage"))
    }

    @Test
    fun everyKnownValueRoundTripsThroughItsSourceValue() {
        CardColor.knownValues().forEach { assertEquals(it, CardColor.fromSource(it.sourceValue)) }
        Rarity.knownValues().forEach { assertEquals(it, Rarity.fromSource(it.sourceValue)) }
        CardType.knownValues().forEach { assertEquals(it, CardType.fromSource(it.sourceValue)) }
    }

    @Test
    fun matchingIgnoresCaseAndSurroundingSpaces() {
        assertEquals(CardColor.Red, CardColor.fromSource(" red "))
        assertEquals(Rarity.SuperRare, Rarity.fromSource("SUPERRARE"))
        assertEquals(CardType.Character, CardType.fromSource("character"))
    }

    @Test
    fun unknownSourceValuesArePreservedUnchanged() {
        assertEquals(CardColor.Unknown("Rainbow"), CardColor.fromSource("Rainbow"))
        assertEquals(Rarity.Unknown("Super Parallel "), Rarity.fromSource("Super Parallel "))
        assertEquals(CardType.Unknown("Don"), CardType.fromSource("Don"))
        assertEquals("Rainbow", CardColor.fromSource("Rainbow").sourceValue)
    }
}
