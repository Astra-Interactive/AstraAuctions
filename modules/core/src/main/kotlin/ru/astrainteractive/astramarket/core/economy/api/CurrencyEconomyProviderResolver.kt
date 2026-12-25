package ru.astrainteractive.astramarket.core.economy.api

import ru.astrainteractive.astralibs.economy.EconomyFacade
import ru.astrainteractive.astramarket.core.economy.model.CurrencyId

interface CurrencyEconomyProviderResolver {
    fun findByCurrencyId(currencyId: CurrencyId): EconomyFacade?
    fun findDefault(): EconomyFacade?
}
