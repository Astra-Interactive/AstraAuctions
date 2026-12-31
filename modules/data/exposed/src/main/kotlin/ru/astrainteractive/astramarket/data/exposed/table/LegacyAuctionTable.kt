package ru.astrainteractive.astramarket.data.exposed.table

import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

internal object LegacyAuctionTable : IntIdTable("auctions") {
    val minecraftUuid = text("minecraft_uuid")
    val minecraftUsername = text("minecraft_username").default("")
    val time = long("time")
    val item = binary(name = "item", length = 6132)
    val price = float("price")
    val expired = bool("expired")
}
