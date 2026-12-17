package com.billp.onepiecetcgmanager.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.billp.onepiecetcgmanager.data.local.AppDatabase
import com.billp.onepiecetcgmanager.data.mapper.toEntity
import com.billp.onepiecetcgmanager.domain.model.Card
import com.billp.onepiecetcgmanager.domain.model.CardColor
import com.billp.onepiecetcgmanager.domain.model.CardLanguage
import com.billp.onepiecetcgmanager.domain.model.CardType
import com.billp.onepiecetcgmanager.domain.model.Rarity

fun inMemoryDatabase(): AppDatabase =
    Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        AppDatabase::class.java,
    ).build()

suspend fun AppDatabase.insertCards(vararg cards: Card) {
    cardDao().upsertCardsWithColors(cards.map { it.toEntity() })
}

fun testCard(
    id: String,
    name: String = "Roronoa Zoro",
    setId: String? = if (id.startsWith("jp:")) "jp:550101" else "en:569101",
    colors: List<CardColor> = listOf(CardColor.Red),
    rarity: Rarity? = Rarity.Leader,
    cardType: CardType? = CardType.Leader,
    imageUrl: String? = null,
    isArchived: Boolean = false,
) = Card(
    id = id,
    cardNumber = id.substringAfter(':').substringBefore('_'),
    language = if (id.startsWith("jp:")) CardLanguage.JAPANESE else CardLanguage.ENGLISH,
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
