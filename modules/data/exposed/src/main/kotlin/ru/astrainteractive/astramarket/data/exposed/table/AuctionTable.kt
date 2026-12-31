package ru.astrainteractive.astramarket.data.exposed.table

import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.core.vendors.MysqlDialect
import org.jetbrains.exposed.v1.core.vendors.currentDialect

internal object AuctionTable : IntIdTable("market_slots") {
    val minecraftUuid = text("minecraft_uuid")
    val minecraftUsername = text("minecraft_username")
    val time = long("time")
    val item = mediumText("item")
    val price = double("price")
    val expired = bool("expired")

    override fun createStatement(): List<String> {
        val statements = super.createStatement()
        if (currentDialect !is MysqlDialect) return statements
        return statements.map { statement -> "$statement DEFAULT CHARSET=utf8mb4" }
    }
}
