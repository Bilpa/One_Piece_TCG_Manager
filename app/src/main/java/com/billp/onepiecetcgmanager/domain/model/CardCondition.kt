package com.billp.onepiecetcgmanager.domain.model

/**
 * User-assessed condition of owned copies, on the standard TCG scale.
 *
 * [UNKNOWN] is not a grade: it is the default for copies whose condition has not been assessed.
 */
enum class CardCondition {
    NEAR_MINT,
    LIGHTLY_PLAYED,
    MODERATELY_PLAYED,
    HEAVILY_PLAYED,
    DAMAGED,
    UNKNOWN,
}
