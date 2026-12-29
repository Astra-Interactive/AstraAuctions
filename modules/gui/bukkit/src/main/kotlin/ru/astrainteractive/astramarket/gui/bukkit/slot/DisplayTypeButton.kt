package ru.astrainteractive.astramarket.gui.bukkit.slot

import ru.astrainteractive.astralibs.menu.clicker.Click
import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.menu.slot.addLore
import ru.astrainteractive.astralibs.menu.slot.setDisplayName
import ru.astrainteractive.astralibs.menu.slot.setIndex
import ru.astrainteractive.astralibs.menu.slot.setItemStack
import ru.astrainteractive.astralibs.menu.slot.setOnClickListener
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver

internal fun ButtonContext.slotsType(
    index: Int,
    buttonItemResolver: ButtonItemResolver,
    click: Click,
    isGroupedByPlayers: Boolean
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setItemStack(buttonItemResolver.resolve(config.buttons.slotsType))
        .setDisplayName(pluginTranslation.menu.display.title.toComponent(locale))
        .addLore {
            optionColor(isSelected = isGroupedByPlayers)
                .concat(pluginTranslation.menu.display.byPlayer)
                .toComponent(locale)
        }
        .addLore {
            optionColor(isSelected = !isGroupedByPlayers)
                .concat(pluginTranslation.menu.display.byItem)
                .toComponent(locale)
        }
        .setOnClickListener(click)
        .build()
}
