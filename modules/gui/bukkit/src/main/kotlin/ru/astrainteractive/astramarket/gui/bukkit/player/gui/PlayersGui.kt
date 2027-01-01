package ru.astrainteractive.astramarket.gui.bukkit.player.gui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import net.kyori.adventure.text.Component
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import ru.astrainteractive.astralibs.coroutines.withTimings
import ru.astrainteractive.astralibs.menu.core.setInventorySlot
import ru.astrainteractive.astralibs.menu.inventory.api.InventoryMenu
import ru.astrainteractive.astralibs.menu.inventory.model.InventorySize
import ru.astrainteractive.astralibs.menu.paginator.api.DefaultPaginator
import ru.astrainteractive.astralibs.menu.paginator.api.context
import ru.astrainteractive.astralibs.menu.paginator.api.openNextPage
import ru.astrainteractive.astralibs.menu.paginator.api.openPrevPage
import ru.astrainteractive.astralibs.menu.paginator.model.indexOfSlot
import ru.astrainteractive.astralibs.menu.paginator.model.isFirstPage
import ru.astrainteractive.astralibs.menu.paginator.model.isLastPage
import ru.astrainteractive.astralibs.menu.slot.InventorySlot
import ru.astrainteractive.astralibs.server.player.OnlineKPlayer
import ru.astrainteractive.astralibs.skin.api.SkinSource
import ru.astrainteractive.astralibs.skin.model.PlayerSkin
import ru.astrainteractive.astralibs.skin.model.SkinOwner
import ru.astrainteractive.astramarket.gui.api.player.component.PlayersMarketComponent
import ru.astrainteractive.astramarket.gui.api.router.api.GuiRouter
import ru.astrainteractive.astramarket.gui.bukkit.context.api.ButtonContext
import ru.astrainteractive.astramarket.gui.bukkit.item.api.ButtonItemResolver
import ru.astrainteractive.astramarket.gui.bukkit.model.AuctionSlotKey
import ru.astrainteractive.astramarket.gui.bukkit.slot.back
import ru.astrainteractive.astramarket.gui.bukkit.slot.filterExpired
import ru.astrainteractive.astramarket.gui.bukkit.slot.nextPage
import ru.astrainteractive.astramarket.gui.bukkit.slot.playerItem
import ru.astrainteractive.astramarket.gui.bukkit.slot.playersSort
import ru.astrainteractive.astramarket.gui.bukkit.slot.prevPage
import ru.astrainteractive.astramarket.gui.bukkit.slot.slotsType
import ru.astrainteractive.astramarket.gui.bukkit.util.auctionInventoryLayout
import ru.astrainteractive.astramarket.gui.bukkit.util.closeInventory
import ru.astrainteractive.astramarket.gui.bukkit.util.playSound
import ru.astrainteractive.astramarket.gui.bukkit.util.skinsFlow
import ru.astrainteractive.astramarket.gui.bukkit.util.toSkinOwner
import ru.astrainteractive.klibs.mikro.core.coroutines.CoroutineFeature
import ru.astrainteractive.klibs.mikro.core.dispatchers.KotlinDispatchers
import kotlin.time.Duration.Companion.milliseconds

internal class PlayersGui(
    private val inventoryOwner: OnlineKPlayer,
    private val buttonContext: ButtonContext,
    private val buttonItemResolver: ButtonItemResolver,
    private val dispatchers: KotlinDispatchers,
    private val playersMarketComponent: PlayersMarketComponent,
    private val router: GuiRouter,
    private val skinSource: SkinSource
) : InventoryMenu() {
    private val config get() = buttonContext.config
    private val translation get() = buttonContext.pluginTranslation

    override val inventorySize: InventorySize = InventorySize.XL

    override val childComponents = listOf(playersMarketComponent)
    override val menuScope = CoroutineFeature.Default(dispatchers.Main).withTimings()
    private val inventoryMap by lazy { auctionInventoryLayout(config.auction.useCompactDesign) }

    override val title: Component = translation.menu.title.toComponent(inventoryOwner.locale)

    private val paginator = DefaultPaginator(maxItemsPerPage = inventoryMap.count(AuctionSlotKey.AUCTION_ITEM))

    private val prevPageButton: InventorySlot
        get() = buttonContext.prevPage(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.PREV_PAGE),
            buttonItemResolver = buttonItemResolver,
            click = {
                inventoryOwner.playSound(config.sounds.open)
                paginator.openPrevPage()
            }
        )

    private val nextPageButton: InventorySlot
        get() = buttonContext.nextPage(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.NEXT_PAGE),
            buttonItemResolver = buttonItemResolver,
            click = {
                inventoryOwner.playSound(config.sounds.open)
                paginator.openNextPage()
            }
        )

    private val sortButton: InventorySlot
        get() = buttonContext.playersSort(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.SORT),
            buttonItemResolver = buttonItemResolver,
            sortType = playersMarketComponent.model.value.sort,
            click = { clickEvent ->
                inventoryOwner.playSound(config.sounds.open)
                playersMarketComponent.onSortButtonClicked(clickEvent.isRightClick)
            }
        )

    private val filterExpiredButton: InventorySlot
        get() = buttonContext.filterExpired(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.FILTER_EXPIRED),
            buttonItemResolver = buttonItemResolver,
            isExpired = playersMarketComponent.model.value.isExpired,
            click = {
                inventoryOwner.playSound(config.sounds.open)
                paginator.openPage(0)
                playersMarketComponent.toggleExpired()
            }
        )

    private val displayTypeButton: InventorySlot
        get() = buttonContext.slotsType(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.DISPLAY_TYPE),
            buttonItemResolver = buttonItemResolver,
            isGroupedByPlayers = true,
            click = {
                val route = GuiRouter.Route.Slots(
                    inventoryOwner = inventoryOwner,
                    isExpired = playersMarketComponent.model.value.isExpired,
                    targetPlayerUUID = null
                )
                router.navigate(route)
            }
        )

    @Suppress("TrivialLambdaReference")
    private val backButton: InventorySlot
        get() = buttonContext.back(
            index = inventoryMap.firstIndexOf(AuctionSlotKey.BACK),
            buttonItemResolver = buttonItemResolver,
            click = { inventoryOwner.closeInventory() }
        )

    private val visibleSkinOwners: Flow<List<SkinOwner>>
        get() = combine(
            playersMarketComponent.model,
            paginator.paginatorContextStateFlow
        ) { model, paginatorContext ->
            model.playersAndSlots
                .filter { playerAndSlots -> playerAndSlots.slots.any { slot -> slot.expired == model.isExpired } }
                .drop(paginatorContext.indexOfSlot(0))
                .take(paginatorContext.maxItemsPerPage)
                .map { playerAndSlots -> playerAndSlots.toSkinOwner() }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val skins: SharedFlow<Map<SkinOwner, PlayerSkin>> by lazy {
        visibleSkinOwners
            .distinctUntilChanged()
            .flatMapLatest { owners -> skinSource.skinsFlow(owners) }
            .filter { loaded -> loaded.isNotEmpty() }
            .flowOn(dispatchers.IO)
            .conflate()
            .shareIn(
                scope = menuScope,
                started = SharingStarted.Eagerly,
                replay = 1
            )
    }

    private val loadedSkins: Map<SkinOwner, PlayerSkin>
        get() = skins.replayCache.firstOrNull().orEmpty()

    private val slots: List<InventorySlot>
        get() {
            var itemIndex = 0
            val isExpired = playersMarketComponent.model.value.isExpired
            return inventoryMap.mapSlotsNotNull(AuctionSlotKey.AUCTION_ITEM) { slotIndex ->
                val index = paginator.context.indexOfSlot(itemIndex)
                itemIndex++
                val items = playersMarketComponent.model
                    .value
                    .playersAndSlots
                    .filter { playerAndSlots -> playerAndSlots.slots.any { slot -> slot.expired == isExpired } }
                    .getOrNull(index)
                    ?: return@mapSlotsNotNull null
                buttonContext.playerItem(
                    playerAndSlots = items,
                    index = slotIndex,
                    isExpired = playersMarketComponent.model.value.isExpired,
                    skin = loadedSkins[items.toSkinOwner()],
                    click = {
                        val route = GuiRouter.Route.Slots(
                            inventoryOwner = inventoryOwner,
                            isExpired = playersMarketComponent.model.value.isExpired,
                            targetPlayerUUID = items.minecraftUUID
                        )
                        router.navigate(route)
                    },
                )
            }
        }

    private fun updatePageContext(model: PlayersMarketComponent.Model) {
        paginator.update { paginatorContext ->
            paginatorContext.copy(
                maxItems = model.playersAndSlots.count { playerAndSlots ->
                    playerAndSlots.slots.any { slot -> slot.expired == model.isExpired }
                }
            )
        }
    }

    override fun onInventoryClickEvent(e: InventoryClickEvent) {
        super.onInventoryClickEvent(e)
        e.isCancelled = true
    }

    override fun render() {
        super.render()
        if (!paginator.context.isFirstPage) setInventorySlot(prevPageButton)
        if (!paginator.context.isLastPage) setInventorySlot(nextPageButton)
        setInventorySlot(sortButton)
        setInventorySlot(filterExpiredButton)
        setInventorySlot(backButton)
        setInventorySlot(displayTypeButton)
        setInventorySlot(slots)
    }

    override fun onInventoryOpenEvent(e: InventoryOpenEvent) {
        playersMarketComponent.model
            .onEach(::updatePageContext)
            .onEach { withContext(dispatchers.Main) { render() } }
            .launchIn(menuScope)

        paginator.paginatorContextStateFlow
            .drop(1)
            .onEach { withContext(dispatchers.Main) { render() } }
            .launchIn(menuScope)

        skins
            .onEach {
                render()
                delay(250.milliseconds)
            }
            .launchIn(menuScope)
    }
}
