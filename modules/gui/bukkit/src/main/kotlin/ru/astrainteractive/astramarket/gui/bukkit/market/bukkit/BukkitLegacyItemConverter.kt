package ru.astrainteractive.astramarket.gui.bukkit.market.bukkit

import org.bukkit.inventory.ItemStack
import ru.astrainteractive.astralibs.encoding.encoder.ObjectEncoder
import ru.astrainteractive.astralibs.encoding.model.EncodedObject
import ru.astrainteractive.astramarket.core.item.ItemStackSerializer
import ru.astrainteractive.astramarket.data.dao.market.api.LegacyItemConverter

internal class BukkitLegacyItemConverter(private val objectEncoder: ObjectEncoder) : LegacyItemConverter {
    override fun convert(bytes: ByteArray): Result<String> {
        return runCatching {
            val itemStack = runCatching { ItemStack.deserializeBytes(bytes) }
                .getOrNull()
                ?: objectEncoder.fromByteArray<ItemStack>(EncodedObject.ByteArray(bytes))
            val encodedItem = ItemStackSerializer.encodeToString(itemStack).getOrElse { t -> return Result.failure(t) }
            val restoredItemStack = ItemStackSerializer.decodeFromString(encodedItem).getOrNull()
            check(restoredItemStack == itemStack) { "Item changed after conversion: $itemStack" }
            encodedItem
        }
    }
}
