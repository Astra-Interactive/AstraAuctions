package ru.astrainteractive.astramarket.gui.api.market.fake

import kotlinx.coroutines.CompletableDeferred
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot

class SuspendedDeleteMarketRepository(
    private val delegate: MarketRepository
) : MarketRepository by delegate {
    val deleteStarted = CompletableDeferred<Unit>()
    val deleteAllowed = CompletableDeferred<Unit>()

    override suspend fun deleteSlot(marketSlot: MarketSlot): Result<Unit> {
        deleteStarted.complete(Unit)
        deleteAllowed.await()
        return delegate.deleteSlot(marketSlot)
    }
}
