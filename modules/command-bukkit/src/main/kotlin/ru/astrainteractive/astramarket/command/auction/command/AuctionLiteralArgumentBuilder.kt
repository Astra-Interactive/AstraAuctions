package ru.astrainteractive.astramarket.command.auction.command

import com.mojang.brigadier.arguments.FloatArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import ru.astrainteractive.astralibs.command.api.brigadier.command.MultiplatformCommand
import ru.astrainteractive.astralibs.server.player.BukkitOnlineKPlayer
import ru.astrainteractive.astramarket.command.api.CommandExceptionHandler
import ru.astrainteractive.klibs.mikro.core.util.tryCast

internal class AuctionLiteralArgumentBuilder(
    private val executor: AuctionCommandExecutor,
    private val commandExceptionHandler: CommandExceptionHandler,
    private val multiplatformCommand: MultiplatformCommand
) {

    @Suppress("LongMethod")
    private fun build(alias: String): LiteralArgumentBuilder<*> {
        return with(multiplatformCommand) {
            command(alias) {
                literal("sell") {
                    argument(
                        "price",
                        FloatArgumentType.floatArg(0f, Float.MAX_VALUE)
                    ) { priceArg ->
                        argument(
                            "amount",
                            IntegerArgumentType.integer(0, Int.MAX_VALUE)
                        ) { amountArg ->
                            runs(commandExceptionHandler::onFailure) { ctx ->
                                val player = ctx.requirePlayer()
                                    .tryCast<BukkitOnlineKPlayer>()
                                    ?: error("Could not get bukkit player ")
                                val command = AuctionCommand.Sell(
                                    player = player,
                                    itemInstance = player
                                        .instance
                                        .inventory
                                        .itemInMainHand,
                                    amount = ctx.requireArgument(amountArg),
                                    price = ctx.requireArgument(priceArg)
                                )
                                executor.execute(command)
                            }
                        }
                        runs(commandExceptionHandler::onFailure) { ctx ->
                            val player = ctx.requirePlayer()
                                .tryCast<BukkitOnlineKPlayer>()
                                ?: error("Could not get bukkit player ")
                            val command = AuctionCommand.Sell(
                                player = player,
                                itemInstance = player
                                    .instance
                                    .inventory
                                    .itemInMainHand,
                                amount = 1,
                                price = ctx.requireArgument(priceArg)
                            )
                            executor.execute(command)
                        }
                    }
                }
                literal("players") {
                    runs(commandExceptionHandler::onFailure) { ctx ->
                        val player = ctx.requirePlayer()
                        val command = AuctionCommand.OpenPlayers(player = player, isExpired = false)
                        executor.execute(command)
                    }
                }
                runs(commandExceptionHandler::onFailure) { ctx ->
                    val player = ctx.requirePlayer()
                    val command = AuctionCommand.OpenSlots(
                        player = player,
                        isExpired = false,
                        targetPlayerUUID = null
                    )
                    executor.execute(command)
                }
            }
        }
    }

    fun build(): List<LiteralArgumentBuilder<*>> {
        return listOf(
            "market",
            "ah",
            "auctionhouse",
            "aauc",
            "amarket"
        )
            .map(::build)
    }
}
