package ru.astrainteractive.astramarket.gui.api.market.util

import ru.astrainteractive.astramarket.data.dao.market.model.MarketSlot

fun MarketSlot.describeForRestore(): String {
    return "id=$id, owner=$minecraftUsername ($minecraftUuid), price=$price, time=$time, expired=$expired, item=$item"
}
