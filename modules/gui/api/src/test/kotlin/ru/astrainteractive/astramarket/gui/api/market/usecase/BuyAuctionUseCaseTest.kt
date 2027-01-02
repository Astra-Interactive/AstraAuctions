@file:Suppress("FunctionNaming")

package ru.astrainteractive.astramarket.gui.api.market.usecase

import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import ru.astrainteractive.astralibs.economy.EconomyFacade
import ru.astrainteractive.astralibs.testing.economy.FakeEconomyFacade
import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import ru.astrainteractive.astramarket.data.dao.market.api.MarketRepository
import ru.astrainteractive.astramarket.data.dao.market.fake.FakeMarketRepository
import ru.astrainteractive.astramarket.gui.api.market.fake.FailingDepositEconomyFacade
import ru.astrainteractive.astramarket.gui.api.market.fake.FakeEconomyFacadeResolver
import ru.astrainteractive.astramarket.gui.api.market.fake.SuspendedDeleteMarketRepository
import ru.astrainteractive.astramarket.gui.api.market.fake.YieldingEconomyFacade
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BuyAuctionUseCaseTest {
    private val sellerId = UUID.fromString("550e8400-e29b-41d4-a716-446655440001")
    private val secondBuyerId = UUID.fromString("550e8400-e29b-41d4-a716-446655440003")
    private val sellerAltId = UUID.fromString("550e8400-e29b-41d4-a716-446655440004")
    private val auction = MarketTestContext.slot(
        id = 1,
        owner = sellerId,
        price = 100f
    )
    private val context = MarketTestContext(config = PluginConfig(), slots = listOf(auction))
    private val economy = FakeEconomyFacade(initialBalances = mapOf(context.buyer to 150.0, context.seller to 0.0))

    private fun useCase(
        economyFacade: EconomyFacade? = economy,
        marketRepository: MarketRepository = context.marketRepository
    ): BuyAuctionUseCase {
        return BuyAuctionUseCase(
            auctionsBridge = context.auctionsBridge,
            marketRepository = marketRepository,
            playerInteractionBridge = context.playerInteractionBridge,
            pluginTranslationKrate = context.translationKrate,
            configKrate = context.configKrate,
            economyFacadeResolver = FakeEconomyFacadeResolver(economyFacade)
        )
    }

    @Test
    fun GIVEN_buyer_with_enough_money_WHEN_auction_is_bought_THEN_money_moves_and_item_is_given(): TestResult {
        return runTest {
            val isBought = useCase().invoke(auction, context.buyer)

            assertTrue(isBought)
            assertEquals(50.0, economy.balanceOf(context.buyer))
            assertEquals(100.0, economy.balanceOf(context.seller))
            assertTrue(context.marketRepository.slots.isEmpty())
            assertEquals(context.buyer, context.auctionsBridge.itemsGiven.single().receiver)
            assertEquals(1, context.playerInteractionBridge.messagesTo(context.seller).size)
            assertEquals(listOf(context.config.sounds.sold), context.playerInteractionBridge.soundsFor(context.buyer))
        }
    }

    @Test
    fun GIVEN_no_economy_WHEN_auction_is_bought_THEN_nothing_happens(): TestResult {
        return runTest {
            val isBought = useCase(economyFacade = null).invoke(auction, context.buyer)

            assertFalse(isBought)
            assertEquals(listOf(auction), context.marketRepository.slots)
            assertTrue(context.playerInteractionBridge.messages.isEmpty())
        }
    }

    @Test
    fun GIVEN_auction_already_gone_WHEN_auction_is_bought_THEN_buyer_reads_lot_gone(): TestResult {
        return runTest {
            context.marketRepository.deleteSlot(auction)

            val isBought = useCase().invoke(auction, context.buyer)

            assertFalse(isBought)
            assertEquals(150.0, economy.balanceOf(context.buyer))
            assertEquals(
                listOf(context.translation.error.lotGone),
                context.playerInteractionBridge.messagesTo(context.buyer)
            )
        }
    }

    @Test
    fun GIVEN_two_buyers_for_one_lot_WHEN_both_buy_concurrently_THEN_only_one_purchase_succeeds(): TestResult {
        return runTest {
            val raceEconomy = FakeEconomyFacade(
                initialBalances = mapOf(
                    context.buyer to 150.0,
                    secondBuyerId to 150.0,
                    context.seller to 0.0
                )
            )
            val yieldingEconomy = YieldingEconomyFacade(raceEconomy)

            val firstPurchase = async { useCase(yieldingEconomy).invoke(auction, context.buyer) }
            val secondPurchase = async { useCase(yieldingEconomy).invoke(auction, secondBuyerId) }
            val results = listOf(firstPurchase.await(), secondPurchase.await())

            assertEquals(1, results.count { isBought -> isBought })
            val winner = if (results.first()) context.buyer else secondBuyerId
            val loser = if (winner == context.buyer) secondBuyerId else context.buyer
            assertEquals(winner, context.auctionsBridge.itemsGiven.single().receiver)
            assertEquals(50.0, raceEconomy.balanceOf(winner))
            assertEquals(150.0, raceEconomy.balanceOf(loser))
            assertEquals(100.0, raceEconomy.balanceOf(context.seller))
            assertTrue(context.marketRepository.slots.isEmpty())
            assertEquals(listOf(context.translation.error.lotGone), context.playerInteractionBridge.messagesTo(loser))
        }
    }

    @Test
    fun GIVEN_own_auction_WHEN_auction_is_bought_THEN_player_reads_own_lot(): TestResult {
        return runTest {
            val isBought = useCase().invoke(auction, context.seller)

            assertFalse(isBought)
            assertEquals(
                listOf(context.translation.buy.ownLot),
                context.playerInteractionBridge.messagesTo(context.seller)
            )
        }
    }

    @Test
    fun GIVEN_full_inventory_WHEN_auction_is_bought_THEN_player_reads_inventory_full(): TestResult {
        return runTest {
            context.auctionsBridge.isInventoryFull = true

            val isBought = useCase().invoke(auction, context.buyer)

            assertFalse(isBought)
            val messages = context.playerInteractionBridge.messagesTo(context.buyer)
            assertEquals(listOf(context.translation.error.inventoryFull), messages)
            assertEquals(listOf(context.config.sounds.fail), context.playerInteractionBridge.soundsFor(context.buyer))
        }
    }

    @Test
    fun GIVEN_buyer_without_money_WHEN_auction_is_bought_THEN_player_reads_not_enough_money(): TestResult {
        return runTest {
            val poorEconomy = FakeEconomyFacade(initialBalances = mapOf(context.buyer to 10.0))

            val isBought = useCase(poorEconomy).invoke(auction, context.buyer)

            assertFalse(isBought)
            val messages = context.playerInteractionBridge.messagesTo(context.buyer)
            assertEquals(listOf(context.translation.buy.notEnoughMoney), messages)
            assertEquals(10.0, poorEconomy.balanceOf(context.buyer))
        }
    }

    @Test
    fun GIVEN_payment_to_seller_fails_WHEN_auction_is_bought_THEN_buyer_gets_money_back(): TestResult {
        return runTest {
            val failingEconomy = FailingDepositEconomyFacade(delegate = economy, failingRecipient = context.seller)

            val isBought = useCase(failingEconomy).invoke(auction, context.buyer)

            assertFalse(isBought)
            assertEquals(150.0, economy.balanceOf(context.buyer))
            val messages = context.playerInteractionBridge.messagesTo(context.buyer)
            assertEquals(listOf(context.translation.buy.paymentFailed), messages)
            assertEquals(listOf(auction), context.marketRepository.slots)
        }
    }

    @Test
    fun GIVEN_storage_fails_on_delete_WHEN_auction_is_bought_THEN_money_is_returned(): TestResult {
        return runTest {
            context.marketRepository.failingOperations += FakeMarketRepository.Operation.DELETE

            val isBought = useCase().invoke(auction, context.buyer)

            assertFalse(isBought)
            assertEquals(150.0, economy.balanceOf(context.buyer))
            assertEquals(0.0, economy.balanceOf(context.seller))
            val messages = context.playerInteractionBridge.messagesTo(context.buyer)
            assertEquals(listOf(context.translation.error.database), messages)
            assertTrue(context.auctionsBridge.itemsGiven.isEmpty())
        }
    }

    @Test
    fun GIVEN_caller_cancelled_during_delete_WHEN_auction_is_bought_THEN_purchase_completes(): TestResult {
        return runTest {
            val suspendedRepository = SuspendedDeleteMarketRepository(context.marketRepository)

            val purchase = launch { useCase(marketRepository = suspendedRepository).invoke(auction, context.buyer) }
            suspendedRepository.deleteStarted.await()
            purchase.cancel()
            suspendedRepository.deleteAllowed.complete(Unit)
            purchase.join()

            assertEquals(50.0, economy.balanceOf(context.buyer))
            assertEquals(100.0, economy.balanceOf(context.seller))
            assertTrue(context.marketRepository.slots.isEmpty())
            assertEquals(context.buyer, context.auctionsBridge.itemsGiven.single().receiver)
        }
    }

    @Test
    fun GIVEN_buyer_leaves_during_delete_WHEN_auction_is_bought_THEN_lot_is_put_back_and_refunded(): TestResult {
        return runTest {
            val suspendedRepository = SuspendedDeleteMarketRepository(context.marketRepository)

            val purchase = launch { useCase(marketRepository = suspendedRepository).invoke(auction, context.buyer) }
            suspendedRepository.deleteStarted.await()
            purchase.cancel()
            context.auctionsBridge.offlinePlayers += context.buyer
            suspendedRepository.deleteAllowed.complete(Unit)
            purchase.join()

            val restoredAuction = context.marketRepository.slots.single()
            assertEquals(auction, restoredAuction.copy(id = auction.id))
            assertEquals(150.0, economy.balanceOf(context.buyer))
            assertEquals(0.0, economy.balanceOf(context.seller))
            assertTrue(context.auctionsBridge.itemsGiven.isEmpty())
        }
    }

    @Test
    fun GIVEN_seller_sent_money_away_and_buyer_left_WHEN_auction_is_bought_THEN_buyer_is_not_refunded(): TestResult {
        return runTest {
            val suspendedRepository = SuspendedDeleteMarketRepository(context.marketRepository)

            val purchase = launch { useCase(marketRepository = suspendedRepository).invoke(auction, context.buyer) }
            suspendedRepository.deleteStarted.await()
            economy.takeMoney(context.seller, 100.0)
            economy.addMoney(sellerAltId, 100.0)
            context.auctionsBridge.offlinePlayers += context.buyer
            suspendedRepository.deleteAllowed.complete(Unit)
            purchase.join()

            assertEquals(50.0, economy.balanceOf(context.buyer))
            assertEquals(0.0, economy.balanceOf(context.seller))
            assertEquals(100.0, economy.balanceOf(sellerAltId))
            assertTrue(context.marketRepository.slots.isEmpty())
            assertTrue(context.auctionsBridge.itemsGiven.isEmpty())
            assertEquals(
                listOf(context.translation.error.unexpected),
                context.playerInteractionBridge.messagesTo(context.buyer)
            )
        }
    }

    @Test
    fun GIVEN_seller_sent_money_away_and_lot_sold_WHEN_auction_is_bought_THEN_buyer_is_not_refunded(): TestResult {
        return runTest {
            val suspendedRepository = SuspendedDeleteMarketRepository(context.marketRepository)

            val purchase = launch { useCase(marketRepository = suspendedRepository).invoke(auction, context.buyer) }
            suspendedRepository.deleteStarted.await()
            economy.takeMoney(context.seller, 100.0)
            economy.addMoney(sellerAltId, 100.0)
            context.marketRepository.deleteSlot(auction)
            suspendedRepository.deleteAllowed.complete(Unit)
            purchase.join()

            assertEquals(50.0, economy.balanceOf(context.buyer))
            assertEquals(0.0, economy.balanceOf(context.seller))
            assertEquals(100.0, economy.balanceOf(sellerAltId))
            assertTrue(context.marketRepository.slots.isEmpty())
            assertTrue(context.auctionsBridge.itemsGiven.isEmpty())
            assertEquals(
                listOf(context.translation.error.lotGone),
                context.playerInteractionBridge.messagesTo(context.buyer)
            )
        }
    }
}
