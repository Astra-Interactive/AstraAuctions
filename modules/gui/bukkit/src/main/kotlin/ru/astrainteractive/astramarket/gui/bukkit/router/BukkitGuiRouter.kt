@file:Suppress("FieldDependencyConstruction")

package ru.astrainteractive.astramarket.gui.bukkit.router

import kotlinx.coroutines.launch
import ru.astrainteractive.astralibs.server.player.BukkitOnlineKPlayer
import ru.astrainteractive.astralibs.skin.api.SkinRepository
import ru.astrainteractive.astralibs.skin.menu.DefaultMenuSkinBinder
import ru.astrainteractive.astramarket.core.di.CoreModule
import ru.astrainteractive.astramarket.gui.api.market.di.MarketViewModule
import ru.astrainteractive.astramarket.gui.api.player.di.PlayersMarketViewModule
import ru.astrainteractive.astramarket.gui.api.router.api.GuiRouter
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.market.gui.SlotsGui
import ru.astrainteractive.astramarket.gui.bukkit.player.gui.PlayersGui
import ru.astrainteractive.klibs.mikro.core.util.tryCast

internal class BukkitGuiRouter(
    private val coreModule: CoreModule,
    private val marketViewModule: MarketViewModule,
    private val buttonItemResolver: ButtonItemResolver,
    private val playersMarketViewModule: PlayersMarketViewModule,
    private val skinRepository: SkinRepository
) : GuiRouter {

    override fun navigate(route: GuiRouter.Route) {
        coreModule.ioScope.launch(coreModule.dispatchers.Main) {
            val buttonContext = ButtonContext.Default(coreModule = coreModule, locale = route.inventoryOwner.locale)
            val menu = when (route) {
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
                        ),
                        skinBinder = DefaultMenuSkinBinder(skinRepository = skinRepository)
                    )
                }
            }
            route.inventoryOwner.tryCast<BukkitOnlineKPlayer>()
                ?.instance
                ?.openInventory(menu.inventory)
        }
    }
}
