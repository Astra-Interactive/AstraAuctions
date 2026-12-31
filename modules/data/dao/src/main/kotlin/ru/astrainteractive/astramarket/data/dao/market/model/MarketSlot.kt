@file:Suppress("BareIdentifier", "DataClassContainsFunctions")

package ru.astrainteractive.astramarket.data.dao.market.model

import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Instant

data class MarketSlot(
    val id: Int,
    val minecraftUuid: String,
    val minecraftUsername: String,
    val time: Instant,
    val item: String,
    val price: Float,
    val expired: Boolean,
) {
    fun isOwnedBy(uuid: UUID): Boolean = minecraftUuid == uuid.toString()

    fun isLifetimeOver(now: Instant, maxLifetime: Duration): Boolean = now - time > maxLifetime
}
