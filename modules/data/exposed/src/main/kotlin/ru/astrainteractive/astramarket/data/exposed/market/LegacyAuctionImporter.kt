package ru.astrainteractive.astramarket.data.exposed.market

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.exists
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.vendors.currentDialectMetadata
import ru.astrainteractive.astramarket.data.dao.market.api.LegacyItemConverter
import ru.astrainteractive.astramarket.data.exposed.table.AuctionTable
import ru.astrainteractive.astramarket.data.exposed.table.LegacyAuctionTable
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import kotlin.Result.Companion.failure

internal class LegacyAuctionImporter(
    private val legacyItemConverter: LegacyItemConverter
) : Logger by JUtiltLogger("AstraMarket-LegacyAuctionImporter") {

    private fun loadLegacyColumns(): List<Column<*>> {
        if (!LegacyAuctionTable.exists()) return emptyList()
        val existingColumnNames = currentDialectMetadata.tableColumns(LegacyAuctionTable)[LegacyAuctionTable]
            .orEmpty()
            .map { column -> column.name.lowercase() }
        return LegacyAuctionTable.columns.filter { column -> column.name.lowercase() in existingColumnNames }
    }

    fun importLots(database: Database) {
        runCatching {
            val columns = transaction(database) { loadLegacyColumns() }
            if (columns.isEmpty()) return
            if (!columns.containsAll(LegacyAuctionTable.columns - LegacyAuctionTable.minecraftUsername)) {
                warn { "#importLots table auctions belongs to another plugin, import is skipped" }
                return
            }
            val lotIds = transaction(database) {
                LegacyAuctionTable.select(LegacyAuctionTable.id)
                    .orderBy(LegacyAuctionTable.id, SortOrder.ASC)
                    .map { row -> row[LegacyAuctionTable.id].value }
            }
            if (lotIds.isEmpty()) return
            val movedCount = lotIds.count { lotId ->
                runCatching {
                    transaction(database) {
                        val row = LegacyAuctionTable.select(columns).where { LegacyAuctionTable.id.eq(lotId) }.single()
                        legacyItemConverter.convert(row[LegacyAuctionTable.item]).onSuccess { encodedItem ->
                            AuctionTable.insert { statement ->
                                statement[AuctionTable.minecraftUuid] = row[LegacyAuctionTable.minecraftUuid]
                                statement[AuctionTable.minecraftUsername] = row
                                    .getOrNull(LegacyAuctionTable.minecraftUsername)
                                    .orEmpty()
                                statement[AuctionTable.time] = row[LegacyAuctionTable.time]
                                statement[AuctionTable.item] = encodedItem
                                statement[AuctionTable.price] = row[LegacyAuctionTable.price].toDouble()
                                statement[AuctionTable.expired] = row[LegacyAuctionTable.expired]
                            }
                            LegacyAuctionTable.deleteWhere { LegacyAuctionTable.id.eq(lotId) }
                        }
                    }
                }
                    .getOrElse(::failure)
                    .onFailure { t -> error(t) { "#importLots lot $lotId is not moved" } }
                    .isSuccess
            }
            info { "#importLots moved $movedCount of ${lotIds.size} lots" }
        }.onFailure { t -> error(t) { "#importLots failed, old lots will be moved at the next start" } }
    }
}
