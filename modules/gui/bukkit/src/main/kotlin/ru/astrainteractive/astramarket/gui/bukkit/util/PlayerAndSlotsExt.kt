package ru.astrainteractive.astramarket.gui.bukkit.util

import org.bukkit.Bukkit
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import ru.astrainteractive.astramarket.data.dao.market.model.PlayerAndSlots

internal fun PlayerAndSlots.toSkinOwner(): SkinOwner {
    return SkinOwner(
        uuid = minecraftUUID,
        name = minecraftUsername.ifEmpty { Bukkit.getOfflinePlayer(minecraftUUID).name.orEmpty() }
    )
}
