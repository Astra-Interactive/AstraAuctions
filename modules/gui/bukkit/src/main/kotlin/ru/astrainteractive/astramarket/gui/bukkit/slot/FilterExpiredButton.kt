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

internal fun ButtonContext.filterExpired(
    index: Int,
    buttonItemResolver: ButtonItemResolver,
    click: Click,
    isExpired: Boolean
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setItemStack(buttonItemResolver.resolve(config.buttons.filterExpired))
        .setDisplayName(pluginTranslation.menu.filter.title.toComponent(locale))
        .addLore {
            optionColor(isSelected = isExpired)
                .concat(pluginTranslation.menu.filter.expired)
                .toComponent(locale)
        }
        .addLore {
            optionColor(isSelected = !isExpired)
                .concat(pluginTranslation.menu.filter.active)
                .toComponent(locale)
        }
        .setOnClickListener(click)
        .build()
}
