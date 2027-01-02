package ru.astrainteractive.astramarket.gui.api.player.component

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.astrainteractive.astralibs.coroutines.withTimings
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.data.dao.market.model.PlayerAndSlots
import ru.astrainteractive.astramarket.data.dao.market.util.toPlayersAndSlots
import ru.astrainteractive.astramarket.gui.api.player.model.PlayerSort
import ru.astrainteractive.astramarket.gui.api.util.nextAfter
import ru.astrainteractive.klibs.mikro.core.coroutines.CoroutineFeature
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import ru.astrainteractive.klibs.mikro.core.util.sortedBy

internal class DefaultPlayersMarketComponent(
    private val marketRepository: MarketRepository,
    private val dispatchers: KotlinDispatchers,
    isExpired: Boolean
) : PlayersMarketComponent,
    CoroutineFeature by CoroutineFeature.IO.withTimings() {
    override val model = MutableStateFlow(
        PlayersMarketComponent.Model(
            isExpired = isExpired,
            playersAndSlots = emptyList(),
            sort = PlayerSort.Name(false)
        )
    )

    private fun sort(items: List<PlayerAndSlots>, sort: PlayerSort): List<PlayerAndSlots> {
        return when (sort) {
            is PlayerSort.Auctions -> items.sortedBy(sort.isAsc) { playerAndSlots -> playerAndSlots.slots.size }
            is PlayerSort.Name -> items.sortedBy(sort.isAsc, PlayerAndSlots::minecraftUsername)
        }
    }

    private fun loadPlayersAndSlots() {
        launch(dispatchers.IO) {
            val playersAndSlots = marketRepository.loadSlots(isExpired = model.value.isExpired)
                .map(List<MarketSlot>::toPlayersAndSlots)
                .getOrDefault(emptyList())
            model.update { state -> state.copy(playersAndSlots = sort(playersAndSlots, state.sort)) }
        }
    }

    override fun toggleExpired() {
        model.update { state ->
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
        model.update { state ->
            val newSortType = sorts.nextAfter(state.sort, backwards = isRightClick)
            state.copy(sort = newSortType, playersAndSlots = sort(state.playersAndSlots, newSortType))
        }
    }

    init {
        loadPlayersAndSlots()
    }
}
