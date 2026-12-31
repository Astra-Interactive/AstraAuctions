package ru.astrainteractive.astramarket.gui.api.market.usecase

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.core.settings.model.PluginTranslation
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.model.MarketStorageError
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.api.PlayerInteractionBridge
import ru.astrainteractive.astramarket.gui.api.market.model.ItemDeliveryError
import ru.astrainteractive.astramarket.gui.api.market.util.describeForRestore
import ru.astrainteractive.klibs.kstorage.api.CachedKrate
import ru.astrainteractive.klibs.kstorage.api.getValue
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import java.util.UUID

class RemoveAuctionUseCase(
    private val auctionsBridge: AuctionsBridge,
    private val marketRepository: MarketRepository,
    private val playerInteractionBridge: PlayerInteractionBridge,
    pluginTranslationKrate: CachedKrate<PluginTranslation>,
    configKrate: CachedKrate<PluginConfig>,
) : Logger by JUtiltLogger("AstraMarket-RemoveAuctionUseCase") {
    private val translation by pluginTranslationKrate
    private val config by configKrate

    private suspend fun remove(auction: MarketSlot, playerUUID: UUID): Boolean {
        val storedAuction = marketRepository.loadSlot(auction.id).getOrElse {
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.database }
            return false
        }
        if (storedAuction == null) {
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.lotGone }
            return false
        }
        if (!storedAuction.isOwnedBy(playerUUID)) {
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.remove.notOwner }
            return false
        }
        if (auctionsBridge.isInventoryFull(playerUUID)) {
            playerInteractionBridge.playSound(playerUUID) { config.sounds.fail }
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.inventoryFull }
            return false
        }
        marketRepository.deleteSlot(storedAuction).onFailure { t ->
            playerInteractionBridge.sendTranslationMessage(playerUUID) {
                when (t) {
                    is MarketStorageError.SlotNotFound -> translation.error.lotGone
                    else -> translation.error.unexpected
                }
            }
            return false
        }
        auctionsBridge.addItemToInventory(storedAuction, playerUUID).onFailure { t ->
            if (t is ItemDeliveryError.Interrupted) {
                error(t) { "Item may be partly given, lot was not put back: ${storedAuction.describeForRestore()}" }
            } else {
                marketRepository.insertSlot(storedAuction).onFailure { insertError ->
                    error(insertError) { "Lot was not put back: ${storedAuction.describeForRestore()}" }
                }
            }
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.unexpected }
            return false
        }
        playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.remove.removed }
        return true
    }

    suspend operator fun invoke(auction: MarketSlot, playerUUID: UUID): Boolean {
        return withContext(NonCancellable) { remove(auction, playerUUID) }
    }
}
