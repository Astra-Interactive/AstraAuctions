package ru.astrainteractive.astramarket.data.dao.market.api

fun interface LegacyItemConverter {
    fun convert(bytes: ByteArray): Result<String>
}
