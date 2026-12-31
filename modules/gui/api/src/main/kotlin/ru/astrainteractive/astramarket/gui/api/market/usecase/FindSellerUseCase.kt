package ru.astrainteractive.astramarket.gui.api.market.usecase

import ru.astrainteractive.astramarket.core.settings.model.PluginTranslation
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.api.PlayerInteractionBridge
import ru.astrainteractive.klibs.kstorage.api.CachedKrate
import ru.astrainteractive.klibs.kstorage.api.getValue
import java.util.UUID

class FindSellerUseCase(
    private val auctionsBridge: AuctionsBridge,
    private val marketRepository: MarketRepository,
    private val playerInteractionBridge: PlayerInteractionBridge,
    pluginTranslationKrate: CachedKrate<PluginTranslation>,
) {
    private val translation by pluginTranslationKrate

    suspend operator fun invoke(sellerName: String, playerUUID: UUID): UUID? {
        auctionsBridge.findPlayerUuid(sellerName)?.let { sellerUUID -> return sellerUUID }
        val slots = listOf(false, true).flatMap { isExpired ->
            marketRepository.loadSlots(isExpired = isExpired).getOrNull() ?: run {
                playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.database }
                return null
            }
        }
        val slot = slots.firstOrNull { slot -> slot.minecraftUsername.equals(sellerName, ignoreCase = true) }
        if (slot == null) {
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.error.playerNotFound }
            return null
        }
        return UUID.fromString(slot.minecraftUuid)
    }
}
