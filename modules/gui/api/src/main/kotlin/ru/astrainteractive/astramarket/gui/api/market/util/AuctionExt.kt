package ru.astrainteractive.astramarket.gui.api.market.util

import ru.astrainteractive.astramarket.core.settings.model.PluginConfig
import java.math.RoundingMode

fun PluginConfig.Auction.computeTax(price: Float): Double {
    val percent = taxPercent.coerceIn(PluginConfig.Auction.TAX_PERCENT_RANGE)
    if (percent == 0 || !price.isFinite()) return 0.0
    return price.toString()
        .toBigDecimal()
        .multiply(percent.toBigDecimal())
        .movePointLeft(2)
        .setScale(2, RoundingMode.DOWN)
        .toDouble()
}

fun PluginConfig.Auction.computeSellerIncome(price: Float): Double {
    val tax = computeTax(price)
    if (tax == 0.0) return price.toDouble()
    return price.toString()
        .toBigDecimal()
        .minus(tax.toBigDecimal())
        .toDouble()
}

fun PluginConfig.Auction.isPriceAllowed(price: Float): Boolean {
    return (price <= maxPrice).and(price >= minPrice)
}

fun PluginConfig.Auction.canListMore(listedAmount: Int, permissionLimit: Int?): Boolean {
    val limit = permissionLimit ?: maxAuctionPerPlayer
    return listedAmount < limit
}
