package ru.astrainteractive.astramarket.gui.api.market.fake

import ru.astrainteractive.astralibs.economy.CurrencyId
import ru.astrainteractive.astralibs.economy.EconomyFacade
import ru.astrainteractive.astralibs.economy.EconomyFacadeResolver

internal class FakeEconomyFacadeResolver(
    private val defaultEconomy: EconomyFacade?
) : EconomyFacadeResolver {
    override fun findByCurrencyId(currencyId: CurrencyId): EconomyFacade? = defaultEconomy

    override fun findDefault(): EconomyFacade? = defaultEconomy
}
