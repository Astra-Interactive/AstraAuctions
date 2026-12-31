package ru.astrainteractive.astramarket.gui.bukkit.market.di

import ru.astrainteractive.astramarket.gui.api.market.api.AuctionsSorter
import ru.astrainteractive.astramarket.gui.api.market.di.PlatformMarketDomainModule
import ru.astrainteractive.astramarket.gui.bukkit.market.bukkit.BukkitAuctionsSorter

class BukkitMarketDomainModule : PlatformMarketDomainModule {
    override val auctionsSorter: AuctionsSorter by lazy {
        BukkitAuctionsSorter()
    }
}
