package com.billp.onepiecetcgmanager.domain.fake

import com.billp.onepiecetcgmanager.core.common.IdGenerator
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity
import com.billp.onepiecetcgmanager.domain.repository.TransactionRunner
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Serializes blocks, standing in for a database transaction. */
class FakeTransactionRunner : TransactionRunner {
    private val mutex = Mutex()
    override suspend fun <R> runInTransaction(block: suspend () -> R): R = mutex.withLock { block() }
}

/** Returns `entry-1`, `entry-2`, ... */
class SequentialIdGenerator : IdGenerator {
    private var next = 1
    override fun newId(): String = "entry-${next++}"
}

/** A clock whose time only changes when the test sets it. */
class MutableClock(var now: Instant = Instant.parse("2026-12-14T10:00:00Z")) : Clock() {
    override fun instant(): Instant = now
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
}

fun testCard(
    id: String = "en:OP01-001",
    cardNumber: String = id.substringAfter(':').substringBefore('_'),
    language: CardLanguage = if (id.startsWith("jp:")) CardLanguage.JAPANESE else CardLanguage.ENGLISH,
    name: String = "Roronoa Zoro",
    setId: String? = "en:569101",
    rarity: Rarity? = Rarity.Leader,
    cardType: CardType? = CardType.Leader,
    colors: List<CardColor> = listOf(CardColor.Red),
    imageUrl: String? = null,
    isArchived: Boolean = false,
) = Card(
    id = id,
    cardNumber = cardNumber,
    language = language,
    name = name,
    setId = setId,
    rarity = rarity,
    cardType = cardType,
    colors = colors,
    cost = null,
    power = 5000,
    counter = null,
    effectText = null,
    imageUrl = imageUrl,
    isArchived = isArchived,
)
