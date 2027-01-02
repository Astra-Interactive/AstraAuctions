@file:Suppress("KindImportDirection")

package ru.astrainteractive.astramarket.gui.bukkit.market.bukkit

import kotlinx.coroutines.withContext
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astralibs.server.permission.asKPermissible
import ru.astrainteractive.astralibs.server.util.giveOrDrop
import ru.astrainteractive.astramarket.core.item.ItemStackSerializer
import ru.astrainteractive.astramarket.core.settings.model.PluginPermission
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.model.ItemDeliveryError
import ru.astrainteractive.klibs.mikro.core.coroutines.propagateCancellationException
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import java.util.UUID
import kotlin.Result.Companion.success

@Suppress("TooManyFunctions")
internal class BukkitAuctionsBridge(
    private val dispatchers: KotlinDispatchers
) : AuctionsBridge,
    Logger by JUtiltLogger("AstraMarket-BukkitAuctionsBridge") {

    private fun ItemStack.displayNameOrMaterialName(): String {
        val name = itemMeta?.displayName
        if (name.isNullOrEmpty()) return type.name
        return name
    }

    private fun give(itemStack: ItemStack, uuid: UUID): Result<Unit> {
        val player = Bukkit.getPlayer(uuid)
            ?.takeUnless { onlinePlayer -> onlinePlayer.isDead }
            ?: return Result.failure(ItemDeliveryError.ReceiverOffline(uuid))
        return runCatching {
            player.giveOrDrop(item = itemStack, amount = itemStack.amount)
        }
            .propagateCancellationException()
            .fold(
                onSuccess = { success(Unit) },
                onFailure = { t -> Result.failure(ItemDeliveryError.Interrupted(uuid, t)) }
            )
    }

    override suspend fun isInventoryFull(uuid: UUID): Boolean {
        val isFull = Bukkit.getPlayer(uuid)?.inventory?.firstEmpty() == -1
        return isFull
    }

    override suspend fun addItemToInventory(marketSlot: MarketSlot, uuid: UUID): Result<Unit> {
        val itemStack = ItemStackSerializer.decodeFromString(marketSlot.item)
            .onFailure { error { "#addItemToInventory could not deserialize item" } }
            .getOrElse { t -> return Result.failure(ItemDeliveryError.UnreadableItem(marketSlot.id, t)) }
        return withContext(dispatchers.Main) { give(itemStack, uuid) }
    }

    override suspend fun itemDesc(marketSlot: MarketSlot): String {
        return ItemStackSerializer.decodeFromString(marketSlot.item)
            .onFailure { error { "#itemDesc could not deserialize item" } }
            .getOrNull()
            ?.displayNameOrMaterialName()
            .orEmpty()
    }

    override fun playerName(uuid: UUID): String? {
        return Bukkit.getOfflinePlayer(uuid).name ?: Bukkit.getPlayer(uuid)?.name
    }

    override fun findPlayerUuid(playerName: String): UUID? {
        return Bukkit.getOfflinePlayerIfCached(playerName)
            ?.takeIf { player -> player.isOnline || player.hasPlayedBefore() }
            ?.uniqueId
    }

    override fun hasExpirePermission(uuid: UUID): Boolean {
        return Bukkit.getPlayer(uuid)?.asKPermissible()?.hasPermission(PluginPermission.Expire) ?: false
    }

    override fun isItemValid(marketSlot: MarketSlot): Boolean {
        val itemStack = ItemStackSerializer.decodeFromString(marketSlot.item).getOrNull()
        return itemStack != null && itemStack.type != Material.AIR
    }

    override suspend fun maxAllowedAuctionsForPlayer(uuid: UUID): Int? {
        return Bukkit.getPlayer(uuid)?.asKPermissible()?.maxPermissionSize(PluginPermission.SellMax)
    }
}
