package ru.astrainteractive.astramarket.gui.bukkit.market.di

import ru.astrainteractive.astralibs.encoding.encoder.ObjectEncoder
import ru.astrainteractive.astramarket.data.dao.market.api.LegacyItemConverter
import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsBridge
import ru.astrainteractive.astramarket.gui.api.market.api.PlayerInteractionBridge
import ru.astrainteractive.astramarket.gui.api.market.di.MarketDataModule
import ru.astrainteractive.astramarket.gui.bukkit.market.bukkit.BukkitAuctionsBridge
import ru.astrainteractive.astramarket.gui.bukkit.market.bukkit.BukkitLegacyItemConverter
import ru.astrainteractive.astramarket.gui.bukkit.market.bukkit.BukkitPlayerInteractionBridge
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers

class BukkitMarketDataModule(
    objectEncoder: ObjectEncoder,
    dispatchers: KotlinDispatchers
) : MarketDataModule {
    val legacyItemConverter: LegacyItemConverter = BukkitLegacyItemConverter(objectEncoder = objectEncoder)
    override val auctionBridge: AuctionsBridge by lazy {
        BukkitAuctionsBridge(dispatchers)
    }
    override val playerInteractionBridge: PlayerInteractionBridge by lazy {
        BukkitPlayerInteractionBridge()
    }
}
