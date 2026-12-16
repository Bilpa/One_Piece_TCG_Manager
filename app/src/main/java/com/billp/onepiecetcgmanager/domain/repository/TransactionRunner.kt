package com.billp.onepiecetcgmanager.domain.repository

/** Runs a block of repository calls atomically, so read-then-write rules cannot interleave. */
interface TransactionRunner {
    suspend fun <R> runInTransaction(block: suspend () -> R): R
}
