package ru.astrainteractive.astramarket.gui.bukkit.slot

import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.menu.slot.setDisplayName
import ru.astrainteractive.astralibs.menu.slot.setIndex
import ru.astrainteractive.astralibs.menu.slot.setItemStack
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver

internal fun ButtonContext.border(
    index: Int,
    buttonItemResolver: ButtonItemResolver
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setItemStack(buttonItemResolver.resolve(config.buttons.border))
        .setDisplayName(" ")
        .build()
}
