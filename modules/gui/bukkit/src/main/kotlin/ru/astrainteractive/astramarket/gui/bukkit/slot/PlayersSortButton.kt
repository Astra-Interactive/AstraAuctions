package ru.astrainteractive.astramarket.gui.bukkit.slot

import ru.astrainteractive.astralibs.menu.clicker.Click
import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.menu.slot.addLore
import ru.astrainteractive.astralibs.menu.slot.setDisplayName
import ru.astrainteractive.astralibs.menu.slot.setIndex
import ru.astrainteractive.astralibs.menu.slot.setItemStack
import ru.astrainteractive.astralibs.menu.slot.setOnClickListener
import ru.astrainteractive.astramarket.gui.api.player.model.PlayerSort
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.player.util.selectPlayerSortTranslation

internal fun ButtonContext.playersSort(
    index: Int,
    buttonItemResolver: ButtonItemResolver,
    sortType: PlayerSort,
    click: Click
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setItemStack(buttonItemResolver.resolve(config.buttons.sort))
        .setDisplayName(pluginTranslation.menu.sort.title.toComponent(locale))
        .apply {
            listOf(PlayerSort.Name(false), PlayerSort.Auctions(false)).forEach { entry ->
                addLore {
                    val isSelected = sortType::class == entry::class
                    sortOption(
                        label = selectPlayerSortTranslation(entry, pluginTranslation),
                        isSelected = isSelected,
                        isAsc = sortType.isAsc
                    ).toComponent(locale)
                }
            }
        }
        .setOnClickListener(click)
        .build()
}
