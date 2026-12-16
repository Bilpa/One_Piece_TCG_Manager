package com.billp.onepiecetcgmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QuantityTest {

    @Test
    fun zeroIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Quantity(0) }
    }

    @Test
    fun negativeIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { Quantity(-3) }
    }

    @Test
    fun plusAddsValues() {
        assertEquals(Quantity(5), Quantity(2) + Quantity(3))
    }

    @Test
    fun plusFailsInsteadOfOverflowing() {
        assertThrows(ArithmeticException::class.java) { Quantity(Int.MAX_VALUE) + Quantity.ONE }
    }
}
