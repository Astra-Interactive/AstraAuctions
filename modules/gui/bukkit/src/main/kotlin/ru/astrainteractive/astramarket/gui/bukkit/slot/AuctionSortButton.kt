package ru.astrainteractive.astramarket.gui.bukkit.slot

import ru.astrainteractive.astralibs.menu.clicker.Click
import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.menu.slot.addLore
import ru.astrainteractive.astralibs.menu.slot.setDisplayName
import ru.astrainteractive.astralibs.menu.slot.setIndex
import ru.astrainteractive.astralibs.menu.slot.setItemStack
import ru.astrainteractive.astralibs.menu.slot.setOnClickListener
import ru.astrainteractive.astramarket.gui.api.market.model.AuctionSort
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.market.util.selectAuctionSortTranslation

internal fun ButtonContext.auctionSort(
    index: Int,
    buttonItemResolver: ButtonItemResolver,
    sortType: AuctionSort,
    click: Click
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setItemStack(buttonItemResolver.resolve(config.buttons.sort))
        .setDisplayName(pluginTranslation.menu.sort.title.toComponent(locale))
        .apply {
            listOf(
                AuctionSort.Date(false),
                AuctionSort.Material(false),
                AuctionSort.Name(false),
                AuctionSort.Price(false),
                AuctionSort.Player(false),
            ).forEach { entry ->
                addLore {
                    val isSelected = sortType::class == entry::class
                    sortOption(
                        label = selectAuctionSortTranslation(entry, pluginTranslation),
                        isSelected = isSelected,
                        isAsc = sortType.isAsc
                    ).toComponent(locale)
                }
            }
        }
        .setOnClickListener(click)
        .build()
}
