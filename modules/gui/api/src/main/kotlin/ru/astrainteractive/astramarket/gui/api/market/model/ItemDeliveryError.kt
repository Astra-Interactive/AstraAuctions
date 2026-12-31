package ru.astrainteractive.astramarket.gui.api.market.model

import java.util.UUID

sealed class ItemDeliveryError(message: String, cause: Throwable?) : Exception(message, cause) {
    class ReceiverOffline(uuid: UUID) : ItemDeliveryError("Player $uuid is offline or dead", null)

    class Interrupted(uuid: UUID, cause: Throwable) :
        ItemDeliveryError("Giving the item to player $uuid failed midway", cause)

    class UnreadableItem(slotId: Int, cause: Throwable) :
        ItemDeliveryError("Lot $slotId holds an unreadable item", cause)
}
