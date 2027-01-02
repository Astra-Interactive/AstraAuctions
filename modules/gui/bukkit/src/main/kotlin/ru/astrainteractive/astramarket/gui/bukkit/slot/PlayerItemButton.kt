package ru.astrainteractive.astramarket.gui.bukkit.slot

import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.meta.SkullMeta
import ru.astrainteractive.astralibs.localization.duration.toLocalizableComponent
import ru.astrainteractive.astralibs.menu.clicker.Click
import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.menu.slot.addLore
import ru.astrainteractive.astralibs.menu.slot.editMeta
import ru.astrainteractive.astralibs.menu.slot.setIndex
import ru.astrainteractive.astralibs.menu.slot.setMaterial
import ru.astrainteractive.astralibs.menu.slot.setOnClickListener
import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import ru.astrainteractive.astralibs.skin.util.applySkin
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.model.PlayerAndSlots
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext

internal fun ButtonContext.playerItem(
    index: Int,
    click: Click,
    isExpired: Boolean,
    playerAndSlots: PlayerAndSlots,
    skin: PlayerSkin?
): InventorySlot {
    return InventorySlot.Builder()
        .setIndex(index)
        .setMaterial(Material.PLAYER_HEAD)
        .editMeta {
            if (skin == null) return@editMeta
            this as SkullMeta
            applySkin(playerAndSlots.minecraftUUID, skin)
        }
        .editMeta {
            val ownerName = playerAndSlots.minecraftUsername
                .takeIf(String::isNotEmpty)
                ?: playerAndSlots.minecraftUUID
                    .let(Bukkit::getOfflinePlayer)
                    .name
                ?: "§kUNKNOWN"
            displayName(Component.text(ownerName))
        }
        .addLore {
            val auctionsAmount = playerAndSlots.slots.count { slot -> slot.expired == isExpired }
            pluginTranslation.menu.player.lots(auctionsAmount).toComponent(locale)
        }
        .addLore {
            val latestTime = playerAndSlots.slots.maxOf(MarketSlot::time)
            val time = clock.now().minus(latestTime).toLocalizableComponent(pluginTranslation.menu.timeAgo)
            pluginTranslation.menu.player.latestLot(time).toComponent(locale)
        }
        .setOnClickListener(click)
        .build()
}
