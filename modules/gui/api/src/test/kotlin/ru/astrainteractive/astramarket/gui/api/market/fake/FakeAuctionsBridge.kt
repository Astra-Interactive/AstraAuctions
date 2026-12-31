package ru.astrainteractive.astramarket.gui.api.market.fake

import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.model.ItemDeliveryError
import java.util.UUID

class FakeAuctionsBridge(
    private val names: Map<UUID, String>
) : AuctionsBridge {
    var isInventoryFull = false
    var isItemValid = true
    var permissionLimit: Int? = null
    var hasExpirePermission = false
    val itemsGiven = mutableListOf<GivenItem>()
    val offlinePlayers = mutableSetOf<UUID>()

    override suspend fun isInventoryFull(uuid: UUID): Boolean = isInventoryFull

    override suspend fun addItemToInventory(marketSlot: MarketSlot, uuid: UUID): Result<Unit> {
        if (uuid in offlinePlayers) return Result.failure(ItemDeliveryError.ReceiverOffline(uuid))
        itemsGiven += GivenItem(marketSlot, uuid)
        return Result.success(Unit)
    }

    override suspend fun itemDesc(marketSlot: MarketSlot): String = "Diamond"

    override suspend fun maxAllowedAuctionsForPlayer(uuid: UUID): Int? = permissionLimit

    override fun playerName(uuid: UUID): String? = names[uuid]

    override fun findPlayerUuid(playerName: String): UUID? {
        return names.entries.firstOrNull { entry -> entry.value.equals(playerName, ignoreCase = true) }?.key
    }

    override fun hasExpirePermission(uuid: UUID): Boolean = hasExpirePermission

    override fun isItemValid(marketSlot: MarketSlot): Boolean = isItemValid

    data class GivenItem(val marketSlot: MarketSlot, val receiver: UUID)
}
