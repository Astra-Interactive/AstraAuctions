@file:Suppress("RootModuleConstruction")

package ru.astrainteractive.astramarket.di

import kotlinx.coroutines.launch
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.HandlerList
import ru.astrainteractive.astralibs.command.api.brigadier.command.MultiplatformCommand
import ru.astrainteractive.astralibs.command.api.brigadier.command.PaperMultiplatformCommands
import ru.astrainteractive.astralibs.command.api.registrar.PaperCommandRegistrarContext
import ru.astrainteractive.astralibs.lifecycle.Lifecycle
import ru.astrainteractive.astralibs.lifecycle.LifecyclePlugin
import ru.astrainteractive.astralibs.skin.api.SkinRepository
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import ru.astrainteractive.astralibs.skin.repository.BukkitSkinRepositoryFactory
import ru.astrainteractive.astramarket.command.di.CommandModule
import ru.astrainteractive.astramarket.core.di.BukkitCoreModule
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.util.toPlayersAndSlots
import ru.astrainteractive.astramarket.data.exposed.di.ExposedModule
import ru.astrainteractive.astramarket.gui.api.market.di.MarketViewModule
import ru.astrainteractive.astramarket.gui.api.player.di.PlayersMarketViewModule
import ru.astrainteractive.astramarket.gui.bukkit.market.di.BukkitMarketDataModule
import ru.astrainteractive.astramarket.gui.bukkit.market.di.BukkitMarketDomainModule
import ru.astrainteractive.astramarket.gui.bukkit.router.di.BukkitRouterModule
import ru.astrainteractive.astramarket.service.di.WorkerModule
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger

internal class RootModule(
    plugin: LifecyclePlugin
) : Logger by JUtiltLogger("AstraMarket-RootModule") {
    val coreModule: BukkitCoreModule = BukkitCoreModule.Default(
        lifecyclePlugin = plugin,
        multiplatformCommand = MultiplatformCommand(PaperMultiplatformCommands())
    )

    private val bukkitMarketDataModule = BukkitMarketDataModule(
        objectEncoder = coreModule.objectEncoder,
        dispatchers = coreModule.dispatchers
    )

    val exposedModule: ExposedModule = ExposedModule(
        dispatchers = coreModule.dispatchers,
        yamlStringFormat = coreModule.yamlStringFormat,
        dataFolder = coreModule.lifecyclePlugin.dataFolder,
        ioScope = coreModule.ioScope,
        legacyItemConverter = bukkitMarketDataModule.legacyItemConverter
    )

    val marketViewModule: MarketViewModule = MarketViewModule.Default(
        coreModule = coreModule,
        marketRepository = exposedModule.marketRepository,
        marketDataModule = bukkitMarketDataModule,
        platformMarketDomainModule = BukkitMarketDomainModule()
    )

    val playersMarketViewModule: PlayersMarketViewModule = PlayersMarketViewModule.Default(
        coreModule = coreModule,
        marketRepository = exposedModule.marketRepository
    )

    private val skinFactory = BukkitSkinRepositoryFactory(plugin = plugin, ioDispatcher = coreModule.dispatchers.IO)

    val skinRepository: SkinRepository = skinFactory.create()

    val bukkitRouterModule: BukkitRouterModule = BukkitRouterModule(
        coreModule = coreModule,
        marketViewModule = marketViewModule,
        playersMarketViewModule = playersMarketViewModule,
        skinRepository = skinRepository
    )

    val commandModule: CommandModule = CommandModule.Default(
        coreModule = coreModule,
        bukkitRouterModule = bukkitRouterModule,
        marketViewModule = marketViewModule,
        marketRepository = exposedModule.marketRepository,
        commandRegistrarContext = PaperCommandRegistrarContext(mainScope = coreModule.unconfinedScope, plugin = plugin),
    )

    val workerModule: WorkerModule = WorkerModule.Default(
        marketRepository = exposedModule.marketRepository,
        coreModule = coreModule
    )

    private val lifecycles: List<Lifecycle>
        get() = listOf(
            coreModule.lifecycle,
            exposedModule.lifecycle,
            skinRepository.lifecycle,
            commandModule.lifecycle,
            workerModule.lifecycle
        )

    val lifecycle: Lifecycle = Lifecycle.Lambda(
        onEnable = {
            lifecycles.forEach(Lifecycle::onEnable)
            coreModule.ioScope.launch {
                val owners = exposedModule.marketRepository
                    .loadSlots(isExpired = false)
                    .map(List<MarketSlot>::toPlayersAndSlots)
                    .getOrDefault(emptyList())
                    .map { playerAndSlots ->
                        SkinOwner(uuid = playerAndSlots.minecraftUUID, name = playerAndSlots.minecraftUsername)
                    }
                    .filter { owner -> owner.name.isNotBlank() }
                if (owners.isNotEmpty()) {
                    skinRepository.warmUp(owners)
                }
            }
        },
        onReload = {
            Bukkit.getOnlinePlayers().forEach(Player::closeInventory)
            lifecycles.forEach(Lifecycle::onReload)
        },
        onDisable = {
            Bukkit.getOnlinePlayers().forEach(Player::closeInventory)
            HandlerList.unregisterAll(coreModule.lifecyclePlugin)
            lifecycles.forEach(Lifecycle::onDisable)
        }

    )
}
