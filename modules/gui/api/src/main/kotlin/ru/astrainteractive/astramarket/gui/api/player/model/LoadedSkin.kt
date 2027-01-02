package ru.astrainteractive.astramarket.gui.api.player.model

import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import java.util.UUID

internal data class LoadedSkin(
    val uuid: UUID,
    val skin: PlayerSkin
)
