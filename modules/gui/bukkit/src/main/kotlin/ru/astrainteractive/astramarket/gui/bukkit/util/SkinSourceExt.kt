package ru.astrainteractive.astramarket.gui.bukkit.util

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import ru.astrainteractive.astralibs.skin.api.SkinSource
import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import ru.astrainteractive.astralibs.skin.util.associateBySkin

internal fun SkinSource.skinsFlow(owners: List<SkinOwner>): Flow<Map<SkinOwner, PlayerSkin>> {
    val ownerSkins = owners.map { owner ->
        flow {
            emit(emptyMap())
            emit(associateBySkin(listOf(owner)))
        }
    }
    return combine(ownerSkins) { skins ->
        buildMap { skins.forEach(::putAll) }
    }
}
