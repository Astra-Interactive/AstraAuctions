package ru.astrainteractive.astramarket.gui.bukkit.item.api

import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig

internal interface ButtonItemResolver {
    fun resolve(button: PluginConfig.Button): ItemStack
}
