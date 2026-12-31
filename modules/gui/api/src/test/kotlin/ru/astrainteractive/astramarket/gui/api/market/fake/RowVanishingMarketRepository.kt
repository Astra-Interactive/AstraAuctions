package ru.astrainteractive.astramarket.gui.api.market.fake

import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot

class RowVanishingMarketRepository(
    private val delegate: MarketRepository
) : MarketRepository by delegate {
    override suspend fun deleteSlot(marketSlot: MarketSlot): Result<Unit> {
        delegate.deleteSlot(marketSlot)
        return delegate.deleteSlot(marketSlot)
    }
}
