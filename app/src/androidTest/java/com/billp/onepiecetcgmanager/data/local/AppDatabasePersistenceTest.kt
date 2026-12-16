package com.billp.onepiecetcgmanager.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.billp.onepiecetcgmanager.data.insertCards
import com.billp.onepiecetcgmanager.data.mapper.toDomain
import com.billp.onepiecetcgmanager.data.mapper.toEntity
import com.billp.onepiecetcgmanager.data.testCard
import com.billp.onepiecetcgmanager.domain.model.CardCondition
import com.billp.onepiecetcgmanager.domain.model.CollectionEntry
import com.billp.onepiecetcgmanager.domain.model.Quantity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** File-backed database tests: data survives reopening, and the exported schema is valid. */
@RunWith(AndroidJUnit4::class)
class AppDatabasePersistenceTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val migrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @After
    fun tearDown() {
        context.deleteDatabase(TEST_DB)
    }

    private fun openDatabase(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, TEST_DB).build()

    @Test
    fun dataSurvivesClosingAndReopeningTheDatabase() = runTest {
        val card = testCard("en:OP01-001")
        val entry = CollectionEntry(
            id = "entry-1",
            cardId = card.id,
            quantity = Quantity(3),
            condition = CardCondition.NEAR_MINT,
            dateAdded = Instant.parse("2026-12-17T09:00:00Z"),
            updatedAt = Instant.parse("2026-12-17T09:00:00Z"),
        )
        openDatabase().apply {
            insertCards(card)
            collectionDao().insert(entry.toEntity())
            close()
        }

        val reopened = openDatabase()
        try {
            assertEquals(card, reopened.cardDao().getCard(card.id)?.toDomain())
            assertEquals(entry, reopened.collectionDao().getEntry(entry.id)?.toDomain())
        } finally {
            reopened.close()
        }
    }

    @Test
    fun exportedVersion1SchemaMatchesTheEntities() {
        migrationTestHelper.createDatabase(TEST_DB, 1).close()

        // Validates the database created from the exported schema against the current entities.
        migrationTestHelper.runMigrationsAndValidate(TEST_DB, 1, true).close()
    }

    private companion object {
        const val TEST_DB = "persistence-test.db"
    }
}
