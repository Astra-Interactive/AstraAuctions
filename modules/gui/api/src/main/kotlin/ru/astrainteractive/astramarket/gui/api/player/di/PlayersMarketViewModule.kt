package ru.astrainteractive.astramarket.gui.api.player.di

import ru.astrainteractive.astralibs.skin.api.SkinSource
import ru.astrainteractive.astramarket.core.di.CoreModule
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.gui.api.player.component.DefaultPlayersMarketComponent
import ru.astrainteractive.astramarket.gui.api.player.component.PlayersMarketComponent

interface PlayersMarketViewModule {
    fun buildPlayersMarketComponent(isExpired: Boolean): PlayersMarketComponent

    class Default(
        private val coreModule: CoreModule,
        private val marketRepository: MarketRepository,
        private val skinSource: SkinSource
    ) : PlayersMarketViewModule {
        override fun buildPlayersMarketComponent(isExpired: Boolean): PlayersMarketComponent {
            return DefaultPlayersMarketComponent(
                marketRepository = marketRepository,
                dispatchers = coreModule.dispatchers,
                skinSource = skinSource,
                isExpired = isExpired
            )
        }
    }
}
