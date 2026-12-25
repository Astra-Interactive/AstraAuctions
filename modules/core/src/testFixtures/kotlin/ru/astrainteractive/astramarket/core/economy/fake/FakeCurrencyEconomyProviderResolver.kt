package ru.astrainteractive.astramarket.core.economy.fake

import ru.astrainteractive.astralibs.economy.EconomyFacade
import ru.astrainteractive.astramarket.core.economy.api.CurrencyEconomyProviderResolver
import ru.astrainteractive.astramarket.core.economy.model.CurrencyId

class FakeCurrencyEconomyProviderResolver(
    private val defaultEconomy: EconomyFacade?
) : CurrencyEconomyProviderResolver {
    override fun findByCurrencyId(currencyId: CurrencyId): EconomyFacade? = defaultEconomy

    override fun findDefault(): EconomyFacade? = defaultEconomy
}
