package ru.astrainteractive.astramarket.data.exposed.market

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import ru.astrainteractive.astramarket.data.dao.market.api.LegacyItemConverter
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.exposed.table.AuctionTable
import ru.astrainteractive.klibs.mikro.core.dispatchers.DefaultKotlinDispatchers
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class LegacyAuctionImporterTest {
    private lateinit var directory: File
    private lateinit var h2Database: Database
    private lateinit var sqliteDatabase: Database

    private val textConverter = LegacyItemConverter { bytes ->
        runCatching {
            check(bytes.first() != BROKEN_ITEM_MARK)
            "converted:${bytes.decodeToString()}"
        }
    }

    @BeforeTest
    fun setUp() {
        directory = createTempDirectory("astra-market-migration-test").toFile()
        h2Database = Database.connect(url = "jdbc:h2:${directory.absolutePath}/h2", driver = "org.h2.Driver")
        sqliteDatabase = Database.connect(
            url = "jdbc:sqlite:${directory.absolutePath}/sqlite.db",
            driver = "org.sqlite.JDBC"
        )
    }

    @AfterTest
    fun tearDown() {
        TransactionManager.closeAndUnregister(h2Database)
        TransactionManager.closeAndUnregister(sqliteDatabase)
        directory.deleteRecursively()
    }

    private fun Database.createLegacyTable(idColumn: String, usernameColumn: String = USERNAME_COLUMN) {
        transaction(this) {
            exec(
                """
                CREATE TABLE auctions (
                    id $idColumn,
                    minecraft_uuid TEXT NOT NULL,
                    $usernameColumn
                    "time" BIGINT NOT NULL,
                    item VARBINARY(6132) NOT NULL,
                    price FLOAT NOT NULL,
                    expired BOOLEAN NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private fun Database.insertLegacyLot(item: ByteArray, price: String = "100", expired: Boolean = false) {
        transaction(this) {
            exec(
                """
                INSERT INTO auctions (minecraft_uuid, minecraft_username, "time", item, price, expired)
                VALUES ('$OWNER_UUID', 'Steve', 1700000000123, X'${item.toHexString()}', $price, $expired)
                """.trimIndent()
            )
        }
    }

    private fun Database.countLegacyLots(): Long? {
        return transaction(this) {
            exec("SELECT COUNT(*) FROM auctions") { rows -> if (rows.next()) rows.getLong(1) else null }
        }
    }

    private fun Database.startPlugin(converter: LegacyItemConverter = textConverter): ExposedMarketRepository {
        transaction(this) { SchemaUtils.create(AuctionTable) }
        LegacyAuctionImporter(converter).importLots(this)
        return ExposedMarketRepository(
            databaseFlow = flowOf(this),
            mutex = Mutex(),
            dispatchers = DefaultKotlinDispatchers
        )
    }

    private suspend fun ExposedMarketRepository.loadAll(): List<MarketSlot> {
        return loadSlots(isExpired = false).getOrThrow() + loadSlots(isExpired = true).getOrThrow()
    }

    private suspend fun assertLotsAreMoved(database: Database) {
        database.insertLegacyLot(item = "sword".encodeToByteArray(), price = "999999.5")
        database.insertLegacyLot(
            item = "shield".encodeToByteArray(),
            price = "10.1",
            expired = true
        )

        val repository = database.startPlugin()

        val activeSlot = repository.loadSlots(isExpired = false).getOrThrow().single()
        val expiredSlot = repository.loadSlots(isExpired = true).getOrThrow().single()
        val expectedSlot = MarketSlot(
            id = activeSlot.id,
            minecraftUuid = OWNER_UUID,
            minecraftUsername = "Steve",
            time = Instant.fromEpochMilliseconds(1700000000123),
            item = "converted:sword",
            price = 999999.5f,
            expired = false
        )
        assertEquals(expectedSlot, activeSlot)
        assertEquals("converted:shield", expiredSlot.item)
        assertEquals(10.1f, expiredSlot.price)
    }

    @Test
    fun GIVEN_old_h2_file_WHEN_plugin_starts_THEN_lots_are_available(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN)

            assertLotsAreMoved(h2Database)
        }
    }

    @Test
    fun GIVEN_old_sqlite_file_WHEN_plugin_starts_THEN_lots_are_available(): TestResult {
        return runTest {
            sqliteDatabase.createLegacyTable(SQLITE_ID_COLUMN)

            assertLotsAreMoved(sqliteDatabase)
        }
    }

    @Test
    fun GIVEN_moved_lot_was_sold_WHEN_plugin_restarts_THEN_lot_does_not_come_back(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN)
            h2Database.insertLegacyLot("sword".encodeToByteArray())
            h2Database.insertLegacyLot("shield".encodeToByteArray())
            val repository = h2Database.startPlugin()
            repository.deleteSlot(repository.loadAll().first { slot -> slot.item == "converted:sword" }).getOrThrow()

            val slotsAfterRestart = h2Database.startPlugin().loadAll()

            assertEquals(listOf("converted:shield"), slotsAfterRestart.map(MarketSlot::item))
        }
    }

    @Test
    fun GIVEN_unreadable_item_WHEN_plugin_starts_THEN_its_lot_waits_in_the_old_table(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN)
            h2Database.insertLegacyLot(byteArrayOf(BROKEN_ITEM_MARK))
            h2Database.insertLegacyLot("sword".encodeToByteArray())

            val slots = h2Database.startPlugin().loadAll()

            assertEquals(listOf("converted:sword"), slots.map(MarketSlot::item))
            assertEquals(1L, h2Database.countLegacyLots())

            val slotsAfterFix = h2Database.startPlugin(converter = { Result.success("fixed") }).loadAll()

            assertEquals(setOf("converted:sword", "fixed"), slotsAfterFix.map(MarketSlot::item).toSet())
            assertEquals(0L, h2Database.countLegacyLots())
        }
    }

    @Test
    fun GIVEN_database_rejects_one_lot_WHEN_plugin_starts_THEN_other_lots_are_available(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN)
            h2Database.insertLegacyLot("sword".encodeToByteArray())
            h2Database.insertLegacyLot("rejected".encodeToByteArray())
            h2Database.insertLegacyLot("shield".encodeToByteArray())
            transaction(h2Database) {
                SchemaUtils.create(AuctionTable)
                exec("ALTER TABLE market_slots ADD CHECK (item <> 'converted:rejected')")
            }

            val slots = h2Database.startPlugin().loadAll()

            assertEquals(setOf("converted:sword", "converted:shield"), slots.map(MarketSlot::item).toSet())
            assertEquals(1L, h2Database.countLegacyLots())
        }
    }

    @Test
    fun GIVEN_auctions_table_of_another_plugin_WHEN_plugin_starts_THEN_table_is_not_touched(): TestResult {
        return runTest {
            transaction(h2Database) {
                exec("CREATE TABLE auctions (id INT PRIMARY KEY, seller TEXT NOT NULL)")
                exec("INSERT INTO auctions (id, seller) VALUES (1, 'Steve')")
            }

            assertTrue(h2Database.startPlugin().loadAll().isEmpty())
            assertEquals(1L, h2Database.countLegacyLots())
        }
    }

    @Test
    fun GIVEN_old_file_without_owner_name_WHEN_plugin_starts_THEN_lot_has_empty_owner_name(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN, usernameColumn = "")
            transaction(h2Database) {
                exec(
                    """
                    INSERT INTO auctions (minecraft_uuid, "time", item, price, expired)
                    VALUES ('$OWNER_UUID', 1, X'41', 100, FALSE)
                    """.trimIndent()
                )
            }

            val slot = h2Database.startPlugin().loadAll().single()

            assertEquals("converted:A", slot.item)
            assertEquals("", slot.minecraftUsername)
        }
    }

    @Test
    fun GIVEN_old_file_was_migrated_WHEN_new_lot_is_added_THEN_both_lots_are_available(): TestResult {
        return runTest {
            h2Database.createLegacyTable(H2_ID_COLUMN)
            h2Database.insertLegacyLot("sword".encodeToByteArray())
            val repository = h2Database.startPlugin()

            repository.insertSlot(repository.loadAll().single().copy(item = "new")).getOrThrow()

            assertEquals(setOf("converted:sword", "new"), repository.loadAll().map(MarketSlot::item).toSet())
        }
    }

    @Test
    fun GIVEN_no_old_table_WHEN_plugin_starts_THEN_market_is_empty(): TestResult {
        return runTest {
            assertTrue(h2Database.startPlugin().loadAll().isEmpty())
            assertTrue(sqliteDatabase.startPlugin().loadAll().isEmpty())
        }
    }

    private companion object {
        const val BROKEN_ITEM_MARK: Byte = 0
        const val OWNER_UUID = "550e8400-e29b-41d4-a716-446655440000"
        const val H2_ID_COLUMN = "INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY"
        const val SQLITE_ID_COLUMN = "INTEGER PRIMARY KEY AUTOINCREMENT"
        const val USERNAME_COLUMN = "minecraft_username TEXT DEFAULT '' NOT NULL,"
    }
}
