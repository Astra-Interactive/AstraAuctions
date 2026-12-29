package ru.astrainteractive.astramarket.gui.bukkit.item.di

import org.bukkit.Bukkit
import ru.astrainteractive.astramarket.gui.bukkit.item.BukkitButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.item.ItemsAdderCustomItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.item.api.CustomItemPluginAvailability
import ru.astrainteractive.astramarket.gui.bukkit.item.api.CustomItemResolver

internal class BukkitItemModule {
    val buttonItemResolver: ButtonItemResolver = BukkitButtonItemResolver(
        availability = CustomItemPluginAvailability {
            Bukkit.getPluginManager().isPluginEnabled("ItemsAdder")
        },
        itemsAdderFactory = CustomItemResolver.Factory(::ItemsAdderCustomItemResolver)
    )
}
