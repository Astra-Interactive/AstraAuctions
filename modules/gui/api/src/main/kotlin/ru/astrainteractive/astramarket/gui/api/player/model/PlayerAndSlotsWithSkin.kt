package ru.astrainteractive.astramarket.gui.api.player.model

import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import ru.astrainteractive.astramarket.data.dao.market.model.PlayerAndSlots

data class PlayerAndSlotsWithSkin(
    val playerAndSlots: PlayerAndSlots,
    val skin: PlayerSkin?
)
