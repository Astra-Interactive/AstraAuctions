package ru.astrainteractive.astramarket.gui.api.market.usecase

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import ru.astrainteractive.astralibs.economy.EconomyFacade
import ru.astrainteractive.astralibs.localization.component.LocalizableComponent
import ru.astrainteractive.astramarket.core.economy.api.CurrencyEconomyProviderResolver
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.core.settings.model.PluginTranslation
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.model.MarketStorageError
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.api.PlayerInteractionBridge
import ru.astrainteractive.astramarket.gui.api.market.model.ItemDeliveryError
import ru.astrainteractive.astramarket.gui.api.market.util.computeSellerIncome
import ru.astrainteractive.astramarket.gui.api.market.util.computeTax
import ru.astrainteractive.astramarket.gui.api.market.util.describeForRestore
import ru.astrainteractive.klibs.kstorage.api.CachedKrate
import ru.astrainteractive.klibs.kstorage.api.getValue
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import java.util.UUID

class BuyAuctionUseCase(
    private val auctionsBridge: AuctionsBridge,
    private val marketRepository: MarketRepository,
    private val playerInteractionBridge: PlayerInteractionBridge,
    pluginTranslationKrate: CachedKrate<PluginTranslation>,
    configKrate: CachedKrate<PluginConfig>,
    private val economyProviderFactory: CurrencyEconomyProviderResolver,
) : Logger by JUtiltLogger("AstraMarket-BuyAuctionUseCase") {
    private val config by configKrate
    private val translation by pluginTranslationKrate

    private fun fail(playerUUID: UUID, message: () -> LocalizableComponent): Boolean {
        playerInteractionBridge.playSound(playerUUID) { config.sounds.fail }
        playerInteractionBridge.sendTranslationMessage(playerUUID, message)
        return false
    }

    private suspend fun announceSale(auction: MarketSlot, buyerUUID: UUID, sellerIncome: Double) {
        val sellerUUID = UUID.fromString(auction.minecraftUuid)
        val buyerName = auctionsBridge.playerName(buyerUUID)
        val sellerName = auctionsBridge.playerName(sellerUUID)
        playerInteractionBridge.playSound(buyerUUID) { config.sounds.sold }
        val itemName = auctionsBridge.itemDesc(auction)
        playerInteractionBridge.sendTranslationMessage(buyerUUID) {
            translation.buy.bought(
                sellerName = sellerName ?: "-",
                itemName = itemName,
                price = auction.price
            )
        }
        playerInteractionBridge.sendTranslationMessage(sellerUUID) {
            translation.buy.sold(
                buyerName = buyerName ?: "-",
                itemName = itemName,
                price = auction.price
            )
        }
        if (config.auction.computeTax(auction.price) > 0) {
            playerInteractionBridge.sendTranslationMessage(sellerUUID) { translation.buy.soldIncome(sellerIncome) }
        }
    }

    private suspend fun refundFromSeller(
        economyProvider: EconomyFacade,
        auction: MarketSlot,
        buyerUUID: UUID,
        sellerIncome: Double
    ): Boolean {
        val price = auction.price.toDouble()
        if (!economyProvider.takeMoney(UUID.fromString(auction.minecraftUuid), sellerIncome)) {
            error {
                "Buyer was not refunded, seller income could not be taken back: ${auction.describeForRestore()}, " +
                    "buyer=$buyerUUID, price=$price, sellerIncome=$sellerIncome"
            }
            return false
        }
        economyProvider.addMoney(buyerUUID, price)
        return true
    }

    private suspend fun revertUndelivered(
        t: Throwable,
        economyProvider: EconomyFacade,
        auction: MarketSlot,
        buyerUUID: UUID,
        sellerIncome: Double
    ) {
        if (t is ItemDeliveryError.Interrupted) {
            error(t) {
                "Item may be partly given, nothing was reverted: ${auction.describeForRestore()}, buyer=$buyerUUID"
            }
            return
        }
        val isRefunded = refundFromSeller(
            economyProvider,
            auction,
            buyerUUID,
            sellerIncome
        )
        if (!isRefunded) return
        marketRepository.insertSlot(auction).onFailure { insertError ->
            error(insertError) { "Lot was not put back: ${auction.describeForRestore()}" }
        }
    }

    private suspend fun buy(auction: MarketSlot, playerUUID: UUID): Boolean {
        val economyProvider = economyProviderFactory.findDefault() ?: return false
        val ownerUUID = UUID.fromString(auction.minecraftUuid)
        val storedAuction = marketRepository.loadSlot(auction.id)
            .getOrElse { return fail(playerUUID) { translation.error.database } }
            ?: return fail(playerUUID) { translation.error.lotGone }
        if (storedAuction.isOwnedBy(playerUUID)) {
            playerInteractionBridge.sendTranslationMessage(playerUUID) { translation.buy.ownLot }
            return false
        }
        if (auctionsBridge.isInventoryFull(playerUUID)) {
            fail(playerUUID) { translation.error.inventoryFull }
            return false
        }
        val price = storedAuction.price.toDouble()
        val sellerIncome = config.auction.computeSellerIncome(storedAuction.price)
        if (!economyProvider.takeMoney(playerUUID, price)) {
            fail(playerUUID) { translation.buy.notEnoughMoney }
            return false
        }
        if (!economyProvider.addMoney(ownerUUID, sellerIncome)) {
            fail(playerUUID) { translation.buy.paymentFailed }
            economyProvider.addMoney(playerUUID, price)
            return false
        }
        marketRepository.deleteSlot(storedAuction).onFailure { t ->
            refundFromSeller(
                economyProvider,
                storedAuction,
                playerUUID,
                sellerIncome
            )
            fail(playerUUID) {
                when (t) {
                    is MarketStorageError.SlotNotFound -> translation.error.lotGone
                    else -> translation.error.database
                }
            }
            return false
        }
        auctionsBridge.addItemToInventory(storedAuction, playerUUID).onFailure { t ->
            revertUndelivered(
                t,
                economyProvider,
                storedAuction,
                playerUUID,
                sellerIncome
            )
            fail(playerUUID) { translation.error.unexpected }
            return false
        }
        announceSale(
            storedAuction,
            playerUUID,
            sellerIncome
        )
        return true
    }

    suspend operator fun invoke(auction: MarketSlot, playerUUID: UUID): Boolean {
        return withContext(NonCancellable) { buy(auction, playerUUID) }
    }
}
