@file:Suppress("FieldDependencyConstruction")

package ru.astrainteractive.astramarket.gui.bukkit.router

import ru.astrainteractive.astralibs.menu.core.openMenu
import ru.astrainteractive.astramarket.core.di.CoreModule
import ru.astrainteractive.astramarket.gui.api.market.di.MarketViewModule
import ru.astrainteractive.astramarket.gui.api.player.di.PlayersMarketViewModule
import ru.astrainteractive.astramarket.gui.api.router.api.GuiRouter
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.market.gui.SlotsGui
import ru.astrainteractive.astramarket.gui.bukkit.player.gui.PlayersGui
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger

internal class BukkitGuiRouter(
    private val coreModule: CoreModule,
    private val marketViewModule: MarketViewModule,
    private val buttonItemResolver: ButtonItemResolver,
    private val playersMarketViewModule: PlayersMarketViewModule
) : GuiRouter,
    Logger by JUtiltLogger("AstraMarket-BukkitGuiRouter") {

    override fun navigate(route: GuiRouter.Route) {
        route.inventoryOwner.openMenu(
            scope = coreModule.ioScope,
            mainDispatcher = coreModule.dispatchers.Main,
            logger = this
        ) {
            val buttonContext = ButtonContext.Default(coreModule = coreModule, locale = route.inventoryOwner.locale)
            when (route) {
                is GuiRouter.Route.Slots -> {
                    SlotsGui(
                        inventoryOwner = route.inventoryOwner,
                        dispatchers = coreModule.dispatchers,
                        router = this@BukkitGuiRouter,
                        buttonContext = buttonContext,
                        buttonItemResolver = buttonItemResolver,
                        auctionComponent = marketViewModule.buildAuctionComponent(
                            playerUUID = route.inventoryOwner.uuid,
                            isExpired = route.isExpired,
                            targetPlayerUUID = route.targetPlayerUUID
                        )
                    )
                }

                is GuiRouter.Route.Players -> {
                    PlayersGui(
                        inventoryOwner = route.inventoryOwner,
                        dispatchers = coreModule.dispatchers,
                        router = this@BukkitGuiRouter,
                        buttonContext = buttonContext,
                        buttonItemResolver = buttonItemResolver,
                        playersMarketComponent = playersMarketViewModule.buildPlayersMarketComponent(
                            isExpired = route.isExpired
                        )
                    )
                }
            }
        }
    }
}
