package ru.astrainteractive.astramarket.command.di

import ru.astrainteractive.astralibs.command.api.brigadier.command.MultiplatformCommand
import ru.astrainteractive.astralibs.command.api.exception.CommandExceptionHandler
import ru.astrainteractive.astralibs.command.api.exception.DefaultCommandExceptionHandler
import ru.astrainteractive.astralibs.command.api.registrar.CommandRegistrarContext
import ru.astrainteractive.astralibs.command.api.registrar.registerWhenReady
import ru.astrainteractive.astralibs.command.api.reload.reloadCommand
import ru.astrainteractive.astralibs.lifecycle.Lifecycle
import ru.astrainteractive.astramarket.command.auction.command.AuctionCommandExecutor
import ru.astrainteractive.astramarket.command.auction.command.AuctionLiteralArgumentBuilder
import ru.astrainteractive.astramarket.core.di.CoreModule
import ru.astrainteractive.astramarket.core.settings.model.PluginPermission
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.gui.api.market.di.MarketViewModule
import ru.astrainteractive.astramarket.gui.api.router.di.RouterModule
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger

interface CommandModule {
    val lifecycle: Lifecycle

    class Default(
        private val coreModule: CoreModule,
        bukkitRouterModule: RouterModule,
        marketViewModule: MarketViewModule,
        marketRepository: MarketRepository,
        private val commandRegistrarContext: CommandRegistrarContext,
    ) : CommandModule {
        private val commandExceptionHandler: CommandExceptionHandler = DefaultCommandExceptionHandler(
            multiplatformCommand = coreModule.multiplatformCommand,
            messagesProvider = { coreModule.pluginTranslationKrate.cachedValue.error },
            logger = JUtiltLogger("AstraMarket-CommandExceptionHandler")
        )
        private val multiplatformCommand: MultiplatformCommand = coreModule.multiplatformCommand
            .withFailureHandler(commandExceptionHandler::onFailure)
        private val auctionLiteralArgumentBuilder = AuctionLiteralArgumentBuilder(
            executor = AuctionCommandExecutor(
                router = bukkitRouterModule.router,
                dispatchers = coreModule.dispatchers,
                createAuctionUseCase = marketViewModule.marketViewDomainModule.createAuctionUseCase,
                findSellerUseCase = marketViewModule.marketViewDomainModule.findSellerUseCase,
                ioScope = coreModule.ioScope,
                clock = coreModule.clock
            ),
            multiplatformCommand = multiplatformCommand,
            marketRepository = marketRepository,
            ioScope = coreModule.ioScope
        )

        private val nodes = buildList {
            addAll(auctionLiteralArgumentBuilder.build())
            add(
                multiplatformCommand.reloadCommand(
                    alias = "amarketreload",
                    permission = PluginPermission.Reload,
                    lifecycle = coreModule.lifecyclePlugin,
                    messagesProvider = { coreModule.pluginTranslationKrate.cachedValue.reload }
                )
            )
        }

        override val lifecycle: Lifecycle by lazy {
            Lifecycle.Lambda(
                onEnable = {
                    commandRegistrarContext.registerWhenReady(nodes, coreModule.unconfinedScope)
                }
            )
        }
    }
}
