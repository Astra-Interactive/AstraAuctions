package ru.astrainteractive.astramarket.gui.bukkit.item

import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.item.api.CustomItemPluginAvailability
import ru.astrainteractive.astramarket.gui.bukkit.item.api.CustomItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.util.toItemStack
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger

internal class BukkitButtonItemResolver(
    private val availability: CustomItemPluginAvailability,
    private val itemsAdderFactory: CustomItemResolver.Factory
) : ButtonItemResolver,
    Logger by JUtiltLogger("AstraMarket-ButtonItemResolver").withoutParentHandlers() {
    private val itemsAdderResolver: CustomItemResolver by lazy(itemsAdderFactory::build)

    override fun resolve(button: PluginConfig.Button): ItemStack {
        return when (button) {
            is PluginConfig.Button.Vanilla -> button.toItemStack()
            is PluginConfig.Button.ItemsAdder -> {
                val customItem = if (availability.isAvailable()) {
                    itemsAdderResolver.findItemStack(button.namespaceId)
                } else {
                    null
                }
                customItem ?: run {
                    warn { "ItemsAdder item '${button.namespaceId.value}' is unavailable, falling back to PAPER" }
                    ItemStack(Material.PAPER)
                }
            }
        }
    }
}
