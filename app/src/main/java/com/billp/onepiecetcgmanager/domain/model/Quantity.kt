package com.billp.onepiecetcgmanager.domain.model

/** Number of owned copies in a collection entry. Always greater than zero. */
@JvmInline
value class Quantity(val value: Int) {
    init {
        require(value > 0) { "Quantity must be greater than zero, was $value" }
    }

    /** Adds [other], failing instead of overflowing. */
    operator fun plus(other: Quantity): Quantity = Quantity(Math.addExact(value, other.value))

    override fun toString(): String = value.toString()

    companion object {
        val ONE = Quantity(1)
    }
}
