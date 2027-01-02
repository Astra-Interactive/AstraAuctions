package ru.astrainteractive.astramarket.gui.api.market.fake

import ru.astrainteractive.astralibs.economy.EconomyFacade
import java.util.UUID

internal class FailingDepositEconomyFacade(
    private val delegate: EconomyFacade,
    private val failingRecipient: UUID
) : EconomyFacade by delegate {
    override suspend fun addMoney(uuid: UUID, amount: Double): Boolean {
        if (uuid == failingRecipient) return false
        return delegate.addMoney(uuid, amount)
    }
}
