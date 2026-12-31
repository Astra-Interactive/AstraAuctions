package ru.astrainteractive.astramarket.command.auction.command

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import ru.astrainteractive.astramarket.core.item.ItemStackSerializer
import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot
import ru.astrainteractive.astramarket.gui.api.market.usecase.CreateAuctionUseCase
import ru.astrainteractive.astramarket.gui.api.market.usecase.FindSellerUseCase
import ru.astrainteractive.astramarket.gui.api.router.api.GuiRouter
import ru.astrainteractive.klibs.mikro.core.coroutines.launch
import ru.astrainteractive.klibs.mikro.core.coroutines.propagateCancellationException
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import ru.astrainteractive.klibs.mikro.core.logging.JUtiltLogger
import ru.astrainteractive.klibs.mikro.core.logging.Logger
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Clock

internal class AuctionCommandExecutor(
    private val router: GuiRouter,
    private val dispatchers: KotlinDispatchers,
    private val ioScope: CoroutineScope,
    private val createAuctionUseCase: CreateAuctionUseCase,
    private val findSellerUseCase: FindSellerUseCase,
    private val clock: Clock
) : Logger by JUtiltLogger("AstraMarket-AuctionCommandExecutor") {
    private val mutex = Mutex()
    private val limitedIoDispatcher = dispatchers.IO.limitedParallelism(1)

    fun execute(input: AuctionCommand) {
        when (input) {
            is AuctionCommand.OpenSlots -> {
                val route = GuiRouter.Route.Slots(
                    inventoryOwner = input.player,
                    isExpired = input.isExpired,
                    targetPlayerUUID = input.targetPlayerUUID
                )
                router.navigate(route)
            }

            is AuctionCommand.OpenPlayers -> {
                val route = GuiRouter.Route.Players(inventoryOwner = input.player, isExpired = input.isExpired)
                router.navigate(route)
            }

            is AuctionCommand.OpenSellerSlots -> ioScope.launch {
                val sellerUUID = findSellerUseCase.invoke(input.sellerName, input.player.uuid) ?: return@launch
                val route = GuiRouter.Route.Slots(
                    inventoryOwner = input.player,
                    isExpired = false,
                    targetPlayerUUID = sellerUUID
                )
                router.navigate(route)
            }

            is AuctionCommand.Sell -> ioScope.launch(
                mutex,
                limitedIoDispatcher
            ) {
                val itemInstance = input.itemInstance
                val calculatedAmount = max(min(itemInstance.amount, input.amount), 1)
                val clonedItem = itemInstance.clone().apply { amount = calculatedAmount }
                val encodedItem = runCatching { ItemStackSerializer.encodeToString(clonedItem) }
                    .propagateCancellationException()
                    .onFailure { error { "#execute could not serialize item" } }
                    .getOrNull()
                    ?: return@launch

                info {
                    buildString {
                        append("User ${input.player.name} trying to sell ${input.amount}")
                        append("Calculated amount $calculatedAmount of $itemInstance")
                    }
                }

                if (itemInstance.amount <= 0) return@launch
                withContext(dispatchers.Main) { itemInstance.amount -= calculatedAmount }
                val marketSlot = MarketSlot(
                    id = -1,
                    minecraftUuid = input.player.uuid.toString(),
                    time = clock.now(),
                    item = encodedItem,
                    price = input.price,
                    expired = false,
                    minecraftUsername = input.player.name
                )
                val useCaseResult = createAuctionUseCase.invoke(marketSlot = marketSlot, playerUUID = input.player.uuid)
                withContext(dispatchers.Main) {
                    if (useCaseResult) return@withContext
                    itemInstance.amount += calculatedAmount
                }
            }
        }
    }
}
