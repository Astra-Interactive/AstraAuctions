package ru.astrainteractive.astramarket.gui.api.player.component

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.astrainteractive.astralibs.coroutines.withTimings
import ru.astrainteractive.astralibs.skin.api.SkinSource
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.util.toPlayersAndSlots
import ru.astrainteractive.astramarket.gui.api.player.model.LoadedSkin
import ru.astrainteractive.astramarket.gui.api.player.model.PlayerAndSlotsWithSkin
import ru.astrainteractive.astramarket.gui.api.player.model.PlayerSort
import ru.astrainteractive.astramarket.gui.api.util.nextAfter
import ru.astrainteractive.klibs.mikro.core.coroutines.CoroutineFeature
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import ru.astrainteractive.klibs.mikro.core.util.sortedBy

internal class DefaultPlayersMarketComponent(
    private val marketRepository: MarketRepository,
    private val dispatchers: KotlinDispatchers,
    private val skinSource: SkinSource,
    isExpired: Boolean
) : PlayersMarketComponent,
    CoroutineFeature by CoroutineFeature.IO.withTimings() {
    private val internalModel = MutableStateFlow(
        PlayersMarketComponent.Model(
            isExpired = isExpired,
            playersAndSlots = emptyList(),
            sort = PlayerSort.Name(false)
        )
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    override val model: StateFlow<PlayersMarketComponent.Model> = internalModel
        .flatMapLatest { modelValue ->
            channelFlow {
                modelValue.playersAndSlots
                    .map { item ->
                        SkinOwner(
                            uuid = item.playerAndSlots.minecraftUUID,
                            name = item.playerAndSlots.minecraftUsername
                        )
                    }
                    .distinctBy(SkinOwner::uuid)
                    .forEach { owner ->
                        launch(dispatchers.IO) {
                            val skin = skinSource.loadSkin(owner).getOrNull() ?: return@launch
                            send(LoadedSkin(uuid = owner.uuid, skin = skin))
                        }
                    }
            }.runningFold(modelValue) { state, loaded ->
                state.copy(
                    playersAndSlots = state.playersAndSlots.map { item ->
                        if (item.playerAndSlots.minecraftUUID == loaded.uuid) item.copy(skin = loaded.skin) else item
                    }
                )
            }
        }
        .stateIn(
            scope = this,
            started = SharingStarted.Eagerly,
            initialValue = internalModel.value
        )

    private fun sort(items: List<PlayerAndSlotsWithSkin>, sort: PlayerSort): List<PlayerAndSlotsWithSkin> {
        return when (sort) {
            is PlayerSort.Auctions -> items.sortedBy(sort.isAsc) { item -> item.playerAndSlots.slots.size }
            is PlayerSort.Name -> items.sortedBy(sort.isAsc) { item -> item.playerAndSlots.minecraftUsername }
        }
    }

    private fun loadPlayersAndSlots() {
        launch(dispatchers.IO) {
            val playersAndSlots = marketRepository.loadSlots(isExpired = internalModel.value.isExpired)
                .map(List<MarketSlot>::toPlayersAndSlots)
                .getOrDefault(emptyList())
                .map { playerAndSlots -> PlayerAndSlotsWithSkin(playerAndSlots = playerAndSlots, skin = null) }
            internalModel.update { state -> state.copy(playersAndSlots = sort(playersAndSlots, state.sort)) }
        }
    }

    override fun toggleExpired() {
        internalModel.update { state ->
            state.copy(isExpired = !state.isExpired)
        }
        loadPlayersAndSlots()
    }

    override fun onSortButtonClicked(isRightClick: Boolean) {
        val sorts = listOf(
            PlayerSort.Name(false),
            PlayerSort.Name(true),
            PlayerSort.Auctions(false),
            PlayerSort.Auctions(true),
        )
        internalModel.update { state ->
            val newSortType = sorts.nextAfter(state.sort, backwards = isRightClick)
            state.copy(sort = newSortType, playersAndSlots = sort(state.playersAndSlots, newSortType))
        }
    }

    init {
        loadPlayersAndSlots()
    }
}
