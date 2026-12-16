package com.billp.onepiecetcgmanager.data.repository

import androidx.room.withTransaction
import com.billp.onepiecetcgmanager.data.local.AppDatabase
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import javax.inject.Inject

class RoomTransactionRunner @Inject constructor(
    private val database: AppDatabase,
) : TransactionRunner {
    override suspend fun <R> runInTransaction(block: suspend () -> R): R =
        database.withTransaction { block() }
}
