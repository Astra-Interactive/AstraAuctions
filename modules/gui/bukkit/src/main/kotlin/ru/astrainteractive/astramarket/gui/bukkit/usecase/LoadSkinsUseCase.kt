package ru.astrainteractive.astramarket.gui.bukkit.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold
import ru.astrainteractive.astralibs.skin.api.SkinSource
import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import java.util.UUID

internal class LoadSkinsUseCase(
    private val skinSource: SkinSource
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(owners: Flow<List<SkinOwner>>): Flow<Map<UUID, PlayerSkin>> {
        return owners
            .distinctUntilChanged()
            .flatMapLatest { page ->
                page
                    .map { owner ->
                        flow {
                            val skin = skinSource.loadSkin(owner).getOrNull() ?: return@flow
                            emit(mapOf(owner.uuid to skin))
                        }
                    }
                    .merge()
            }
            .runningFold(emptyMap<UUID, PlayerSkin>()) { skins, loaded -> skins + loaded }
    }
}
