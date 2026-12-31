package ru.astrainteractive.astramarket.gui.api.market.fake

import kotlinx.coroutines.yield
import ru.astrainteractive.astralibs.economy.EconomyFacade
import java.util.UUID

class YieldingEconomyFacade(
    private val delegate: EconomyFacade
) : EconomyFacade by delegate {
    override suspend fun takeMoney(uuid: UUID, amount: Double): Boolean {
        yield()
        return delegate.takeMoney(uuid, amount)
    }
}
