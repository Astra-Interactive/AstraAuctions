package ru.astrainteractive.astramarket.gui.bukkit.router.di

import ru.astrainteractive.astralibs.skin.api.SkinRepository
import ru.astrainteractive.astralibs.skin.menu.DefaultMenuSkinBinderFactory
import ru.astrainteractive.astramarket.core.di.CoreModule
import ru.astrainteractive.astramarket.gui.api.market.di.MarketViewModule
import ru.astrainteractive.astramarket.gui.api.player.di.PlayersMarketViewModule
import ru.astrainteractive.astramarket.gui.api.router.api.GuiRouter
import ru.astrainteractive.astramarket.gui.api.router.di.RouterModule
import ru.astrainteractive.astramarket.gui.bukkit.item.di.BukkitItemModule
import ru.astrainteractive.astramarket.gui.bukkit.router.BukkitGuiRouter

class BukkitRouterModule(
    coreModule: CoreModule,
    marketViewModule: MarketViewModule,
    playersMarketViewModule: PlayersMarketViewModule,
    skinRepository: SkinRepository
) : RouterModule {
    private val itemModule = BukkitItemModule()

    override val router: GuiRouter = BukkitGuiRouter(
        coreModule = coreModule,
        marketViewModule = marketViewModule,
        buttonItemResolver = itemModule.buttonItemResolver,
        playersMarketViewModule = playersMarketViewModule,
        menuSkinBinderFactory = DefaultMenuSkinBinderFactory(skinRepository = skinRepository)
    )
}
