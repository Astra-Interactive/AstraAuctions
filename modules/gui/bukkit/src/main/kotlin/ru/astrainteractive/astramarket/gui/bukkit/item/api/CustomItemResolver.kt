package ru.astrainteractive.astramarket.gui.bukkit.item.api

import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astramarket.core.settings.model.ItemsAdderId

internal interface CustomItemResolver {
    fun findItemStack(id: ItemsAdderId): ItemStack?

    fun interface Factory {
        fun build(): CustomItemResolver
    }
}
