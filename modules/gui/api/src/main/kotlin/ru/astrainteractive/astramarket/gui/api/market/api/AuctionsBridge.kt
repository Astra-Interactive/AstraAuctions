package ru.astrainteractive.astramarket.gui.api.market.api

import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import java.util.UUID

@Suppress("TooManyFunctions")
interface AuctionsBridge {

    suspend fun isInventoryFull(uuid: UUID): Boolean

    suspend fun addItemToInventory(marketSlot: MarketSlot, uuid: UUID): Result<Unit>

    suspend fun itemDesc(marketSlot: MarketSlot): String

    suspend fun maxAllowedAuctionsForPlayer(uuid: UUID): Int?

    fun playerName(uuid: UUID): String?

    fun findPlayerUuid(playerName: String): UUID?

    fun hasExpirePermission(uuid: UUID): Boolean

    fun isItemValid(marketSlot: MarketSlot): Boolean
}
