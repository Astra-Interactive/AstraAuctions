package ru.astrainteractive.astramarket.gui.bukkit.item

import dev.lone.itemsadder.api.CustomStack
import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astramarket.core.settings.model.ItemsAdderId
import ru.astrainteractive.astramarket.gui.bukkit.item.api.CustomItemResolver

internal class ItemsAdderCustomItemResolver : CustomItemResolver {
    override fun findItemStack(id: ItemsAdderId): ItemStack? {
        return CustomStack.getInstance(id.value)?.itemStack?.clone()
    }
}
